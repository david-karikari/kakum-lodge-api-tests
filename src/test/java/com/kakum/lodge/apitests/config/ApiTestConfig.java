package com.kakum.lodge.apitests.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Properties;

/**
 * Where the API under test is and how long to wait for it.
 *
 * <p>Each setting is read from a system property, then an environment variable, then
 * {@code api-test.properties}. The variable name is the property name in upper case with
 * underscores: {@code api.base-url} becomes {@code API_BASE_URL}.
 *
 * @param baseUrl         root address of the API, without {@code /api/v1}
 * @param connectTimeout  longest wait for a connection
 * @param responseTimeout longest wait for data once connected
 */
public record ApiTestConfig(URI baseUrl, Duration connectTimeout, Duration responseTimeout) {

    private static final String DEFAULTS_FILE = "/api-test.properties";
    private static final String BASE_URL = "api.base-url";
    private static final String CONNECT_TIMEOUT = "api.connect-timeout-ms";
    private static final String RESPONSE_TIMEOUT = "api.response-timeout-ms";

    public static ApiTestConfig load() {
        Properties defaults = readDefaults();
        return new ApiTestConfig(
                httpUrl(setting(BASE_URL, defaults)),
                positiveMillis(CONNECT_TIMEOUT, setting(CONNECT_TIMEOUT, defaults)),
                positiveMillis(RESPONSE_TIMEOUT, setting(RESPONSE_TIMEOUT, defaults)));
    }

    private static String setting(String name, Properties defaults) {
        String property = System.getProperty(name);
        if (hasText(property)) {
            return property.strip();
        }
        String variable = System.getenv(name.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_'));
        if (hasText(variable)) {
            return variable.strip();
        }
        return defaults.getProperty(name, "").strip();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static URI httpUrl(String value) {
        URI url;
        try {
            url = URI.create(value);
        } catch (IllegalArgumentException e) {
            throw invalid(ApiTestConfig.BASE_URL, value, "an http or https address", e);
        }
        boolean http = "http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme());
        if (!http || url.getHost() == null) {
            throw invalid(ApiTestConfig.BASE_URL, value, "an http or https address", null);
        }
        if (url.getRawUserInfo() != null) {
            // The address appears in messages and reports, so this message does not repeat it.
            throw new IllegalStateException(BASE_URL + " must not contain a user name or password");
        }
        return url;
    }

    private static Duration positiveMillis(String name, String value) {
        int millis;
        try {
            millis = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw invalid(name, value, "a whole number of milliseconds", e);
        }
        // Zero would mean "wait forever" to the HTTP client.
        if (millis <= 0) {
            throw invalid(name, value, "greater than 0", null);
        }
        return Duration.ofMillis(millis);
    }

    private static IllegalStateException invalid(String name, String value, String expected, Exception cause) {
        return new IllegalStateException(name + " must be " + expected + ", but was '" + value + "'", cause);
    }

    private static Properties readDefaults() {
        try (InputStream file = ApiTestConfig.class.getResourceAsStream(DEFAULTS_FILE)) {
            if (file == null) {
                throw new IllegalStateException("Missing " + DEFAULTS_FILE);
            }
            Properties defaults = new Properties();
            defaults.load(file);
            return defaults;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + DEFAULTS_FILE, e);
        }
    }
}
