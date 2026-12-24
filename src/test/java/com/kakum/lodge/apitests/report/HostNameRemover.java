package com.kakum.lodge.apitests.report;

import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.Label;
import io.qameta.allure.model.TestResult;

/**
 * Keeps the computer's name out of the report, which may be published. Allure adds it to every test. Registered in
 * {@code META-INF/services}.
 */
public final class HostNameRemover implements TestLifecycleListener {

    @Override
    public void beforeTestWrite(TestResult result) {
        for (Label label : result.getLabels()) {
            if ("host".equals(label.getName())) {
                label.setValue("test-runner");
            } else if ("thread".equals(label.getName())) {
                // Allure writes "<process>@<host>.<thread>". The thread shows what ran at the same time.
                label.setValue(label.getValue().replaceFirst("^.*@.*\\.", ""));
            }
        }
    }
}
