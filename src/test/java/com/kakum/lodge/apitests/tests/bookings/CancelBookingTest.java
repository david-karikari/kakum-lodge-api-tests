package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.noContent;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertStored;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("bookings")
@Epic("Bookings")
@Feature("Booking management")
@Story("Cancel a booking")
@DisplayName("DELETE /bookings/{id}")
class CancelBookingTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-19: cancels a booking, which is then no longer active")
    void cancelsBooking() {
        // Given
        long cabinId = lodge.existingCabin(TestRequests.cabin());
        long id = lodge.existingBooking(TestRequests.booking(cabinId));

        // When
        Response response = lodge.bookings().cancel(id);

        // Then
        response.then().spec(noContent());
        lodge.bookings().get(id).then().spec(error(404));
        assertThat(bookingIds(lodge, cabinId)).isEmpty();
    }

    @Test
    @DisplayName("Leaves another booking of the same cabin unchanged")
    void keepsOtherBookings() {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest cancelled = TestRequests.booking(lodge.existingCabin(cabin));
        BookingRequest other = TestRequests.booking(cancelled.cabinId()).withDates("2030-06-20", "2030-06-22");
        long cancelledId = lodge.existingBooking(cancelled);
        long otherId = lodge.existingBooking(other);

        // When
        Response response = lodge.bookings().cancel(cancelledId);

        // Then
        response.then().spec(noContent());
        assertThat(bookingIds(lodge, cancelled.cabinId())).containsExactly(otherId);
        assertStored(lodge, otherId, other, 2, cabin.nightlyRate());
    }

    @Test
    @DisplayName("BKG-20: returns 404 for a booking that is already cancelled")
    void rejectsUnknownBooking() {
        // Given
        long cancelledId = lodge.cancelledBookingId();

        // When
        Response response = lodge.bookings().cancel(cancelledId);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.bookings().cancel("abc");

        // Then
        response.then().spec(invalidField("id"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-21: frees the dates for a new booking")
    void freesDates() {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest first = TestRequests.booking(lodge.existingCabin(cabin));
        lodge.bookings().cancel(lodge.existingBooking(first)).then().spec(noContent());
        BookingRequest second = TestRequests.booking(first.cabinId());

        // When
        Response response = lodge.bookings().create(second);

        // Then
        response.then().spec(json(201));
        assertStored(lodge, response.<Number>path("id").longValue(), second, NIGHTS, cabin.nightlyRate());
    }
}
