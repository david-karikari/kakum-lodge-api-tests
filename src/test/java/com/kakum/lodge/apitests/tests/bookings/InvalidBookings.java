package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_OUT;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;

/**
 * Changes that make a valid booking invalid in exactly one way, each with the field that the API must name. Used for
 * both create and update.
 */
final class InvalidBookings {

    static final String ONE_FAULT = "com.kakum.lodge.apitests.tests.bookings.InvalidBookings#oneFault";

    private InvalidBookings() {
    }

    static Stream<Arguments> oneFault() {
        int tooManyGuests = TestRequests.cabin().sleeps() + 1;
        return Stream.of(
                fault("no guests", booking -> booking.withGuests(0), "guests"),
                fault("more guests than the cabin sleeps", booking -> booking.withGuests(tooManyGuests), "guests"),
                fault("blank guest name", booking -> booking.withGuestName(" "), "guestName"),
                fault("guest name of 101 characters", booking -> booking.withGuestName("x".repeat(101)), "guestName"),
                fault("phone with letters", booking -> booking.withPhone("call me"), "phone"),
                fault("phone of 31 characters", booking -> booking.withPhone("0".repeat(31)), "phone"),
                fault("check-out before check-in", booking -> booking.withDates(CHECK_OUT, CHECK_IN), "checkOut"),
                fault("check-out on the check-in day", booking -> booking.withDates(CHECK_IN, CHECK_IN), "checkOut"),
                fault("stay of 366 nights", booking -> booking.withDates("2032-01-01", "2033-01-01"), "checkOut"),
                fault("impossible date", booking -> booking.withDates("2030-02-30", "2030-03-04"), "checkIn"));
    }

    private static Arguments fault(String name, UnaryOperator<BookingRequest> change, String field) {
        return argumentSet(name, change, field);
    }
}
