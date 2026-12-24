package com.kakum.lodge.apitests.data;

import com.kakum.lodge.apitests.model.BookingRequest;
import com.kakum.lodge.apitests.model.CabinRequest;
import java.math.BigDecimal;
import java.util.UUID;

/** Valid request bodies. Tests change only what matters to them. */
public final class TestRequests {

    /** The standard stay in TESTPLAN.md section 9: five nights. */
    public static final String CHECK_IN = "2030-06-10";
    public static final String CHECK_OUT = "2030-06-15";
    public static final int NIGHTS = 5;

    private TestRequests() {
    }

    /** A cabin with a unique name that sleeps 4 at 120.50 per night. */
    public static CabinRequest cabin() {
        return new CabinRequest("Test cabin " + UUID.randomUUID(), 4, new BigDecimal("120.50"));
    }

    /** The standard stay for two guests, with a unique invented guest name. */
    public static BookingRequest booking(long cabinId) {
        return booking(cabinId, 2);
    }

    public static BookingRequest booking(long cabinId, int guests) {
        return new BookingRequest(cabinId, CHECK_IN, CHECK_OUT, guests, "Ama Mensah " + UUID.randomUUID(),
                "+233 20 000 0000");
    }
}
