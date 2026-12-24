package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_OUT;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertStored;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static com.kakum.lodge.apitests.tests.bookings.ConcurrentRequests.sendTogether;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.assertReplayOf;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.createdId;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.isReplayed;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Each round is a separate test with its own cabin. No other test class runs at the same time. */
@Tag("bookings")
@Tag("concurrency")
@Isolated
@Timeout(value = 3, unit = TimeUnit.MINUTES)
@Epic("Bookings")
@Story("Simultaneous requests")
@DisplayName("Simultaneous POST /bookings")
class ConcurrentBookingTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private final CabinRequest cabin = TestRequests.cabin();

    /** Fewer than two would not be simultaneous. */
    private final int requestCount = setting("concurrency.requests", 12, 2);

    static IntStream rounds() {
        return IntStream.rangeClosed(1, setting("concurrency.rounds", 20, 1));
    }

    @ParameterizedTest(name = "round {0}")
    @Tag("idempotency")
    @MethodSource("rounds")
    @Feature("Idempotency")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-11: simultaneous identical requests with one key create one booking")
    void createsOneBookingForOneKey(int round) throws Exception {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        String key = UUID.randomUUID().toString();
        Callable<Response> attempt = () -> lodge.bookings().create(request, key);

        // When
        List<Response> responses = sendTogether(Collections.nCopies(requestCount, attempt));

        // Then
        assertThat(responses).allSatisfy(response -> response.then().spec(json(201)));
        List<Response> originals = responses.stream().filter(response -> !isReplayed(response)).toList();
        assertThat(originals).as("responses that are not replays").hasSize(1);
        Response original = originals.get(0);
        assertThat(responses).filteredOn(ReplayChecks::isReplayed)
                .allSatisfy(replay -> assertReplayOf(original, replay));

        long id = createdId(original);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
        assertStored(lodge, id, request, NIGHTS, cabin.nightlyRate());
        List<String> history = lodge.bookings().history(id).then().spec(json(200)).extract().path("type");
        assertThat(history).containsExactly("CREATED");
    }

    @ParameterizedTest(name = "round {0}")
    @Tag("conflict")
    @MethodSource("rounds")
    @Feature("Conflict prevention")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CON-11: only one of many simultaneous overlapping requests succeeds")
    void acceptsOneOfManyOverlappingRequests(int round) throws Exception {
        // Given: stays that start on different days and share the last nights
        long cabinId = lodge.existingCabin(cabin);
        List<BookingRequest> requests = IntStream.range(0, requestCount)
                .mapToObj(i -> TestRequests.booking(cabinId).withDates("2030-06-1" + i % 3, CHECK_OUT))
                .toList();
        List<Callable<Response>> attempts = requests.stream()
                .<Callable<Response>>map(request -> () -> lodge.bookings().create(request))
                .toList();

        // When
        List<Response> responses = sendTogether(attempts);

        // Then
        List<Integer> statuses = responses.stream().map(Response::statusCode).toList();
        assertThat(statuses).as("statuses").containsOnlyOnce(201);
        assertThat(responses).filteredOn(response -> response.statusCode() != 201)
                .allSatisfy(response -> response.then().spec(error(409)));

        int winner = statuses.indexOf(201);
        long id = createdId(responses.get(winner));
        assertThat(bookingIds(lodge, cabinId)).containsExactly(id);
        assertStored(lodge, id, requests.get(winner), NIGHTS - winner % 3, cabin.nightlyRate());
    }

    private static int setting(String name, int defaultValue, int minimum) {
        String text = System.getProperty(name, String.valueOf(defaultValue)).strip();
        // Integer.getInteger would silently use the default for text that is not a number.
        if (!text.matches("\\d{1,6}") || Integer.parseInt(text) < minimum) {
            throw new IllegalArgumentException(
                    name + " must be a whole number of at least " + minimum + ", but was '" + text + "'");
        }
        return Integer.parseInt(text);
    }
}
