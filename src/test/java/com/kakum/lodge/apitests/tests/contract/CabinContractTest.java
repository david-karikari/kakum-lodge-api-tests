package com.kakum.lodge.apitests.tests.contract;

import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_OUT;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("contract")
@Tag("cabins")
@Epic("API contract")
@Feature("Contract validation")
@Story("Cabin responses")
@DisplayName("CTR-02: successful cabin responses match the contract")
class CabinContractTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /cabins")
    void listMatchesContract() {
        // Given
        lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().list();

        // Then
        lodge.contract().assertMatches(response, "GET /cabins", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /cabins/{id}")
    void cabinMatchesContract() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().get(id);

        // Then
        lodge.contract().assertMatches(response, "GET /cabins/{id}", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /cabins/available")
    void offersMatchContract() {
        // Given
        lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().available(Map.of("checkIn", CHECK_IN, "checkOut", CHECK_OUT));

        // Then
        lodge.contract().assertMatches(response, "GET /cabins/available", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /cabins")
    void createdCabinMatchesContract() {
        // When
        Response response = lodge.cabins().create(TestRequests.cabin());

        // Then
        lodge.contract().assertMatches(response, "POST /cabins", 201);
        assertThat(response.header("Location")).as("Location").isNotNull();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("PUT /cabins/{id}")
    void updatedCabinMatchesContract() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().update(id, TestRequests.cabin());

        // Then
        lodge.contract().assertMatches(response, "PUT /cabins/{id}", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE /cabins/{id}")
    void deletionMatchesContract() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().delete(id);

        // Then
        lodge.contract().assertMatches(response, "DELETE /cabins/{id}", 204);
    }
}
