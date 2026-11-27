package org.openmrs.testing.api.constants;

import org.openmrs.testing.config.Config;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Authorization {
    private Authorization() {
    }

    public static final String SESSION_COOKIE = Objects.requireNonNullElse(
            Config.getProperty("cookie.session.name"), "JSESSIONID");

    public static final String LOCKOUT_SETTING = "security.allowedFailedLoginsBeforeLockout";
    public static final int DEFAULT_LOCKOUT_ATTEMPTS = 7;
    public static final int MAX_LOCKOUT_ATTEMPTS_TO_TEST = 20;
    public static final String WRONG_PASSWORD = "WrongPass123";

    public static final long EXPIRY_MARGIN_SECONDS = 5;
    public static final Duration CLOCK_SKEW = Duration.ofMinutes(2);
    public static final DateTimeFormatter OPENMRS_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
}
