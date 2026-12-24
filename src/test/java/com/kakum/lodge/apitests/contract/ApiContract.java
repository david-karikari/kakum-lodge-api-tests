package com.kakum.lodge.apitests.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.networknt.schema.Error;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.dialect.Dialect;
import com.networknt.schema.dialect.Dialects;
import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The OpenAPI 3.1 description that the API publishes about itself. Checks responses against its schemas, exactly as
 * published, and then for the fields in {@link RequiredFields}, because the schemas declare none as required.
 *
 * <p>Operations are written as {@code GET /bookings/{id}}, without the {@code /api/v1} prefix.
 */
public final class ApiContract {

    private static final String PREFIX = "/api/v1";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final SchemaRegistry SCHEMAS = schemaRegistry();

    private final JsonNode document;

    private ApiContract(JsonNode document) {
        this.document = document;
    }

    public static ApiContract parse(String openApi) {
        return new ApiContract(json(openApi));
    }

    public static JsonNode json(String text) {
        return JSON.readTree(text);
    }

    /** Every documented operation with its documented statuses. */
    public Map<String, Set<Integer>> operations() {
        Map<String, Set<Integer>> operations = new TreeMap<>();
        document.path("paths").properties().forEach(path -> path.getValue().properties().forEach(method -> {
            Set<Integer> statuses = new TreeSet<>();
            method.getValue().path("responses").propertyNames()
                    .forEach(status -> statuses.add(Integer.valueOf(status)));
            operations.put(method.getKey().toUpperCase(Locale.ROOT) + " " + path.getKey().replaceFirst(PREFIX, ""),
                    statuses);
        }));
        return operations;
    }

    /** References in the document that point to nothing. */
    public List<String> unresolvedReferences() {
        return document.findValuesAsString("$ref").stream()
                .filter(reference -> !reference.startsWith("#") || document.at(reference.substring(1)).isMissingNode())
                .toList();
    }

    /** Checks the status, content type, headers and body of a response against its documented operation. */
    public void assertMatches(Response response, String operation, int status) {
        assertThat(response.statusCode()).as("status of %s", operation).isEqualTo(status);
        JsonNode documented = documentedResponse(operation, status);

        documented.path("headers").properties().forEach(header -> {
            String value = response.header(header.getKey());
            // OpenAPI headers are optional unless marked as required.
            if (value != null) {
                JsonNode schema = header.getValue().path("schema");
                assertThat(schemaViolations(schema, JSON.getNodeFactory().stringNode(value)))
                        .as("%s header of %s", header.getKey(), operation).isEmpty();
            }
        });

        if (documented.path("content").isMissingNode()) {
            assertThat(response.asString()).as("body of %s %d", operation, status).isEmpty();
            return;
        }
        String contentType = String.valueOf(response.contentType()).split(";")[0].strip();
        assertThat(documented.path("content").propertyNames()).as("documented content types").contains(contentType);
        assertThat(violations(operation, status, json(response.asString())))
                .as("contract violations in %s %d: %s", operation, status, response.asString()).isEmpty();
    }

    /** Everything that is wrong with a body, or nothing when it follows the contract. */
    public List<String> violations(String operation, int status, JsonNode body) {
        JsonNode schema = documentedResponse(operation, status).path("content").path("application/json").path("schema");
        return violations(schema, body);
    }

    /** As above, for a value that should follow one of the schemas under {@code components}. */
    public List<String> violations(String schemaName, JsonNode body) {
        return violations(JSON.createObjectNode().put("$ref", RequiredFields.SCHEMAS + schemaName), body);
    }

    private List<String> violations(JsonNode schema, JsonNode body) {
        List<String> violations = new ArrayList<>(schemaViolations(schema, body));
        if (body.isArray()) {
            assertThat(body).as("an empty list would prove nothing").isNotEmpty();
            body.forEach(item -> violations.addAll(RequiredFields.missing(schema.path("items"), item)));
        } else {
            violations.addAll(RequiredFields.missing(schema, body));
        }
        return violations;
    }

    private List<String> schemaViolations(JsonNode schema, JsonNode value) {
        assertThat(schema.isObject()).as("a schema is documented").isTrue();
        // References such as #/components/schemas/ApiError start at the root, so the root needs the components.
        ObjectNode root = ((ObjectNode) schema).deepCopy();
        root.set("components", document.path("components"));
        return SCHEMAS.getSchema(root).validate(value).stream().map(Error::toString).toList();
    }

    private JsonNode documentedResponse(String operation, int status) {
        String[] methodAndPath = operation.split(" ");
        JsonNode response = document.path("paths").path(PREFIX + methodAndPath[1])
                .path(methodAndPath[0].toLowerCase(Locale.ROOT)).path("responses").path(String.valueOf(status));
        assertThat(response.isMissingNode()).as("%s %d is missing from the contract", operation, status).isFalse();
        return response;
    }

    private static SchemaRegistry schemaRegistry() {
        // The validator knows the string formats, but not the number formats that OpenAPI adds.
        Dialect dialect = Dialect.builder(Dialects.getOpenApi31())
                .format(new IntegerFormat("int32", JsonNode::canConvertToInt))
                .format(new IntegerFormat("int64", JsonNode::canConvertToLong))
                .build();
        // Without this, "format" is only a comment and any text passes as a date.
        SchemaRegistryConfig config = SchemaRegistryConfig.builder().formatAssertionsEnabled(true).build();
        return SchemaRegistry.withDefaultDialect(dialect, builder -> builder.schemaRegistryConfig(config));
    }
}
