package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Asserts the correct result for confirmed API defects, so these tests fail until the API is fixed. See TESTPLAN.md
 * section 14.1. Run with {@code -Pknown-defects}.
 */
@Tag("bookings")
@Tag("known-defect")
@Epic("Bookings")
@Feature("Booking management")
@Story("Known defects")
@DisplayName("Known booking defects")
class BookingKnownDefectsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("DEF-01: returns 400 for a null character in the guest name")
    @Description("Known defect. The API returns 500. Its documentation promises 400 for an invalid body.")
    void rejectsNullCharacterInGuestName() {
        // Given
        BookingRequest valid = TestRequests.booking(lodge.existingCabin(TestRequests.cabin()));

        // When
        Response response = lodge.bookings().create(valid.withGuestName("Ama\u0000"));

        // Then
        response.then().spec(error(400));
    }

    @Test
    @DisplayName("DEF-02: returns 400 for a date that the API cannot store")
    @Description("Known defect. The API returns 500. Its documentation promises 400 for an invalid body.")
    void rejectsDateOutOfRange() {
        // Given
        BookingRequest valid = TestRequests.booking(lodge.existingCabin(TestRequests.cabin()));

        // When
        Response response = lodge.bookings().create(valid.withDates("+6000000-01-01", "+6000000-01-02"));

        // Then
        response.then().spec(error(400));
    }

    @Test
    @DisplayName("DEF-05: returns 400 for a decimal number of guests")
    @Description("Known defect. The API cuts the decimal to a whole number and accepts the request.")
    void rejectsDecimalGuests() {
        // Given
        long cabinId = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.bookings().create(body(cabinId, new BigDecimal("1.9")));

        // Then
        response.then().spec(error(400));
    }

    @Test
    @DisplayName("DEF-05: returns 400 for a decimal cabin ID")
    @Description("Known defect. The API cuts the decimal to a whole number and accepts the request.")
    void rejectsDecimalCabinId() {
        // Given
        BigDecimal cabinId = BigDecimal.valueOf(lodge.existingCabin(TestRequests.cabin()));

        // When
        Response response = lodge.bookings().create(body(cabinId.add(new BigDecimal("0.7")), 2));

        // Then
        response.then().spec(error(400));
    }

    /** A valid body whose numbers may be decimals, which {@link BookingRequest} does not allow. */
    private static Map<String, Object> body(Number cabinId, Number guests) {
        BookingRequest valid = TestRequests.booking(cabinId.longValue());
        return Map.of("cabinId", cabinId, "checkIn", valid.checkIn(), "checkOut", valid.checkOut(),
                "guests", guests, "guestName", valid.guestName(), "phone", valid.phone());
    }
}
