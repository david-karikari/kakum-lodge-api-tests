package com.kakum.lodge.apitests.client;

import static io.restassured.RestAssured.given;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;

/** The cabin operations. Returns raw responses; the tests decide what is correct. */
public final class CabinClient {

    private static final String CABINS = "/api/v1/cabins";
    private static final String CABIN = CABINS + "/{id}";

    private final RequestSpecification specification;

    public CabinClient(RequestSpecification specification) {
        this.specification = specification;
    }

    public Response list() {
        return request().get(CABINS);
    }

    public Response get(Object id) {
        return request().get(CABIN, id);
    }

    /** Follows a {@code Location} header. */
    public Response getByLocation(String location) {
        return request().get(location);
    }

    public Response available(Map<String, ?> query) {
        return request().queryParams(query).get(CABINS + "/available");
    }

    public Response create(Object body) {
        return request().body(body).post(CABINS);
    }

    public Response create(String body, ContentType contentType) {
        return request().contentType(contentType).body(body).post(CABINS);
    }

    public Response update(Object id, Object body) {
        return request().body(body).put(CABIN, id);
    }

    public Response delete(Object id) {
        return request().delete(CABIN, id);
    }

    private RequestSpecification request() {
        return given().spec(specification);
    }
}
