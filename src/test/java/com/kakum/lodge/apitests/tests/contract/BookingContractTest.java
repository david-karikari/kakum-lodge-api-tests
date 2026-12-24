package com.kakum.lodge.apitests.tests.contract;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.contract.ApiContract;
import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import tools.jackson.databind.JsonNode;

@Tag("contract")
@Tag("bookings")
@Epic("API contract")
@Feature("Contract validation")
@Story("Booking responses")
@DisplayName("CTR-02 and CTR-05: successful booking responses match the contract")
class BookingContractTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /bookings")
    void listMatchesContract() {
        // Given
        lodge.existingBooking(newBooking());

        // When
        Response response = lodge.bookings().list();

        // Then
        lodge.contract().assertMatches(response, "GET /bookings", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("GET /bookings/{id}")
    void bookingMatchesContract() {
        // Given
        long id = lodge.existingBooking(newBooking());

        // When
        Response response = lodge.bookings().get(id);

        // Then
        lodge.contract().assertMatches(response, "GET /bookings/{id}", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /bookings")
    void createdBookingMatchesContract() {
        // Given
        BookingRequest request = newBooking();

        // When
        Response response = lodge.bookings().create(request);

        // Then
        lodge.contract().assertMatches(response, "POST /bookings", 201);
        assertThat(response.header("Location")).as("Location").isNotNull();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("POST /bookings, replayed")
    void replayedBookingMatchesContract() {
        // Given
        BookingRequest request = newBooking();
        String key = UUID.randomUUID().toString();
        lodge.bookings().create(request, key).then().spec(json(201));

        // When
        Response replay = lodge.bookings().create(request, key);

        // Then
        lodge.contract().assertMatches(replay, "POST /bookings", 201);
        assertThat(replay.header("Location")).as("Location").isNotNull();
        assertThat(replay.header("Idempotent-Replayed")).as("Idempotent-Replayed").isNotNull();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("PUT /bookings/{id}")
    void updatedBookingMatchesContract() {
        // Given
        BookingRequest request = newBooking();
        long id = lodge.existingBooking(request);

        // When
        Response response = lodge.bookings().update(id, request.withGuests(3));

        // Then
        lodge.contract().assertMatches(response, "PUT /bookings/{id}", 200);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("DELETE /bookings/{id}")
    void cancellationMatchesContract() {
        // Given
        long id = lodge.existingBooking(newBooking());

        // When
        Response response = lodge.bookings().cancel(id);

        // Then
        lodge.contract().assertMatches(response, "DELETE /bookings/{id}", 204);
    }

    /** The published schema requires no fields (GAP-01), so the structure of history is checked here by hand. */
    @Test
    @Tag("history")
    @DisplayName("CTR-05: GET /bookings/{id}/history")
    void historyHasDescribedStructure() {
        // Given
        ApiContract contract = lodge.contract();
        BookingRequest request = newBooking();
        long id = lodge.existingBooking(request);
        lodge.bookings().update(id, request.withGuests(3)).then().spec(json(200));
        lodge.bookings().cancel(id).then().statusCode(204);

        // When
        Response response = lodge.bookings().history(id);

        // Then
        response.then().spec(json(200));
        JsonNode events = ApiContract.json(response.asString());
        assertThat(events).hasSize(3).allSatisfy(event -> {
            assertThat(event.propertyNames())
                    .contains("eventId", "bookingId", "type", "occurredAt", "before", "after");
            assertThat(event.get("eventId").isIntegralNumber()).as("eventId is an integer").isTrue();
            assertThat(event.get("bookingId").isIntegralNumber()).as("bookingId is an integer").isTrue();
            assertThat(event.get("occurredAt").asString()).endsWith("Z").satisfies(Instant::parse);
        });
        assertEvent(contract, events.get(0), "CREATED", false, true);
        assertEvent(contract, events.get(1), "UPDATED", true, true);
        assertEvent(contract, events.get(2), "CANCELLED", true, false);
    }

    private static void assertEvent(ApiContract contract, JsonNode event, String type, boolean before, boolean after) {
        assertThat(event.get("type").asString()).isEqualTo(type);
        assertSnapshot(contract, type + " before", event.get("before"), before);
        assertSnapshot(contract, type + " after", event.get("after"), after);
    }

    private static void assertSnapshot(ApiContract contract, String name, JsonNode snapshot, boolean expected) {
        assertThat(!snapshot.isNull()).as("%s is a booking", name).isEqualTo(expected);
        if (expected) {
            assertThat(contract.violations("BookingResponse", snapshot)).as(name).isEmpty();
        }
    }

    private BookingRequest newBooking() {
        return TestRequests.booking(lodge.existingCabin(TestRequests.cabin()));
    }
}
