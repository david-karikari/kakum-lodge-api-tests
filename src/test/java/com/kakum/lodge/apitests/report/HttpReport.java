package com.kakum.lodge.apitests.report;

import io.qameta.allure.Allure;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.filter.OrderedFilter;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import java.util.List;

/**
 * Adds every HTTP call to the Allure report, as a step with its status and response time. The request and the response
 * are attached to the step. Secrets and personal data are masked.
 */
public final class HttpReport implements OrderedFilter {

    /** The suite sends none of these. They are masked in case a gateway or a later API version needs them. */
    public static final List<String> SECRET_HEADERS = List.of(
            "Authorization", "Proxy-Authorization", "Cookie", "Set-Cookie", "X-API-Key", "X-Auth-Token");

    private HttpReport() {
    }

    public static List<Filter> filters() {
        AllureRestAssured attachments = new AllureRestAssured()
                .setRequestTemplate("api-request.ftl")
                .setResponseTemplate("api-response.ftl")
                .setResponseAttachmentName("Response");
        return List.of(new HttpReport(), attachments);
    }

    @Override
    public Response filter(FilterableRequestSpecification request, FilterableResponseSpecification expected,
                           FilterContext context) {
        String call = request.getMethod() + " " + request.getURI().replaceFirst("^https?://[^/]+", "");
        return Allure.step(call, step -> {
            Response response = context.next(request, expected);
            step.name(call + ": " + response.statusCode() + " in " + response.time() + " ms");
            return response;
        });
    }

    /** Before the attachments, which come last, so that they belong to the step. */
    @Override
    public int getOrder() {
        return LOWEST_PRECEDENCE - 1;
    }
}
