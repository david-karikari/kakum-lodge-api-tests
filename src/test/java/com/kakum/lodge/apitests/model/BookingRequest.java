package com.kakum.lodge.apitests.model;

/** Body for creating or replacing a booking. Dates are ISO text, sent exactly as written. */
public record BookingRequest(
        long cabinId, String checkIn, String checkOut, int guests, String guestName, String phone) {

    public BookingRequest withCabinId(long newCabinId) {
        return new BookingRequest(newCabinId, checkIn, checkOut, guests, guestName, phone);
    }

    public BookingRequest withDates(String newCheckIn, String newCheckOut) {
        return new BookingRequest(cabinId, newCheckIn, newCheckOut, guests, guestName, phone);
    }

    public BookingRequest withGuests(int newGuests) {
        return new BookingRequest(cabinId, checkIn, checkOut, newGuests, guestName, phone);
    }

    public BookingRequest withGuestName(String newGuestName) {
        return new BookingRequest(cabinId, checkIn, checkOut, guests, newGuestName, phone);
    }

    public BookingRequest withPhone(String newPhone) {
        return new BookingRequest(cabinId, checkIn, checkOut, guests, guestName, newPhone);
    }
}
