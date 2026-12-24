package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.tests.cabins.CabinChecks.assertCabin;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("cabins")
@Epic("Cabins")
@Feature("Cabin management")
@Story("View a cabin")
@DisplayName("GET /cabins/{id}")
class GetCabinTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-02: returns an existing cabin with all its fields")
    void returnsExistingCabin() {
        // Given
        CabinRequest request = TestRequests.cabin();
        long id = lodge.existingCabin(request);

        // When
        Response response = lodge.cabins().get(id);

        // Then
        response.then().spec(json(200));
        assertCabin(response.path("$"), id, request);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-03: returns 404 for an unknown cabin")
    void rejectsUnknownCabin() {
        // Given
        long unknownId = lodge.unknownCabinId();

        // When
        Response response = lodge.cabins().get(unknownId);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("CAB-04: returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.cabins().get("abc");

        // Then
        response.then().spec(invalidField("id"));
    }
}
