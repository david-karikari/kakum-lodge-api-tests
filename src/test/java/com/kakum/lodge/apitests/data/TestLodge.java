package com.kakum.lodge.apitests.data;

import static io.restassured.RestAssured.given;

import com.kakum.lodge.apitests.client.BookingClient;
import com.kakum.lodge.apitests.client.CabinClient;
import com.kakum.lodge.apitests.client.RequestSpecifications;
import com.kakum.lodge.apitests.config.ApiTestConfig;
import com.kakum.lodge.apitests.contract.ApiContract;
import com.kakum.lodge.apitests.model.BookingRequest;
import com.kakum.lodge.apitests.model.CabinRequest;
import com.kakum.lodge.apitests.report.RunDetails;
import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import io.restassured.specification.RequestSpecification;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * One test's access to the API. Everything the test creates is recorded and deleted afterwards, also when the test
 * fails.
 *
 * <p>Use it as a non-static {@code @RegisterExtension} field, so that every test gets its own.
 */
public final class TestLodge implements BeforeEachCallback, AfterEachCallback {

    private static final String CONTRACT_PATH = "/v3/api-docs";

    private final ApiTestConfig config = ApiTestConfig.load();
    private final RequestSpecification plain = RequestSpecifications.json(config);
    private final Deque<String> created = new ConcurrentLinkedDeque<>();
    private final Queue<String> unconfirmed = new ConcurrentLinkedQueue<>();
    private final RequestSpecification recorded;
    private final CabinClient cabins;
    private final BookingClient bookings;

    public TestLodge() {
        Filter recorder = this::recordCreated;
        recorded = given().spec(plain).filter(recorder);
        cabins = new CabinClient(recorded);
        bookings = new BookingClient(recorded);
    }

    public CabinClient cabins() {
        return cabins;
    }

    public BookingClient bookings() {
        return bookings;
    }

    /** For requests that the clients do not offer, such as an unsupported method. */
    public RequestSpecification request() {
        return given().spec(recorded);
    }

    /** The contract that the running API publishes. */
    public ApiContract contract() {
        return ApiContract.parse(request().get(CONTRACT_PATH).then().statusCode(200).extract().asString());
    }

    /** Creates a cabin that the test needs, and returns its ID. */
    public long existingCabin(CabinRequest request) {
        return createdId(cabins.create(request));
    }

    /** Creates a booking that the test needs, and returns its ID. */
    public long existingBooking(BookingRequest request) {
        return createdId(bookings.create(request));
    }

    /** An ID that certainly belongs to no cabin: one that was just created and deleted. */
    public long unknownCabinId() {
        long id = existingCabin(TestRequests.cabin());
        cabins.delete(id).then().statusCode(204);
        return id;
    }

    /** An ID that belongs to no active booking: one that was just created and cancelled. */
    public long cancelledBookingId() {
        long id = existingBooking(TestRequests.booking(existingCabin(TestRequests.cabin())));
        bookings.cancel(id).then().statusCode(204);
        return id;
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        String problem = context.getRoot().getStore(ExtensionContext.Namespace.create(TestLodge.class))
                .getOrComputeIfAbsent(CONTRACT_PATH, path -> Allure.step("Check that the API is ready", step -> {
                    return readinessProblem();
                }), String.class);
        if (!problem.isEmpty()) {
            IllegalStateException notReady = new IllegalStateException(problem);
            // Every test fails with this message. A stack trace for each would only bury it.
            notReady.setStackTrace(new StackTraceElement[0]);
            throw notReady;
        }
    }

    /** JUnit keeps the test's own failure as the main one. */
    @Override
    public void afterEach(ExtensionContext context) {
        List<String> problems = new ArrayList<>(unconfirmed);
        if (!created.isEmpty()) {
            Allure.step("Delete the test data", () -> deleteCreated(problems));
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Cleanup failed: " + String.join("; ", problems));
        }
    }

    private void deleteCreated(List<String> problems) {
        while (!created.isEmpty()) {
            String url = created.removeFirst();
            try {
                int status = given().spec(plain).delete(url).statusCode();
                if (status == 409 && url.contains("/cabins/")) {
                    // Every booking of a cabin that this test created is this test's own.
                    problems.add(url + " still had bookings that were not recorded: " + cancelBookingsOf(url));
                    status = given().spec(plain).delete(url).statusCode();
                }
                // 404: the test already deleted it.
                if (status != 204 && status != 404) {
                    problems.add(url + " returned " + status);
                }
            } catch (Exception e) {
                problems.add(url + " failed: " + e);
            }
        }
    }

    /** Finds bookings whose creation was never confirmed, for example because the response was lost. */
    private List<Object> cancelBookingsOf(String cabinUrl) {
        BookingClient client = new BookingClient(plain);
        List<Object> ids = client.listForCabin(cabinUrl.substring(cabinUrl.lastIndexOf('/') + 1)).path("id");
        ids.forEach(client::cancel);
        return ids;
    }

    private Response recordCreated(FilterableRequestSpecification request, FilterableResponseSpecification expected,
                                   FilterContext context) {
        Response response;
        try {
            response = context.next(request, expected);
        } catch (Exception e) {
            // A lost booking is found through its cabin. A lost cabin can only be reported.
            if ("POST".equals(request.getMethod()) && request.getURI().endsWith("/cabins")) {
                unconfirmed.add("no response, so this cabin may still exist: " + request.<Object>getBody());
            }
            throw e;
        }
        if (response.statusCode() == 201) {
            String url = request.getURI() + "/" + response.path("id");
            // A cabin can only be deleted after its bookings, so bookings go to the front.
            if (url.contains("/bookings/")) {
                created.addFirst(url);
            } else {
                created.addLast(url);
            }
        }
        return response;
    }

    private static long createdId(Response response) {
        return response.then().statusCode(201).extract().<Number>path("id").longValue();
    }

    private String readinessProblem() {
        String found;
        try {
            Response contract = given().spec(plain).get(CONTRACT_PATH);
            if (contract.statusCode() == 200) {
                RunDetails.write(Map.of(
                        "API address", config.baseUrl().toString(),
                        "API version", String.valueOf(contract.<Object>path("info.version")),
                        "Java version", System.getProperty("java.version"),
                        "Random order seed", System.getProperty("junit.jupiter.execution.order.random.seed", "")));
                return "";
            }
            found = "status " + contract.statusCode();
        } catch (Exception e) {
            // REST Assured throws undeclared checked exceptions, such as ConnectException.
            found = e.toString();
        }
        return "The API is not ready at " + config.baseUrl() + CONTRACT_PATH + " (" + found
                + "). Start it, or set API_BASE_URL; see README.md.";
    }
}
