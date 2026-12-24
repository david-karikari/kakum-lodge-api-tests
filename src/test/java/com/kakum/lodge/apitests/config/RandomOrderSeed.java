package com.kakum.lodge.apitests.config;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Chooses and prints the seed for the random test order, so that the order of any run can be repeated. JUnit would
 * otherwise choose one without showing it. Registered in {@code META-INF/services}.
 */
public final class RandomOrderSeed implements LauncherSessionListener {

    private static final String PROPERTY = "junit.jupiter.execution.order.random.seed";

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        String seed = System.getProperty(PROPERTY, "").strip();
        if (seed.isEmpty()) {
            seed = String.valueOf(System.currentTimeMillis());
        } else if (!isWholeNumber(seed)) {
            // JUnit would only log a warning and use another seed.
            throw new IllegalArgumentException(PROPERTY + " must be a whole number, but was '" + seed + "'");
        }
        System.setProperty(PROPERTY, seed);
        System.out.println("Random test order. To repeat it: -D" + PROPERTY + "=" + seed);
    }

    private static boolean isWholeNumber(String text) {
        try {
            Long.parseLong(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
