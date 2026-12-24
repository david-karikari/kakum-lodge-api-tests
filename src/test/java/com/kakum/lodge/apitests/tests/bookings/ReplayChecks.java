package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.response.Response;

/** Checks shared by the retry tests. */
final class ReplayChecks {

    private static final String REPLAYED = "Idempotent-Replayed";

    private ReplayChecks() {
    }

    /** The retry returned the original response, marked as a replay. */
    static void assertReplayOf(Response original, Response retry) {
        retry.then().spec(json(201));
        assertThat(isReplayed(retry)).as(REPLAYED).isTrue();
        assertThat(retry.<Object>path("$")).as("replayed body").isEqualTo(original.path("$"));
        assertThat(retry.header("Location")).as("replayed Location").isNotNull()
                .isEqualTo(original.header("Location"));
    }

    static void assertNotReplayed(Response response) {
        assertThat(isReplayed(response)).as(REPLAYED).isFalse();
    }

    /** The header is either absent or {@code true}; the API promises no other value. */
    static boolean isReplayed(Response response) {
        String header = response.header(REPLAYED);
        assertThat(header).as(REPLAYED).isIn(null, "true");
        return header != null;
    }

    static long createdId(Response response) {
        return response.then().spec(json(201)).extract().<Number>path("id").longValue();
    }
}
