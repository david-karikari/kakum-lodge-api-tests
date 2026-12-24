package com.kakum.lodge.apitests.tests.bookings;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.noContent;
import static com.kakum.lodge.apitests.tests.bookings.BookingChecks.bookingIds;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.createdId;
import static com.kakum.lodge.apitests.tests.bookings.ReplayChecks.isReplayed;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.BookingRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Needs an API started with {@code LODGE_IDEMPOTENCY_TTL=PT3S}. Run with {@code -Pshort-ttl}. */
@Tag("bookings")
@Tag("idempotency")
@Tag("short-ttl")
@Epic("Bookings")
@Feature("Idempotency")
@Story("Expired keys")
@DisplayName("Expiry of an Idempotency-Key")
class ExpiredKeyTest {

    private static final Duration LONGEST_WAIT = Duration.ofSeconds(15);
    private static final Duration BETWEEN_ATTEMPTS = Duration.ofMillis(250);

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.MINOR)
    @DisplayName("IDM-12: creates a new booking once the key has expired")
    void createsNewBookingAfterExpiry() throws InterruptedException {
        // Given
        BookingRequest request = TestRequests.booking(lodge.existingCabin(TestRequests.cabin()));
        String key = UUID.randomUUID().toString();
        long originalId = createdId(lodge.bookings().create(request, key));
        lodge.bookings().cancel(originalId).then().spec(noContent());
        Response response = lodge.bookings().create(request, key);
        assertThat(isReplayed(response)).as("replayed before the key expired").isTrue();

        // When: the request is repeated until the key has expired
        Instant deadline = Instant.now().plus(LONGEST_WAIT);
        while (isReplayed(response) && Instant.now().isBefore(deadline)) {
            Thread.sleep(BETWEEN_ATTEMPTS.toMillis());
            response = lodge.bookings().create(request, key);
        }

        // Then
        assertThat(isReplayed(response))
                .as("still replayed after %s; was the API started with LODGE_IDEMPOTENCY_TTL=PT3S?", LONGEST_WAIT)
                .isFalse();
        long newId = createdId(response);
        assertThat(newId).isNotEqualTo(originalId);
        assertThat(bookingIds(lodge, request.cabinId())).containsExactly(newId);
    }
}
