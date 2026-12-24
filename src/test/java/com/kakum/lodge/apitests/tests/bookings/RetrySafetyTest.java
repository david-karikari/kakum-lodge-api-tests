package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.noContent;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertStored;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.assertNotReplayed;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.assertReplayOf;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.createdId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("bookings")
@Tag("idempotency")
@Epic("Bookings")
@Feature("Idempotency")
@Story("Repeated requests")
@DisplayName("Retry safety of POST /bookings")
class RetrySafetyTest {

    private static final int MAX_KEY_LENGTH = 255;

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private final CabinRequest cabin = TestRequests.cabin();
    private final String key = UUID.randomUUID().toString();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-01: repeating a request with the same key replays the response and creates one booking")
    void replaysRepeatedRequest() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        Response original = lodge.bookings().create(request, key);
        long id = createdId(original);
        assertNotReplayed(original);

        // When
        Response retry = lodge.bookings().create(request, key);

        // Then
        assertReplayOf(original, retry);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
        assertStored(lodge, id, request, NIGHTS, cabin.nightlyRate());
        assertThat(historyTypes(id)).containsExactly("CREATED");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-02: rejects a key that was used for a different request")
    void rejectsKeyUsedForDifferentRequest() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long id = createdId(lodge.bookings().create(request, key));

        // When: these dates are free, so only the key can cause a conflict
        Response response = lodge.bookings().create(request.withDates("2030-06-20", "2030-06-22"), key);

        // Then
        response.then().spec(error(409));
        assertNotReplayed(response);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
        assertStored(lodge, id, request, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-03: treats the same request with another key as new, so its dates conflict")
    void treatsAnotherKeyAsNewRequest() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long id = createdId(lodge.bookings().create(request, key));

        // When
        Response response = lodge.bookings().create(request, UUID.randomUUID().toString());

        // Then
        response.then().spec(error(409));
        assertNotReplayed(response);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
    }

    @Test
    @DisplayName("Creates two bookings for different keys when the dates do not overlap")
    void createsBookingForEachKey() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long firstId = createdId(lodge.bookings().create(request, key));

        // When
        Response response = lodge.bookings()
                .create(request.withDates("2030-06-20", "2030-06-22"), UUID.randomUUID().toString());

        // Then
        long secondId = createdId(response);
        assertNotReplayed(response);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(firstId, secondId);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-04: without a key, rejects a repeated request because its dates are taken")
    void rejectsRepeatedRequestWithoutKey() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        Response original = lodge.bookings().create(request);
        long id = createdId(original);
        assertNotReplayed(original);

        // When
        Response repeated = lodge.bookings().create(request);

        // Then
        repeated.then().spec(error(409));
        assertNotReplayed(repeated);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("IDM-05: an invalid request does not use up its key")
    void acceptsCorrectedRequestWithSameKey() {
        // Given
        BookingRequest valid = TestRequests.booking(lodge.existingCabin(cabin));
        lodge.bookings().create(valid.withGuests(0), key).then().spec(invalidField("guests"));

        // When
        Response response = lodge.bookings().create(valid, key);

        // Then
        long id = createdId(response);
        assertNotReplayed(response);
        assertThat(bookingIds(lodge, valid.cabinId())).containsExactly(id);
        assertStored(lodge, id, valid, NIGHTS, cabin.nightlyRate());
    }

    @Test
    @DisplayName("A request rejected for its dates does not use up its key")
    void acceptsSameRequestOnceDatesAreFree() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long blockingId = lodge.existingBooking(TestRequests.booking(request.cabinId()));
        lodge.bookings().create(request, key).then().spec(error(409));
        lodge.bookings().cancel(blockingId).then().spec(noContent());

        // When
        Response response = lodge.bookings().create(request, key);

        // Then
        long id = createdId(response);
        assertNotReplayed(response);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
    }

    @Test
    @DisplayName("IDM-06: replays a request with the same values in another JSON layout")
    void replaysRequestInAnotherLayout() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        Response original = lodge.bookings().create(request, key);
        long id = createdId(original);
        // Locale.ROOT: some languages have their own digits, which JSON does not allow
        String reordered = String.format(Locale.ROOT, """
                {
                  "phone" : "%s",  "guestName" : "%s",
                  "guests" : %d,
                  "checkOut" : "%s",  "checkIn" : "%s",
                  "cabinId" : %d
                }
                """, request.phone(), request.guestName(), request.guests(), request.checkOut(),
                request.checkIn(), request.cabinId());

        // When
        Response retry = lodge.bookings().create(reordered, key);

        // Then
        assertReplayOf(original, retry);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
    }

    @Test
    @DisplayName("IDM-07: replays the original response after the booking was updated, and keeps the update")
    void replaysOriginalResponseAfterUpdate() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        Response original = lodge.bookings().create(request, key);
        long id = createdId(original);
        BookingRequest extended = request.withDates(CHECK_IN, "2030-06-16");
        lodge.bookings().update(id, extended).then().spec(json(200));

        // When
        Response retry = lodge.bookings().create(request, key);

        // Then
        assertReplayOf(original, retry);
        assertBooking(retry.path("$"), id, request, NIGHTS, cabin.nightlyRate());
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
        assertStored(lodge, id, extended, 6, cabin.nightlyRate());
    }

    @Test
    @DisplayName("IDM-08: replays the original response after the booking was cancelled, and does not restore it")
    void replaysOriginalResponseAfterCancellation() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        Response original = lodge.bookings().create(request, key);
        long id = createdId(original);
        lodge.bookings().cancel(id).then().spec(noContent());

        // When
        Response retry = lodge.bookings().create(request, key);

        // Then
        assertReplayOf(original, retry);
        lodge.bookings().getByLocation(retry.header("Location")).then().spec(error(404));
        assertThat(bookingIds(lodge, request.cabinId())).isEmpty();
        assertThat(historyTypes(id)).containsExactly("CREATED", "CANCELLED");
    }

    static Stream<Arguments> invalidKeys() {
        return Stream.of(
                argumentSet("blank", " "),
                argumentSet("one character too long", keyOfLength(MAX_KEY_LENGTH + 1)));
    }

    @ParameterizedTest
    @MethodSource("invalidKeys")
    @DisplayName("IDM-09: rejects an invalid key and creates nothing")
    void rejectsInvalidKey(String invalidKey) {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));

        // When
        Response response = lodge.bookings().create(request, invalidKey);

        // Then
        response.then().spec(invalidField("Idempotency-Key"));
        assertThat(bookingIds(lodge, request.cabinId())).isEmpty();
    }

    @Test
    @Severity(SeverityLevel.MINOR)
    @DisplayName("IDM-10: accepts a key of the maximum length and replays it")
    void acceptsLongestKey() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        String longestKey = keyOfLength(MAX_KEY_LENGTH);
        Response original = lodge.bookings().create(request, longestKey);
        long id = createdId(original);
        assertNotReplayed(original);

        // When
        Response retry = lodge.bookings().create(request, longestKey);

        // Then
        assertReplayOf(original, retry);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(id);
    }

    /** Unique, because keys are shared by every client of the API. */
    private static String keyOfLength(int length) {
        String unique = UUID.randomUUID().toString();
        return unique + "k".repeat(length - unique.length());
    }

    private List<String> historyTypes(long id) {
        return lodge.bookings().history(id).then().spec(json(200)).extract().path("type");
    }
}
