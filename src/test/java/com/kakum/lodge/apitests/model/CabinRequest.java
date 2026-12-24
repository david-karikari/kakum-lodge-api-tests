package com.kakum.lodge.apitests.model;

import java.math.BigDecimal;

/** Body for creating or replacing a cabin. */
public record CabinRequest(String name, Integer sleeps, BigDecimal nightlyRate) {

    public CabinRequest withName(String newName) {
        return new CabinRequest(newName, sleeps, nightlyRate);
    }

    public CabinRequest withSleeps(int newSleeps) {
        return new CabinRequest(name, newSleeps, nightlyRate);
    }

    public CabinRequest withNightlyRate(String newRate) {
        return new CabinRequest(name, sleeps, new BigDecimal(newRate));
    }
}
