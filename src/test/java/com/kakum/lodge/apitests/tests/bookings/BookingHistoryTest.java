package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.error;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.noContent;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.JsonValueChecks.assertWholeNumber;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.assertBooking;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("bookings")
@Tag("history")
@Epic("Bookings")
@Feature("Booking history")
@DisplayName("GET /bookings/{id}/history")
class BookingHistoryTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private final CabinRequest cabin = TestRequests.cabin();

    @Test
    @DisplayName("Records the creation of a booking")
    void recordsCreation() {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(cabin));
        long id = lodge.existingBooking(request);

        // When
        List<Map<String, ?>> events = history(id);

        // Then
        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event).containsKeys("eventId", "bookingId", "type", "occurredAt", "before", "after");
            assertThat(event.get("eventId")).isInstanceOfAny(Integer.class, Long.class);
            assertWholeNumber(event.get("bookingId"), id);
            assertThat(event.get("type")).isEqualTo("CREATED");
            assertThat((String) event.get("occurredAt")).endsWith("Z").satisfies(Instant::parse);
            assertThat(event.get("before")).isNull();
            assertSnapshot(event.get("after"), id, request);
        });
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("HIS-01: lists creation, update and cancellation, oldest first")
    void listsEveryChangeInOrder() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        long id = createUpdateAndCancel(original, original.withGuests(3));

        // When
        List<Map<String, ?>> events = history(id);

        // Then
        assertThat(events).extracting(event -> (String) event.get("type"))
                .containsExactly("CREATED", "UPDATED", "CANCELLED");
        assertThat(events).extracting(event -> ((Number) event.get("eventId")).longValue())
                .isSorted().doesNotHaveDuplicates();
        assertThat(events).allSatisfy(event -> assertWholeNumber(event.get("bookingId"), id));
    }

    @Test
    @DisplayName("HIS-02: shows the booking before and after each change")
    void showsBookingBeforeAndAfterEachChange() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin));
        BookingRequest changed = original.withGuests(3).withGuestName("Kofi Boateng");
        long id = createUpdateAndCancel(original, changed);

        // When
        List<Map<String, ?>> events = history(id);

        // Then
        assertThat(events).hasSize(3);
        assertThat(events.get(0).get("before")).isNull();
        assertSnapshot(events.get(0).get("after"), id, original);
        assertSnapshot(events.get(1).get("before"), id, original);
        assertSnapshot(events.get(1).get("after"), id, changed);
        assertSnapshot(events.get(2).get("before"), id, changed);
        assertThat(events.get(2)).containsEntry("after", null);
    }

    @Test
    @DisplayName("HIS-03: shows only the last four characters of the phone number")
    void masksPhoneNumber() {
        // Given
        BookingRequest original = TestRequests.booking(lodge.existingCabin(cabin)).withPhone("+233 20 555 6789");
        long id = createUpdateAndCancel(original, original.withGuests(3));

        // When
        List<Map<String, ?>> events = history(id);

        // Then
        List<Object> phones = events.stream()
                .flatMap(event -> Stream.of("before", "after").map(event::get))
                .filter(Objects::nonNull)
                .<Object>map(snapshot -> asMap(snapshot).get("phone"))
                .toList();
        assertThat(phones).hasSize(4).allSatisfy(phone -> assertThat((String) phone).matches("\\*+6789"));
    }

    @Test
    @DisplayName("HIS-04: returns 404 for a booking that never existed")
    void rejectsBookingThatNeverExisted() {
        // Given: IDs are assigned in ascending order, so the largest possible one is never reached
        long neverUsedId = Long.MAX_VALUE;

        // When
        Response response = lodge.bookings().history(neverUsedId);

        // Then
        response.then().spec(error(404));
    }

    @Test
    @DisplayName("Returns 400 for a non-numeric ID")
    void rejectsNonNumericId() {
        // When
        Response response = lodge.bookings().history("abc");

        // Then
        response.then().spec(invalidField("id"));
    }

    private long createUpdateAndCancel(BookingRequest original, BookingRequest changed) {
        long id = lodge.existingBooking(original);
        lodge.bookings().update(id, changed).then().spec(json(200));
        lodge.bookings().cancel(id).then().spec(noContent());
        return id;
    }

    private List<Map<String, ?>> history(long id) {
        return lodge.bookings().history(id).then().spec(json(200)).extract().path("$");
    }

    /** Checks everything except the phone number, which HIS-03 covers. */
    private void assertSnapshot(Object snapshot, long id, BookingRequest expected) {
        assertThat(snapshot).isInstanceOf(Map.class);
        Map<String, ?> booking = asMap(snapshot);
        BookingRequest ignoringPhone = expected.withPhone((String) booking.get("phone"));
        assertBooking(booking, id, ignoringPhone, NIGHTS, cabin.nightlyRate());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ?> asMap(Object snapshot) {
        return (Map<String, ?>) snapshot;
    }
}
