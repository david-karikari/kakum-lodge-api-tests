package com.kakum.lodge.apitests.tests.contract;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Asserts the correct result for confirmed API defects, so these tests fail until the API is fixed. See TESTPLAN.md
 * section 14.1. Run with {@code -Pknown-defects}.
 */
@Tag("contract")
@Tag("known-defect")
@Epic("API contract")
@Feature("Contract validation")
@Story("Known defects")
@DisplayName("Known contract defects")
class ContractKnownDefectsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("DEF-04: booking history matches its published schema")
    @Description("Known defect. The published schema requires \"before\" and \"after\" to be null and a booking at the "
            + "same time, so no real response matches it.")
    void historyMatchesPublishedSchema() {
        // Given
        long id = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));

        // When
        Response response = lodge.bookings().history(id);

        // Then
        lodge.contract().assertMatches(response, "GET /bookings/{id}/history", 200);
    }
}
