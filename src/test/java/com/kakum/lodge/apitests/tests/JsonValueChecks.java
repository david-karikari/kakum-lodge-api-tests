package com.kakum.lodge.apitests.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

/** Checks the type and value of single JSON values. */
public final class JsonValueChecks {

    private JsonValueChecks() {
    }

    public static void assertWholeNumber(Object actual, long expected) {
        assertThat(actual).isInstanceOfAny(Integer.class, Long.class);
        assertThat(((Number) actual).longValue()).isEqualTo(expected);
    }

    /** Compares amounts, so 100 and 100.00 are equal. */
    public static void assertMoney(Object actual, BigDecimal expected) {
        assertThat(actual).isInstanceOf(Number.class);
        assertThat(new BigDecimal(actual.toString())).isEqualByComparingTo(expected);
    }
}
