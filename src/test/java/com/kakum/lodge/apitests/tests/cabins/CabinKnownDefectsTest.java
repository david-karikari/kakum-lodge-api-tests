package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Asserts the correct result for confirmed API defects, so these tests fail until the API is fixed. See TESTPLAN.md
 * section 14.1. Run with {@code -Pknown-defects}.
 */
@Tag("cabins")
@Tag("known-defect")
@DisplayName("Known cabin defects")
class CabinKnownDefectsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("DEF-01: returns 400 for a null character in the name")
    void rejectsNullCharacterInName() {
        // When
        Response response = lodge.cabins().create(TestRequests.cabin().withName("Cabin\u0000"));

        // Then
        response.then().spec(error(400));
    }

    @Test
    @DisplayName("DEF-05: returns 400 for a decimal number of sleeping places")
    void rejectsDecimalSleeps() {
        // When
        Response response = lodge.cabins()
                .create(Map.of("name", TestRequests.cabin().name(), "sleeps", 1.9, "nightlyRate", 100));

        // Then
        response.then().spec(error(400));
    }
}
