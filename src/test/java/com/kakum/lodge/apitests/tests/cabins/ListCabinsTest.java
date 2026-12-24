package com.kakum.lodge.apitests.tests.cabins;

import static com.kakum.lodge.apitests.client.ResponseSpecifications.json;
import static com.kakum.lodge.apitests.tests.cabins.CabinChecks.assertCabin;
import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.data.TestLodge;
import com.kakum.lodge.apitests.data.TestRequests;
import com.kakum.lodge.apitests.model.CabinRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("cabins")
@Epic("Cabins")
@Feature("Cabin management")
@Story("List cabins")
@DisplayName("GET /cabins")
class ListCabinsTest {

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CAB-01: lists every cabin in ascending ID order")
    void listsCabinsInIdOrder() {
        // Given
        CabinRequest first = TestRequests.cabin();
        CabinRequest second = TestRequests.cabin();
        long firstId = lodge.existingCabin(first);
        long secondId = lodge.existingCabin(second);

        // When
        List<Map<String, ?>> cabins = lodge.cabins().list().then().spec(json(200)).extract().path("$");

        // Then
        assertCabin(withId(cabins, firstId), firstId, first);
        assertCabin(withId(cabins, secondId), secondId, second);
        assertThat(cabins).extracting(cabin -> ((Number) cabin.get("id")).longValue()).isSorted();
    }

    private static Map<String, ?> withId(List<Map<String, ?>> cabins, long id) {
        List<Map<String, ?>> matches = cabins.stream()
                .filter(cabin -> ((Number) cabin.get("id")).longValue() == id)
                .toList();
        assertThat(matches).as("cabins with ID " + id).hasSize(1);
        return matches.get(0);
    }
}
