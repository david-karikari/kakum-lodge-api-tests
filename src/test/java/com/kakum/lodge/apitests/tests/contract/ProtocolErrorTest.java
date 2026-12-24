package com.kakum.lodge.apitests.tests.contract;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.contract.ApiContract;
import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** The API's README promises these errors, but its OpenAPI description leaves them out (GAP-02). */
@Tag("contract")
@Tag("protocol")
@Epic("API contract")
@Feature("Contract validation")
@Story("Error responses")
@DisplayName("CTR-04: undocumented errors have the same structure")
class ProtocolErrorTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("PRT-01: returns 405 and the allowed methods for an unsupported method")
    void rejectsUnsupportedMethod() {
        // Given
        long id = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));

        // When
        Response response = lodge.request().patch("/api/v1/bookings/{id}", id);

        // Then
        assertApiError(response, 405);
        assertThat(response.header("Allow")).as("Allow").isNotNull();
        assertThat(response.header("Allow").split("\\s*,\\s*")).contains("GET", "PUT", "DELETE");
    }

    @Test
    @Severity(SeverityLevel.MINOR)
    @DisplayName("PRT-02: returns 406 for a response format that is not offered")
    void rejectsUnavailableResponseFormat() {
        // When
        Response response = lodge.request().accept(ContentType.XML).get("/api/v1/cabins");

        // Then
        assertApiError(response, 406);
    }

    @Test
    @DisplayName("Returns 415 for a body that is not JSON (status: PRT-03)")
    void rejectsUnsupportedContentType() {
        // When
        Response response = lodge.request().contentType(ContentType.TEXT).body("a cabin").post("/api/v1/cabins");

        // Then
        assertApiError(response, 415);
    }

    @Test
    @Severity(SeverityLevel.MINOR)
    @DisplayName("PRT-04: returns 404 for an unknown path")
    void rejectsUnknownPath() {
        // When
        Response response = lodge.request().get("/api/v1/unknown");

        // Then
        assertApiError(response, 404);
    }

    private void assertApiError(Response response, int status) {
        response.then().spec(error(status));
        assertThat(lodge.contract().violations("ApiError", ApiContract.json(response.asString()))).isEmpty();
    }
}
