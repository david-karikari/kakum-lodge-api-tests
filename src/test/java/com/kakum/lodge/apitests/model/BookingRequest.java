package com.kakum.lodge.apitests.model;

/** Body for creating a booking. Dates are ISO text, sent exactly as written. */
public record BookingRequest(
        long cabinId, String checkIn, String checkOut, int guests, String guestName, String phone) {
}
