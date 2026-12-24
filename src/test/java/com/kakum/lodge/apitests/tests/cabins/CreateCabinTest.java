package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.tests.cabins.CabinChecks.assertCabin;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("cabins")
@Epic("Cabins")
@Feature("Cabin management")
@Story("Create a cabin")
@DisplayName("POST /cabins")
class CreateCabinTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-05: creates a cabin that its Location returns")
    void createsCabin() {
        // Given
        CabinRequest request = TestRequests.cabin();

        // When
        Response response = lodge.cabins().create(request);

        // Then
        response.then().spec(json(201));
        long id = response.<Number>path("id").longValue();
        assertCabin(response.path("$"), id, request);

        String location = response.header("Location");
        assertThat(location).as("Location").isNotNull().endsWith("/api/v1/cabins/" + id);
        Response stored = lodge.cabins().getByLocation(location);
        stored.then().spec(json(200));
        assertCabin(stored.path("$"), id, request);
    }

    static Stream<Arguments> validBoundaries() {
        CabinRequest valid = TestRequests.cabin();
        return Stream.of(
                argumentSet("name of 100 characters", valid.withName("x".repeat(100))),
                argumentSet("sleeps 1", valid.withSleeps(1)),
                argumentSet("rate 0.01", valid.withNightlyRate("0.01")));
    }

    @ParameterizedTest
    @MethodSource("validBoundaries")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-05: accepts the smallest and longest valid values")
    void acceptsValidBoundaries(CabinRequest request) {
        // When
        Response response = lodge.cabins().create(request);

        // Then
        response.then().spec(json(201));
        assertCabin(response.path("$"), response.<Number>path("id").longValue(), request);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-06: names every missing field when the body is empty")
    void rejectsEmptyBody() {
        // When
        Response response = lodge.cabins().create("{}");

        // Then
        response.then()
                .spec(invalidField("name"))
                .spec(invalidField("sleeps"))
                .spec(invalidField("nightlyRate"));
    }

    @ParameterizedTest
    @MethodSource(InvalidCabins.ONE_INVALID_VALUE)
    @DisplayName("CAB-07: names the invalid field")
    void rejectsInvalidValue(CabinRequest request, String field) {
        // When
        Response response = lodge.cabins().create(request);

        // Then
        response.then().spec(invalidField(field));
    }

    @Test
    @DisplayName("Returns 400 for malformed JSON")
    void rejectsMalformedJson() {
        // When
        Response response = lodge.cabins().create("{\"name\": ");

        // Then
        response.then().spec(error(400));
    }

    @Test
    @Tag("protocol")
    @DisplayName("PRT-03: returns 415 for a body that is not JSON")
    void rejectsUnsupportedContentType() {
        // When
        Response response = lodge.cabins().create("a cabin", ContentType.TEXT);

        // Then
        response.then().spec(error(415));
    }
}
