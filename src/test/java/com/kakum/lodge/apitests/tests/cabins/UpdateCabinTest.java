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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("cabins")
@Epic("Cabins")
@Feature("Cabin management")
@Story("Update a cabin")
@DisplayName("PUT /cabins/{id}")
class UpdateCabinTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-08: replaces and stores all values")
    void updatesCabin() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());
        CabinRequest changed = TestRequests.cabin().withSleeps(6).withNightlyRate("99.99");

        // When
        Response response = lodge.cabins().update(id, changed);

        // Then
        response.then().spec(json(200));
        assertCabin(response.path("$"), id, changed);
        assertStored(id, changed);
    }

    @Test
    @DisplayName("CAB-09: returns 404 for an unknown cabin")
    void rejectsUnknownCabin() {
        // Given
        long unknownId = lodge.unknownCabinId();

        // When
        Response response = lodge.cabins().update(unknownId, TestRequests.cabin());

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.cabins().update("abc", TestRequests.cabin());

        // Then
        response.then().spec(invalidField("id"));
    }

    @ParameterizedTest
    @MethodSource(InvalidCabins.ONE_INVALID_VALUE)
    @DisplayName("CAB-10: names the invalid field and changes nothing")
    void rejectsInvalidValue(CabinRequest invalid, String field) {
        // Given
        CabinRequest original = TestRequests.cabin();
        long id = lodge.existingCabin(original);

        // When
        Response response = lodge.cabins().update(id, invalid);

        // Then
        response.then().spec(invalidField(field));
        assertStored(id, original);
    }

    @Test
    @DisplayName("CAB-11: returns 409 when a booked party would no longer fit")
    void rejectsCapacityBelowBookedParty() {
        // Given
        CabinRequest original = TestRequests.cabin();
        long id = lodge.existingCabin(original);
        lodge.existingBooking(TestRequests.booking(id, original.sleeps()));

        // When
        Response response = lodge.cabins().update(id, original.withSleeps(original.sleeps() - 1));

        // Then
        response.then().spec(error(409));
        assertStored(id, original);
    }

    private void assertStored(long id, CabinRequest expected) {
        Response stored = lodge.cabins().get(id);
        stored.then().spec(json(200));
        assertCabin(stored.path("$"), id, expected);
    }
}
