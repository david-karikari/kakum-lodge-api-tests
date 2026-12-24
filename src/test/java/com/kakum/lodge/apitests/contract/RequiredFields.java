package com.kakum.lodge.apitests.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/**
 * The fields that a client may rely on, from TESTPLAN.md section 13. The published response schemas declare no
 * required fields, so {@code {}} would pass them (GAP-01). Extra fields are always allowed.
 */
final class RequiredFields {

    static final String SCHEMAS = "#/components/schemas/";

    private static final Map<String, List<String>> BY_SCHEMA = Map.of(
            "CabinResponse", List.of("id", "name", "sleeps", "nightlyRate"),
            "BookingResponse", List.of("id", "cabinId", "checkIn", "checkOut", "guests", "guestName", "phone",
                    "nights", "totalPrice"),
            "CabinAvailabilityResponse", List.of("cabinId", "name", "sleeps", "nights", "totalPrice"),
            "BookingEventResponse", List.of("eventId", "bookingId", "type", "occurredAt", "before", "after"),
            "ApiError", List.of("timestamp", "status", "error", "message", "fields"));

    private RequiredFields() {
    }

    /** The required fields that a value lacks, given the schema that refers to its type. */
    static List<String> missing(JsonNode schema, JsonNode value) {
        String name = schema.path("$ref").asString("").replace(SCHEMAS, "");
        assertThat(BY_SCHEMA).as("schemas with known required fields").containsKey(name);
        return BY_SCHEMA.get(name).stream()
                .filter(field -> !value.has(field))
                .map(field -> name + " lacks the required field " + field)
                .toList();
    }
}
