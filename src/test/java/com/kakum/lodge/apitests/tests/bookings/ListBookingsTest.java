package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.ids;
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
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("bookings")
@Epic("Bookings")
@Feature("Booking management")
@Story("List bookings")
@DisplayName("GET /bookings")
class ListBookingsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-01: lists active bookings in ascending ID order")
    void listsBookingsInIdOrder() {
        // Given
        long firstId = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));
        long secondId = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));

        // When
        List<Long> ids = ids(lodge.bookings().list());

        // Then
        assertThat(ids).contains(firstId, secondId).doesNotHaveDuplicates().isSorted();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("BKG-02: lists only the bookings of the requested cabin, with all their fields")
    void filtersByCabin() {
        // Given
        CabinRequest cabin = TestRequests.cabin();
        BookingRequest wanted = TestRequests.booking(lodge.existingCabin(cabin));
        long wantedId = lodge.existingBooking(wanted);
        lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));

        // When
        Response response = lodge.bookings().listForCabin(wanted.cabinId());

        // Then
        List<Map<String, ?>> bookings = response.then().spec(json(200)).extract().path("$");
        assertThat(bookings).singleElement()
                .satisfies(booking -> assertBooking(booking, wantedId, wanted, NIGHTS, cabin.nightlyRate()));
    }

    @Test
    @DisplayName("Returns an empty list for a cabin without bookings")
    void returnsEmptyListForCabinWithoutBookings() {
        // Given
        long cabinId = lodge.existingCabin(TestRequests.cabin());

        // When
        List<Long> ids = bookingIds(lodge, cabinId);

        // Then
        assertThat(ids).isEmpty();
    }

    @Test
    @DisplayName("BKG-03: returns an empty list for an unknown cabin")
    void returnsEmptyListForUnknownCabin() {
        // Given
        long unknownCabinId = lodge.unknownCabinId();

        // When
        List<Long> ids = bookingIds(lodge, unknownCabinId);

        // Then
        assertThat(ids).isEmpty();
    }

    @Test
    @DisplayName("BKG-04: returns 400 for a non-numeric cabin ID")
    void rejectsNonNumericCabinId() {
        // When
        Response response = lodge.bookings().listForCabin("abc");

        // Then
        response.then().spec(invalidField("cabinId"));
    }
}
