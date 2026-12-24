package com.kakum.lodge.apitests.tests.cabins;

import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.model.CabinRequest;
import java.math.BigDecimal;
import java.util.Map;

/** Checks shared by the cabin tests. */
final class CabinChecks {

    private CabinChecks() {
    }

    /** All required fields are present with the right types, and match what was sent. Extra fields are allowed. */
    static void assertCabin(Map<String, ?> cabin, long id, CabinRequest expected) {
        assertThat(cabin).containsKeys("id", "name", "sleeps", "nightlyRate");
        assertWholeNumber(cabin.get("id"), id);
        assertThat(cabin.get("name")).as("name").isEqualTo(expected.name());
        assertWholeNumber(cabin.get("sleeps"), expected.sleeps());
        assertMoney(cabin.get("nightlyRate"), expected.nightlyRate());
    }

    static void assertWholeNumber(Object actual, long expected) {
        assertThat(actual).isInstanceOfAny(Integer.class, Long.class);
        assertThat(((Number) actual).longValue()).isEqualTo(expected);
    }

    /** Compares amounts, so 100 and 100.00 are equal. */
    static void assertMoney(Object actual, BigDecimal expected) {
        assertThat(actual).isInstanceOf(Number.class);
        assertThat(new BigDecimal(actual.toString())).isEqualByComparingTo(expected);
    }
}
