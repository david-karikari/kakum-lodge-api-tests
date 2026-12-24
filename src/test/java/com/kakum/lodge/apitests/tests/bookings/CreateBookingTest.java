package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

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
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("bookings")
@Epic("Bookings")
@Feature("Booking management")
@Story("Create a booking")
@DisplayName("POST /bookings")
class CreateBookingTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-07: creates a priced booking that its Location returns")
    void createsBooking() {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));

        // When
        Response response = lodge.bookings().create(request);

        // Then
        response.then().spec(json(201));
        long id = response.<Number>path("id").longValue();
        assertBooking(response.path("$"), id, request, NIGHTS, cabin.nightlyRate());

        String location = response.header("Location");
        assertThat(location).as("Location").isNotNull().endsWith("/api/v1/bookings/" + id);
        Response stored = lodge.bookings().getByLocation(location);
        stored.then().spec(json(200));
        assertBooking(stored.path("$"), id, request, NIGHTS, cabin.nightlyRate());
    }

    static Stream<Arguments> validBoundaries() {
        return Stream.of(
                boundary("one guest", booking -> booking.withGuests(1), NIGHTS),
                boundary("as many guests as the cabin sleeps",
                        booking -> booking.withGuests(TestRequests.cabin().sleeps()), NIGHTS),
                boundary("guest name of 100 characters", booking -> booking.withGuestName("x".repeat(100)), NIGHTS),
                boundary("phone of 30 characters", booking -> booking.withPhone("0".repeat(30)), NIGHTS),
                boundary("BKG-12: stay of 365 nights",
                        booking -> booking.withDates("2030-01-01", "2031-01-01"), 365));
    }

    private static Arguments boundary(String name, UnaryOperator<BookingRequest> change, int nights) {
        return argumentSet(name, change, nights);
    }

    @ParameterizedTest
    @MethodSource("validBoundaries")
    @DisplayName("Accepts the smallest and largest valid values")
    void acceptsValidBoundaries(UnaryOperator<BookingRequest> change, int nights) {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest request = change.apply(TestRequests.booking(lodge.existingCabin(cabin)));

        // When
        Response response = lodge.bookings().create(request);

        // Then
        response.then().spec(json(201));
        long id = response.<Number>path("id").longValue();
        assertBooking(response.path("$"), id, request, nights, cabin.nightlyRate());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-08: names every missing field when the body is empty")
    void rejectsEmptyBody() {
        // When
        Response response = lodge.bookings().create("{}");

        // Then
        response.then()
                .spec(invalidField("cabinId"))
                .spec(invalidField("checkIn"))
                .spec(invalidField("checkOut"))
                .spec(invalidField("guests"))
                .spec(invalidField("guestName"))
                .spec(invalidField("phone"));
    }

    @ParameterizedTest
    @MethodSource(InvalidBookings.ONE_FAULT)
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-09, 11, 12, 13 and CON-08: names the invalid field and creates nothing")
    void rejectsInvalidValue(UnaryOperator<BookingRequest> change, String field) {
        // Given
        long cabinId = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.bookings().create(change.apply(TestRequests.booking(cabinId)));

        // Then
        response.then().spec(invalidField(field));
        assertThat(bookingIds(lodge, cabinId)).isEmpty();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-10: returns 404 for an unknown cabin and creates nothing")
    void rejectsUnknownCabin() {
        // Given
        long unknownCabinId = lodge.unknownCabinId();

        // When
        Response response = lodge.bookings().create(TestRequests.booking(unknownCabinId));

        // Then
        response.then().spec(error(404));
        assertThat(bookingIds(lodge, unknownCabinId)).isEmpty();
    }

    @Test
    @DisplayName("BKG-13: returns 400 for malformed JSON")
    void rejectsMalformedJson() {
        // When
        Response response = lodge.bookings().create("{\"cabinId\": ");

        // Then
        response.then().spec(error(400));
    }
}
