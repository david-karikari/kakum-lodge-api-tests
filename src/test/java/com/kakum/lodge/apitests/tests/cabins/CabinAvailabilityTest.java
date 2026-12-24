package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.invalidField;
import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_IN;
import static com.kakum.lodge.apitests.data.TestRequests.CHECK_OUT;
import static com.kakum.lodge.apitests.data.TestRequests.NIGHTS;
import static com.kakum.lodge.apitests.tests.JsonValueChecks.assertMoney;
import static com.kakum.lodge.apitests.tests.JsonValueChecks.assertWholeNumber;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("cabins")
@Tag("availability")
@Epic("Cabins")
@Feature("Availability")
@DisplayName("GET /cabins/available")
class CabinAvailabilityTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @DisplayName("AVL-01: offers a free cabin with the price of the whole stay")
    void offersFreeCabin() {
        // Given
        CabinRequest request = TestRequests.cabin();
        long id = lodge.existingCabin(request);

        // When
        List<Map<String, ?>> offers = search(request.sleeps());

        // Then
        assertThat(offers).filteredOn(offer -> isFor(offer, id)).singleElement().satisfies(offer -> {
            assertThat(offer).containsKeys("cabinId", "name", "sleeps", "nights", "totalPrice");
            assertThat(offer.get("name")).isEqualTo(request.name());
            assertWholeNumber(offer.get("sleeps"), request.sleeps());
            assertWholeNumber(offer.get("nights"), NIGHTS);
            assertMoney(offer.get("totalPrice"), request.nightlyRate().multiply(BigDecimal.valueOf(NIGHTS)));
        });
    }

    @ParameterizedTest
    @CsvSource({"2030-06-14, 2030-06-16, false", "2030-06-15, 2030-06-16, true"})
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("AVL-02: offers a booked cabin again from the check-out day")
    void offersBookedCabinFromCheckOutDay(String checkIn, String checkOut, boolean offered) {
        // Given
        long id = lodge.existingCabin(TestRequests.cabin());
        lodge.existingBooking(TestRequests.booking(id));

        // When
        List<Map<String, ?>> offers = search(checkIn, checkOut, 2);

        // Then
        assertThat(offers.stream().anyMatch(offer -> isFor(offer, id))).as("cabin offered").isEqualTo(offered);
    }

    @Test
    @DisplayName("AVL-03: does not offer a cabin that is one place too small")
    void omitsCabinThatIsTooSmall() {
        // Given
        CabinRequest request = TestRequests.cabin();
        long id = lodge.existingCabin(request);

        // When
        List<Map<String, ?>> offers = search(request.sleeps() + 1);

        // Then
        assertThat(offers).noneMatch(offer -> isFor(offer, id));
    }

    @Test
    @DisplayName("AVL-03: returns an empty list when no cabin is large enough")
    void returnsEmptyList() {
        // Given: no test creates a cabin for a million guests
        int guests = 1_000_000;

        // When
        List<Map<String, ?>> offers = search(guests);

        // Then
        assertThat(offers).isEmpty();
    }

    static Stream<Arguments> invalidSearches() {
        return Stream.of(
                argumentSet("AVL-04: no check-in", Map.of("checkOut", "2030-01-02"), "checkIn"),
                argumentSet("AVL-04: no check-out", Map.of("checkIn", "2030-01-02"), "checkOut"),
                argumentSet("AVL-05: reversed dates", Map.of("checkIn", CHECK_OUT, "checkOut", CHECK_IN), "checkOut"),
                argumentSet("AVL-05: no guests", Map.of("checkIn", CHECK_IN, "checkOut", CHECK_OUT, "guests", 0),
                        "guests"),
                argumentSet("not a date", Map.of("checkIn", "soon", "checkOut", CHECK_OUT), "checkIn"));
    }

    @ParameterizedTest
    @MethodSource("invalidSearches")
    @DisplayName("Names the missing or invalid parameter")
    void rejectsInvalidSearch(Map<String, ?> query, String parameter) {
        // When
        Response response = lodge.cabins().available(query);

        // Then
        response.then().spec(invalidField(parameter));
    }

    /** Searches the standard dates. */
    private List<Map<String, ?>> search(int guests) {
        return search(CHECK_IN, CHECK_OUT, guests);
    }

    private List<Map<String, ?>> search(String checkIn, String checkOut, int guests) {
        return lodge.cabins().available(Map.of("checkIn", checkIn, "checkOut", checkOut, "guests", guests))
                .then().spec(json(200)).extract().path("$");
    }

    private static boolean isFor(Map<String, ?> offer, long cabinId) {
        return ((Number) offer.get("cabinId")).longValue() == cabinId;
    }
}
