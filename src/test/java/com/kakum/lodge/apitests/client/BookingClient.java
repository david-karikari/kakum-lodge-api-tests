package com.kakum.lodge.apitests.client;

import static io.restassured.RestAssured.given;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/** The booking operations. Returns raw responses; the tests decide what is correct. */
public final class BookingClient {

    private static final String BOOKINGS = "/api/v1/bookings";
    private static final String BOOKING = BOOKINGS + "/{id}";

    private final RequestSpecification specification;

    public BookingClient(RequestSpecification specification) {
        this.specification = specification;
    }

    public Response list() {
        return request().get(BOOKINGS);
    }

    public Response listForCabin(Object cabinId) {
        return request().queryParam("cabinId", cabinId).get(BOOKINGS);
    }

    public Response get(Object id) {
        return request().get(BOOKING, id);
    }

    /** Follows a {@code Location} header. */
    public Response getByLocation(String location) {
        return request().get(location);
    }

    public Response history(Object id) {
        return request().get(BOOKING + "/history", id);
    }

    public Response create(Object body) {
        return request().body(body).post(BOOKINGS);
    }

    /** Sends the request with an {@code Idempotency-Key}, which makes it safe to repeat. */
    public Response create(Object body, String idempotencyKey) {
        return request().header("Idempotency-Key", idempotencyKey).body(body).post(BOOKINGS);
    }

    public Response update(Object id, Object body) {
        return request().body(body).put(BOOKING, id);
    }

    public Response cancel(Object id) {
        return request().delete(BOOKING, id);
    }

    private RequestSpecification request() {
        return given().spec(specification);
    }
}
