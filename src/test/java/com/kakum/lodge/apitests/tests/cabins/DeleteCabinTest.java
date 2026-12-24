package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.noContent;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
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
@Story("Delete a cabin")
@DisplayName("DELETE /cabins/{id}")
class DeleteCabinTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-12: deletes a cabin without bookings")
    void deletesCabin() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());

        // When
        Response response = lodge.cabins().delete(id);

        // Then
        response.then().spec(noContent());
        lodge.cabins().get(id).then().spec(error(404));
    }

    @Test
    @DisplayName("CAB-13: returns 404 for a cabin that is already deleted")
    void rejectsUnknownCabin() {
        // Given
        long deletedId = lodge.unknownCabinId();

        // When
        Response response = lodge.cabins().delete(deletedId);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.cabins().delete("abc");

        // Then
        response.then().spec(invalidField("id"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-14: returns 409 for a booked cabin and keeps both records")
    void rejectsBookedCabin() {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());
        long bookingId = lodge.existingBooking(TestRequests.booking(id, 2));

        // When
        Response response = lodge.cabins().delete(id);

        // Then
        response.then().spec(error(409));
        lodge.cabins().get(id).then().spec(json(200));
        lodge.bookings().get(bookingId).then().spec(json(200));
    }
}
