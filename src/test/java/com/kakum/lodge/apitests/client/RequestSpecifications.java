package com.kakum.lodge.apitests.client;

import com.kakum.lodge.apitests.config.ApiTestConfig;
import com.kakum.lodge.apitests.report.HttpReport;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.JsonConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig.NumberReturnType;
import io.restassured.specification.RequestSpecification;

/** The one place where REST Assured is set up for the API under test. */
public final class RequestSpecifications {

    private RequestSpecifications() {
    }

    /** A JSON request to the configured address, with the configured timeouts. It appears in the test report. */
    public static RequestSpecification json(ApiTestConfig config) {
        HttpClientConfig timeouts = HttpClientConfig.httpClientConfig()
                .setParam("http.connection.timeout", Math.toIntExact(config.connectTimeout().toMillis()))
                .setParam("http.socket.timeout", Math.toIntExact(config.responseTimeout().toMillis()));
        // Prices must never be read as floating-point values.
        JsonConfig exactDecimals = JsonConfig.jsonConfig().numberReturnType(NumberReturnType.BIG_DECIMAL);
        LogConfig maskedHeaders = LogConfig.logConfig().blacklistHeaders(HttpReport.SECRET_HEADERS);
        return new RequestSpecBuilder()
                .setBaseUri(config.baseUrl())
                .setConfig(RestAssuredConfig.config().httpClient(timeouts).jsonConfig(exactDecimals)
                        .logConfig(maskedHeaders))
                .addFilters(HttpReport.filters())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }
}
