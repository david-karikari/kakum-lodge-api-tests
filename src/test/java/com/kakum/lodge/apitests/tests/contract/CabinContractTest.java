package com.kakum.lodge.apitests.tests.contract;

import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_OUT;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("contract")
@Tag("cabins")
@DisplayName("CTR-02: successful cabin responses match the contract")
class CabinContractTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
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
    @DisplayName("POST /cabins")
    void createdCabinMatchesContract() {
        // When
        Response response = lodge.cabins().create(TestRequests.cabin());

        // Then
        lodge.contract().assertMatches(response, "POST /cabins", 201);
        assertThat(response.header("Location")).as("Location").isNotNull();
    }

    @Test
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
