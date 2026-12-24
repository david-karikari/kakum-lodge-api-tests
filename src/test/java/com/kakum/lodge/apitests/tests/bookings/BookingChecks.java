package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.tests.JsonValueChecks.assertMoney;
import static com.kakum.lodge.apitests.tests.JsonValueChecks.assertWholeNumber;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.model.BookingRequest;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Checks shared by the booking tests. */
final class BookingChecks {

    private BookingChecks() {
    }

    /** All required fields are present with the right types, and match what was sent. Extra fields are allowed. */
    static void assertBooking(Map<String, ?> booking, long id, BookingRequest expected, int nights,
                              BigDecimal nightlyRate) {
        assertThat(booking).containsKeys(
                "id", "cabinId", "checkIn", "checkOut", "guests", "guestName", "phone", "nights", "totalPrice");
        assertWholeNumber(booking.get("id"), id);
        assertWholeNumber(booking.get("cabinId"), expected.cabinId());
        assertThat(booking.get("checkIn")).as("checkIn").isEqualTo(expected.checkIn());
        assertThat(booking.get("checkOut")).as("checkOut").isEqualTo(expected.checkOut());
        assertWholeNumber(booking.get("guests"), expected.guests());
        assertThat(booking.get("guestName")).as("guestName").isEqualTo(expected.guestName());
        assertThat(booking.get("phone")).as("phone").isEqualTo(expected.phone());
        assertWholeNumber(booking.get("nights"), nights);
        assertMoney(booking.get("totalPrice"), nightlyRate.multiply(BigDecimal.valueOf(nights)));
    }

    static void assertStored(TestLodge lodge, long id, BookingRequest expected, int nights, BigDecimal nightlyRate) {
        Response stored = lodge.bookings().get(id);
        stored.then().spec(json(200));
        assertBooking(stored.path("$"), id, expected, nights, nightlyRate);
    }

    /** The IDs of a cabin's active bookings. */
    static List<Long> bookingIds(TestLodge lodge, long cabinId) {
        return ids(lodge.bookings().listForCabin(cabinId));
    }

    static List<Long> ids(Response list) {
        List<Map<String, ?>> bookings = list.then().spec(json(200)).extract().path("$");
        return bookings.stream().map(booking -> ((Number) booking.get("id")).longValue()).toList();
    }
}
