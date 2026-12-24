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

/** Checks that defects which were fixed in the API do not return. TESTPLAN.md section 14.1 describes them. */
@Tag("contract")
@Epic("API contract")
@Feature("Contract validation")
@Story("Fixed defects")
@DisplayName("Fixed contract defects")
class ContractFixedDefectsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("DEF-04: booking history matches its published schema")
    @Description("Fixed defect. The published schema required \"before\" and \"after\" to be null and a booking at the "
            + "same time, so no real response matched it.")
    void historyMatchesPublishedSchema() {
        // Given
        long id = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));

        // When
        Response response = lodge.bookings().history(id);

        // Then
        lodge.contract().assertMatches(response, "GET /bookings/{id}/history", 200);
    }
}
