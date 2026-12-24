package com.kakum.lodge.apitests.tests.cabins;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.CabinRequest;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;

/** Cabins with exactly one invalid value, each with the name of that field. Used for both create and update. */
final class InvalidCabins {

    static final String ONE_INVALID_VALUE =
            "com.kakum.lodge.apitests.tests.cabins.InvalidCabins#oneInvalidValue";

    private InvalidCabins() {
    }

    static Stream<Arguments> oneInvalidValue() {
        CabinRequest valid = TestRequests.cabin();
        return Stream.of(
                argumentSet("blank name", valid.withName(" "), "name"),
                argumentSet("name of 101 characters", valid.withName("x".repeat(101)), "name"),
                argumentSet("sleeps 0", valid.withSleeps(0), "sleeps"),
                argumentSet("rate 0", valid.withNightlyRate("0"), "nightlyRate"),
                argumentSet("negative rate", valid.withNightlyRate("-1"), "nightlyRate"),
                argumentSet("rate with 3 decimals", valid.withNightlyRate("100.005"), "nightlyRate"));
    }
}
