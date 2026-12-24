package com.kakum.lodge.apitests.tests.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.contract.ApiContract;
import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.node.ObjectNode;

/**
 * Tests the contract check itself, with a real response that is changed before it is checked. Without this, a check
 * that silently stopped working would look like a perfect API.
 */
@Tag("contract")
@Epic("API contract")
@Feature("Contract validation")
@Story("The check itself")
@DisplayName("The contract check")
class ContractCheckTest {

    private static final String OPERATION = "GET /bookings/{id}";

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    private ApiContract contract;
    private ObjectNode booking;

    @BeforeEach
    void fetchBooking() {
        contract = lodge.contract();
        long id = lodge.existingBooking(TestRequests.booking(lodge.existingCabin(TestRequests.cabin())));
        booking = (ObjectNode) ApiContract.json(lodge.bookings().get(id).asString());
    }

    @Test
    @DisplayName("Accepts additional fields")
    void acceptsAdditionalFields() {
        // Given
        booking.put("addedLater", "new").putObject("addedObject").put("value", 1);

        // When / Then
        assertThat(contract.violations(OPERATION, 200, booking)).isEmpty();
    }

    static Stream<Arguments> violations() {
        return Stream.of(
                breaking("missing field", "phone", booking -> booking.remove("phone")),
                breaking("null", "guestName", booking -> booking.putNull("guestName")),
                breaking("text instead of a number", "guests", booking -> booking.put("guests", "2")),
                breaking("decimal instead of an integer", "nights", booking -> booking.put("nights", 5.5)),
                breaking("too large for int32", "guests", booking -> booking.put("guests", 3_000_000_000L)),
                breaking("number instead of text", "phone", booking -> booking.put("phone", 200)),
                breaking("date in another format", "checkIn", booking -> booking.put("checkIn", "10/06/2030")),
                breaking("impossible date", "checkOut", booking -> booking.put("checkOut", "2030-02-30")));
    }

    private static Arguments breaking(String name, String field, Consumer<ObjectNode> change) {
        return argumentSet(name, field, change);
    }

    @ParameterizedTest
    @MethodSource("violations")
    @DisplayName("Reports a violation and names the field")
    void reportsViolation(String field, Consumer<ObjectNode> change) {
        // Given
        change.accept(booking);

        // When / Then
        assertThat(contract.violations(OPERATION, 200, booking)).singleElement().asString().contains(field);
    }
}
