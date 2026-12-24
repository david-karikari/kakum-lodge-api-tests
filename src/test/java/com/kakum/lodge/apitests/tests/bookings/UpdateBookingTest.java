package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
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
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("bookings")
@Epic("Bookings")
@Feature("Booking management")
@Story("Update a booking")
@DisplayName("PUT /bookings/{id}")
class UpdateBookingTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private final CabinRequest cabin = TestRequests.cabin();

    @Test
    @DisplayName("BKG-14: stores new guest details and keeps the agreed price after a rate change")
    void updatesGuestDetailsAtAgreedPrice() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);
        changeRate(original.cabinId(), "200.25");
        BookingRequest changed = original.withGuests(3).withGuestName("Kofi Boateng").withPhone("+233 20 000 1111");

        // When
        Response response = lodge.bookings().update(id, changed);

        // Then
        response.then().spec(json(200));
        assertBooking(response.path("$"), id, changed, NIGHTS, cabin.nightlyRate());
        assertStored(lodge, id, changed, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @DisplayName("BKG-15: stores new dates and prices them at the current rate")
    void updatesDatesAtCurrentRate() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);
        CabinRequest repriced = changeRate(original.cabinId(), "200.25");
        BookingRequest shortened = original.withDates(CHECK_IN, "2030-06-14");

        // When
        Response response = lodge.bookings().update(id, shortened);

        // Then
        response.then().spec(json(200));
        assertBooking(response.path("$"), id, shortened, 4, repriced.nightlyRate());
        assertStored(lodge, id, shortened, 4, repriced.nightlyRate());
    }

    @Test
    @DisplayName("BKG-16: moves a booking to another cabin")
    void movesBookingToAnotherCabin() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);
        long newCabinId = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.bookings().update(id, original.withCabinId(newCabinId));

        // Then
        response.then().spec(json(200));
        assertThat(bookingIds(lodge, original.cabinId())).isEmpty();
        assertThat(bookingIds(lodge, newCabinId)).containsExactly(id);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-17: returns 404 when there is no active booking")
    void rejectsUnknownBooking() {
        // Given
        long unknownId = lodge.cancelledBookingId();
        BookingRequest valid = TestRequests.booking(lodge.existingCabin(cabin));

        // When
        Response response = lodge.bookings().update(unknownId, valid);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-17: returns 404 for a move to an unknown cabin and changes nothing")
    void rejectsMoveToUnknownCabin() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);
        long unknownCabinId = lodge.unknownCabinId();

        // When
        Response response = lodge.bookings().update(id, original.withCabinId(unknownCabinId));

        // Then
        response.then().spec(error(404));
        assertStored(lodge, id, original, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // Given
        BookingRequest valid = TestRequests.booking(lodge.existingCabin(cabin));

        // When
        Response response = lodge.bookings().update("abc", valid);

        // Then
        response.then().spec(invalidField("id"));
    }

    @Test
    @DisplayName("BKG-18: names every missing field when the body is empty and changes nothing")
    void rejectsEmptyBody() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);

        // When
        Response response = lodge.bookings().update(id, "{}");

        // Then
        response.then()
                .spec(invalidField("cabinId"))
                .spec(invalidField("checkIn"))
                .spec(invalidField("checkOut"))
                .spec(invalidField("guests"))
                .spec(invalidField("guestName"))
                .spec(invalidField("phone"));
        assertStored(lodge, id, original, NIGHTS, cabin.nightlyRate());
    }

    @ParameterizedTest
    @MethodSource(InvalidBookings.ONE_FAULT)
    @DisplayName("BKG-18: names the invalid field and changes nothing")
    void rejectsInvalidValue(UnaryOperator<BookingRequest> change, String field) {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(original);

        // When
        Response response = lodge.bookings().update(id, change.apply(original));

        // Then
        response.then().spec(invalidField(field));
        assertStored(lodge, id, original, NIGHTS, cabin.nightlyRate());
    }

    private CabinRequest changeRate(long cabinId, String newRate) {
        CabinRequest repriced = cabin.withNightlyRate(newRate);
        lodge.cabins().update(cabinId, repriced).then().spec(json(200));
        return repriced;
    }
}
