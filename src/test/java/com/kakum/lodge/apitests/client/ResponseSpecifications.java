package com.kakum.lodge.apitests.client;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.matchesPattern;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;
import java.util.Map;

/** Checks that many responses share. */
public final class ResponseSpecifications {

    private static final String NOT_BLANK = "(?s).*\\S.*";
    private static final String UTC_TIMESTAMP = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z";

    private ResponseSpecifications() {
    }

    public static ResponseSpecification json(int status) {
        return new ResponseSpecBuilder().expectStatusCode(status).expectContentType(ContentType.JSON).build();
    }

    public static ResponseSpecification noContent() {
        return new ResponseSpecBuilder().expectStatusCode(204).expectBody(emptyString()).build();
    }

    /** The API's error structure. Its wording is not a documented guarantee, so only its presence is checked. */
    public static ResponseSpecification error(int status) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(json(status))
                .expectBody("status", equalTo(status))
                .expectBody("timestamp", matchesPattern(UTC_TIMESTAMP))
                .expectBody("error", matchesPattern(NOT_BLANK))
                .expectBody("message", matchesPattern(NOT_BLANK))
                .expectBody("fields", instanceOf(Map.class))
                .build();
    }

    /** A 400 that names the invalid field. */
    public static ResponseSpecification invalidField(String field) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(error(400))
                .expectBody("fields", hasKey(field))
                .build();
    }
}
