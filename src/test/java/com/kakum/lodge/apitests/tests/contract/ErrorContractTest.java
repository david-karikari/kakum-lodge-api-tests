package com.kakum.lodge.apitests.tests.contract;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every documented error, except the 409 for {@code DELETE /bookings/{id}}: it needs two changes to clash inside the
 * database, which cannot be caused reliably over HTTP.
 */
@Tag("contract")
@Epic("API contract")
@Feature("Contract validation")
@Story("Error responses")
@DisplayName("CTR-03: documented errors match the contract")
class ErrorContractTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    static Stream<Arguments> documentedErrors() {
        return Stream.of(
                failing("GET /cabins/{id}", 400, lodge -> lodge.cabins().get("abc")),
                failing("GET /cabins/{id}", 404, lodge -> lodge.cabins().get(lodge.unknownCabinId())),
                failing("GET /cabins/available", 400, lodge -> lodge.cabins().available(Map.of())),
                failing("POST /cabins", 400, lodge -> lodge.cabins().create("{}")),
                failing("PUT /cabins/{id}", 400, lodge -> lodge.cabins().update("abc", TestRequests.cabin())),
                failing("PUT /cabins/{id}", 404,
                        lodge -> lodge.cabins().update(lodge.unknownCabinId(), TestRequests.cabin())),
                failing("PUT /cabins/{id}", 409,
                        lodge -> lodge.cabins().update(bookedCabinId(lodge), TestRequests.cabin().withSleeps(1))),
                failing("DELETE /cabins/{id}", 400, lodge -> lodge.cabins().delete("abc")),
                failing("DELETE /cabins/{id}", 404, lodge -> lodge.cabins().delete(lodge.unknownCabinId())),
                failing("DELETE /cabins/{id}", 409, lodge -> lodge.cabins().delete(bookedCabinId(lodge))),
                failing("GET /bookings", 400, lodge -> lodge.bookings().listForCabin("abc")),
                failing("GET /bookings/{id}", 400, lodge -> lodge.bookings().get("abc")),
                failing("GET /bookings/{id}", 404, lodge -> lodge.bookings().get(lodge.cancelledBookingId())),
                failing("POST /bookings", 400, lodge -> lodge.bookings().create("{}")),
                failing("POST /bookings", 404,
                        lodge -> lodge.bookings().create(TestRequests.booking(lodge.unknownCabinId()))),
                failing("POST /bookings", 409,
                        lodge -> lodge.bookings().create(TestRequests.booking(bookedCabinId(lodge)))),
                failing("PUT /bookings/{id}", 400, lodge -> lodge.bookings().update("abc", "{}")),
                failing("PUT /bookings/{id}", 404, lodge -> lodge.bookings()
                        .update(lodge.cancelledBookingId(), TestRequests.booking(bookedCabinId(lodge)))),
                failing("PUT /bookings/{id}", 409, ErrorContractTest::moveToBookedCabin),
                failing("DELETE /bookings/{id}", 400, lodge -> lodge.bookings().cancel("abc")),
                failing("DELETE /bookings/{id}", 404, lodge -> lodge.bookings().cancel(lodge.cancelledBookingId())),
                failing("GET /bookings/{id}/history", 400, lodge -> lodge.bookings().history("abc")),
                failing("GET /bookings/{id}/history", 404, lodge -> lodge.bookings().history(Long.MAX_VALUE)));
    }

    private static Arguments failing(String operation, int status, Function<TestLodge, Response> request) {
        return argumentSet(operation + " " + status, operation, status, request);
    }

    @ParameterizedTest
    @MethodSource("documentedErrors")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Returns the documented error")
    void errorMatchesContract(String operation, int status, Function<TestLodge, Response> request) {
        // When
        Response response = request.apply(lodge);

        // Then
        response.then().spec(error(status));
        lodge.contract().assertMatches(response, operation, status);
    }

    private static long bookedCabinId(TestLodge lodge) {
        long cabinId = lodge.existingCabin(TestRequests.cabin());
        lodge.existingBooking(TestRequests.booking(cabinId));
        return cabinId;
    }

    private static Response moveToBookedCabin(TestLodge lodge) {
        BookingRequest booking = TestRequests.booking(lodge.existingCabin(TestRequests.cabin()));
        long id = lodge.existingBooking(booking);
        return lodge.bookings().update(id, booking.withCabinId(bookedCabinId(lodge)));
    }
}
