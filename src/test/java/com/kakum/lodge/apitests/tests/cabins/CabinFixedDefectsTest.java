package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Checks that defects which were fixed in the API do not return. TESTPLAN.md section 14.1 describes them. */
@Tag("cabins")
@Epic("Cabins")
@Feature("Cabin management")
@Story("Fixed defects")
@DisplayName("Fixed cabin defects")
class CabinFixedDefectsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("DEF-01: returns 400 for a null character in the name")
    @Description("Fixed defect. The API returned 500. Its documentation promises 400 for an invalid body.")
    void rejectsNullCharacterInName() {
        // When
        Response response = lodge.cabins().create(TestRequests.cabin().withName("Cabin\u0000"));

        // Then
        response.then().spec(error(400));
    }

    @Test
    @DisplayName("DEF-05: returns 400 for a decimal number of sleeping places")
    @Description("Fixed defect. The API cut the decimal to a whole number and accepted the request.")
    void rejectsDecimalSleeps() {
        // When
        Response response = lodge.cabins()
                .create(Map.of("name", TestRequests.cabin().name(), "sleeps", 1.9, "nightlyRate", 100));

        // Then
        response.then().spec(error(400));
    }
}
