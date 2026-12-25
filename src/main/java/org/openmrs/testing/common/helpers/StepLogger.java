package org.openmrs.testing.common.helpers;

import io.qameta.allure.Allure;

public final class StepLogger {

    private StepLogger() {
    }

    @FunctionalInterface
    public interface ThrowableRunnable<T> {
        T run() throws Throwable;
    }

    @FunctionalInterface
    public interface ThrowableVoidRunnable {
        void run() throws Throwable;
    }

    public static <T> T log(String title, ThrowableRunnable<T> action) {
        return Allure.step(title, () -> action.run());
    }

    public static void log(String title, ThrowableVoidRunnable action) {
        Allure.step(title, () -> {
            action.run();
            return null;
        });
    }
}
