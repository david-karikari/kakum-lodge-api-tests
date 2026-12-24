package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertStored;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.createdId;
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
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Every test starts with one booking, from 2030-06-10 to 2030-06-15. */
@Tag("bookings")
@Tag("conflict")
@Epic("Bookings")
@Feature("Conflict prevention")
@Story("Overlapping stays")
@DisplayName("Booking conflicts")
class BookingConflictTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private final CabinRequest cabin = TestRequests.cabin();
    private BookingRequest existing;
    private long existingId;

    @BeforeEach
    void createExistingBooking() {
        existing = TestRequests.booking(lodge.existingCabin(cabin));
        existingId = lodge.existingBooking(existing);
    }

    @ParameterizedTest
    @Tag("smoke")
    @CsvSource({"2030-06-08, 2030-06-11", "2030-06-14, 2030-06-16"})
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CON-02: rejects a stay that overlaps the start or the end by one night")
    void rejectsPartialOverlap(String checkIn, String checkOut) {
        // When
        Response response = lodge.bookings().create(newBooking(checkIn, checkOut));

        // Then
        response.then().spec(error(409));
        assertOnlyExistingBookingUnchanged();
    }

    @ParameterizedTest
    @CsvSource({
            "CON-01 identical, 2030-06-10, 2030-06-15",
            "CON-03 enclosing, 2030-06-08, 2030-06-17",
            "CON-04 inside, 2030-06-11, 2030-06-13"})
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Rejects a stay that is identical, enclosing or inside")
    void rejectsCompleteOverlap(String scenario, String checkIn, String checkOut) {
        // When
        Response response = lodge.bookings().create(newBooking(checkIn, checkOut));

        // Then
        response.then().spec(error(409));
        assertOnlyExistingBookingUnchanged();
    }

    @ParameterizedTest
    @CsvSource({
            "CON-05 ends on the check-in day, 2030-06-08, 2030-06-10",
            "CON-06 starts on the check-out day, 2030-06-15, 2030-06-17"})
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Accepts a stay directly before or after")
    void acceptsAdjacentStay(String scenario, String checkIn, String checkOut) {
        // Given
        BookingRequest adjacent = newBooking(checkIn, checkOut);

        // When
        Response response = lodge.bookings().create(adjacent);

        // Then
        long adjacentId = createdId(response);
        assertThat(bookingIds(lodge, existing.cabinId())).containsExactly(existingId, adjacentId);
        assertStored(lodge, adjacentId, adjacent, 2, cabin.nightlyRate());
        assertStored(lodge, existingId, existing, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CON-07: accepts the same dates in another cabin")
    void acceptsSameDatesInAnotherCabin() {
        // Given
        long otherCabinId = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.bookings().create(TestRequests.booking(otherCabinId));

        // Then
        long otherId = createdId(response);
        assertThat(bookingIds(lodge, otherCabinId)).containsExactly(otherId);
        assertThat(bookingIds(lodge, existing.cabinId())).containsExactly(existingId);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CON-09: rejects moving another booking into the stay, and changes neither")
    void rejectsUpdateToConflictingDates() {
        // Given
        BookingRequest other = newBooking("2030-06-20", "2030-06-22");
        long otherId = lodge.existingBooking(other);

        // When
        Response response = lodge.bookings().update(otherId, other.withDates("2030-06-12", "2030-06-14"));

        // Then
        response.then().spec(error(409));
        assertStored(lodge, otherId, other, 2, cabin.nightlyRate());
        assertStored(lodge, existingId, existing, NIGHTS, cabin.nightlyRate());
        assertThat(historyTypes(otherId)).containsExactly("CREATED");
        assertThat(historyTypes(existingId)).containsExactly("CREATED");
    }

    @Test
    @DisplayName("Rejects moving a booking to a cabin that is taken for its dates, and changes neither")
    void rejectsMoveToOccupiedCabin() {
        // Given
        CabinRequest otherCabin = TestRequests.cabin();
        BookingRequest other = TestRequests.booking(lodge.existingCabin(otherCabin));
        long otherId = lodge.existingBooking(other);

        // When
        Response response = lodge.bookings().update(otherId, other.withCabinId(existing.cabinId()));

        // Then
        response.then().spec(error(409));
        assertStored(lodge, otherId, other, NIGHTS, otherCabin.nightlyRate());
        assertOnlyExistingBookingUnchanged();
    }

    @ParameterizedTest
    @CsvSource({"2030-06-15, 5", "2030-06-16, 6"})
    @DisplayName("CON-10: a booking does not conflict with itself when its dates are kept or extended")
    void acceptsUpdateOverOwnDates(String checkOut, int nights) {
        // Given
        BookingRequest changed = existing.withDates(existing.checkIn(), checkOut).withGuests(3);

        // When
        Response response = lodge.bookings().update(existingId, changed);

        // Then
        response.then().spec(json(200));
        assertBooking(response.path("$"), existingId, changed, nights, cabin.nightlyRate());
        assertStored(lodge, existingId, changed, nights, cabin.nightlyRate());
    }

    private BookingRequest newBooking(String checkIn, String checkOut) {
        return TestRequests.booking(existing.cabinId()).withDates(checkIn, checkOut);
    }

    private void assertOnlyExistingBookingUnchanged() {
        assertThat(bookingIds(lodge, existing.cabinId())).containsExactly(existingId);
        assertStored(lodge, existingId, existing, NIGHTS, cabin.nightlyRate());
    }

    private List<String> historyTypes(long id) {
        return lodge.bookings().history(id).then().spec(json(200)).extract().path("type");
    }
}
