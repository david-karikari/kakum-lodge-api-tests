package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;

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
@Story("View a booking")
@DisplayName("GET /bookings/{id}")
class GetBookingTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-05: returns an existing booking with all its fields")
    void returnsExistingBooking() {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(request);

        // When
        Response response = lodge.bookings().get(id);

        // Then
        response.then().spec(json(200));
        assertBooking(response.path("$"), id, request, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-06: returns 404 when there is no active booking")
    void rejectsUnknownBooking() {
        // Given
        long unknownId = lodge.cancelledBookingId();

        // When
        Response response = lodge.bookings().get(unknownId);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.bookings().get("abc");

        // Then
        response.then().spec(invalidField("id"));
    }
}
