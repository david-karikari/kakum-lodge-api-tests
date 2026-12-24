package com.kakum.lodge.apitests.tests.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.apitests.contract.ApiContract;
import com.kakum.lodge.apitests.data.TestLodge;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("contract")
@Epic("API contract")
@Feature("Contract validation")
@Story("Published contract")
@DisplayName("GET /v3/api-docs")
class OpenApiDocumentTest {

    /** TESTPLAN.md section 5. */
    private static final Map<String, Set<Integer>> OPERATIONS = Map.ofEntries(
            Map.entry("GET /cabins", Set.of(200)),
            Map.entry("GET /cabins/{id}", Set.of(200, 400, 404)),
            Map.entry("GET /cabins/available", Set.of(200, 400)),
            Map.entry("POST /cabins", Set.of(201, 400)),
            Map.entry("PUT /cabins/{id}", Set.of(200, 400, 404, 409)),
            Map.entry("DELETE /cabins/{id}", Set.of(204, 400, 404, 409)),
            Map.entry("GET /bookings", Set.of(200, 400)),
            Map.entry("GET /bookings/{id}", Set.of(200, 400, 404)),
            Map.entry("POST /bookings", Set.of(201, 400, 404, 409)),
            Map.entry("PUT /bookings/{id}", Set.of(200, 400, 404, 409)),
            Map.entry("DELETE /bookings/{id}", Set.of(204, 400, 404, 409)),
            Map.entry("GET /bookings/{id}/history", Set.of(200, 400, 404)));

    @RegisterExtension
    final TestLodge lodge = new TestLodge();

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("CTR-01: documents all 12 operations and their statuses")
    void documentsEveryOperation() {
        // When
        Map<String, Set<Integer>> documented = lodge.contract().operations();

        // Then: later additions are compatible, removals are not
        assertThat(OPERATIONS).allSatisfy((operation, statuses) ->
                assertThat(documented.get(operation)).as(operation).isNotNull().containsAll(statuses));
    }

    @Test
    @DisplayName("Contains only schema references that exist")
    void resolvesEveryReference() {
        // When
        ApiContract contract = lodge.contract();

        // Then
        assertThat(contract.unresolvedReferences()).isEmpty();
    }
}
