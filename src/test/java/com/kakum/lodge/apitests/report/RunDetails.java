package com.kakum.lodge.apitests.report;

import io.qameta.allure.util.PropertiesUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** The "Environment" part of the Allure report. Holds only what is passed to it, never the whole environment. */
public final class RunDetails {

    private RunDetails() {
    }

    public static void write(Map<String, String> details) {
        Path results = Path.of(
                PropertiesUtils.loadAllureProperties().getProperty("allure.results.directory", "allure-results"));
        String lines = new TreeMap<>(details).entrySet().stream()
                .map(detail -> detail.getKey().replace(" ", "\\ ") + "=" + detail.getValue())
                .collect(Collectors.joining("\n", "", "\n"));
        try {
            Files.createDirectories(results);
            Files.writeString(results.resolve("environment.properties"), lines);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write the report's run details", e);
        }
    }
}
