package com.kakum.lodge.apitests.client;

import static io.restassured.RestAssured.given;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/** The booking operations that cabin tests need to set up and check a booked cabin. */
public final class BookingClient {

    private static final String BOOKINGS = "/api/v1/bookings";

    private final RequestSpecification specification;

    public BookingClient(RequestSpecification specification) {
        this.specification = specification;
    }

    public Response get(long id) {
        return given().spec(specification).get(BOOKINGS + "/{id}", id);
    }

    public Response create(Object body) {
        return given().spec(specification).body(body).post(BOOKINGS);
    }
}
