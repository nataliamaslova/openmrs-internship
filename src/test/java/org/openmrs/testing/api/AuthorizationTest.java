package org.openmrs.testing.api;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.models.auth_response.UserProperties;
import org.openmrs.testing.api.requests.steps.AuthSteps;
import org.openmrs.testing.api.requests.steps.AuthSteps.AuthSession;
import org.openmrs.testing.api.requests.steps.SystemSettingsSteps;
import org.openmrs.testing.api.requests.steps.UserSteps;
import org.openmrs.testing.api.requests.steps.UserSteps.TestUser;
import org.openmrs.testing.api.requests.verify.AuthAssertions;
import org.openmrs.testing.common.annotations.UserSession;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.storage.SessionStorage;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.constants.AuthorizationConstants.EXPIRY_MARGIN_SECONDS;
import static org.openmrs.testing.api.constants.AuthorizationConstants.LOCKOUT_SETTING;
import static org.openmrs.testing.api.constants.AuthorizationConstants.MAX_LOCKOUT_ATTEMPTS_TO_TEST;
import static org.openmrs.testing.api.constants.AuthorizationConstants.WRONG_PASSWORD;

@Epic("Authentication")
@Tag("api")
@Tag("auth")
public class AuthorizationTest extends BaseApiTest {

    private final Deque<Runnable> cleanup = new ArrayDeque<>();

    private AuthSteps auth;
    private UserSteps users;
    private SystemSettingsSteps settings;
    private AuthAssertions authCheck;

    @BeforeEach
    void initSteps() {
        auth = new AuthSteps();
        users = new UserSteps(requestSpecification);
        settings = new SystemSettingsSteps(requestSpecification);
        authCheck = new AuthAssertions(softly, auth);
    }

    @AfterEach
    void cleanUp() {
        while (!cleanup.isEmpty()) {
            try {
                cleanup.pop().run();
            } catch (RuntimeException | AssertionError ignored) {
                    // Cleanup is best effort; preserve the test result.
            }
        }
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Login")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("A-01 API | Logging in as a valid user")
    void validUserCanLogin() {
        AuthSession session = loginAsAdmin();

        SessionResponse body = session.body();

        assertThat(body.getUser()).as("user in the session response").isNotNull();

        softly.assertThat(body.isAuthenticated()).as("authenticated").isTrue();

        softly.assertThat(body.getUser().getDisplay())
                .as("user.display").isEqualTo(Config.getProperty("admin.username"));

        authCheck.sessionAlive(session.sessionId());

        softly.assertThat(auth.sessionInfo(session.sessionId()).isAuthenticated())
                .as("the session can be reused without credentials").isTrue();
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Logout")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("A-01.1 API | Logging out as a valid user")
    void validUserCanLogout() {
        AuthSession session = loginAsAdmin();

        authCheck.requireSessionAlive(session.sessionId());

        auth.logout(session.sessionId());

        authCheck.sessionRejected(session.sessionId());
    }

    @ParameterizedTest(name = "Incorrect password: {0}")
    @MethodSource("wrongPasswords")
    @Tag("P1")
    @Tag("negative")
    @Feature("Login")
    @Severity(SeverityLevel.CRITICAL)
    @UserSession
    @DisplayName("A-02 API | Logging in with an incorrect password")
    void wrongPasswordIsRejectedAndValidLoginStillWorks(UnaryOperator<String> toWrongPassword) {
        TestUser user = SessionStorage.getUser();

        Response attempt = auth.attemptLogin(user.username(), toWrongPassword.apply(user.password()));
        authCheck.notAuthenticated(attempt, "wrong password");

        String issuedSession = AuthSteps.sessionId(attempt);
        authCheck.sessionRejected(issuedSession);

        AuthSession valid = loginAs(user.username(), user.password());
        softly.assertThat(valid.body().isAuthenticated())
                .as("correct password after a single failed attempt").isTrue();
    }

    static Stream<Named<UnaryOperator<String>>> wrongPasswords() {
        return Stream.of(
                wrong("чужой пароль", password -> WRONG_PASSWORD),
                wrong("пустой пароль", password -> ""),
                wrong("пароль из пробела", password -> " "),
                wrong("верный пароль в другом регистре", String::toUpperCase),
                wrong("верный пароль с пробелом в конце", password -> password + " "),
                wrong("верный пароль без последнего символа",
                        password -> password.substring(0, password.length() - 1))
        );
    }

    private static Named<UnaryOperator<String>> wrong(String name, UnaryOperator<String> toWrongPassword) {
        return Named.of(name, toWrongPassword);
    }

    @Test
    @Tag("P1")
    @Tag("negative")
    @Feature("Account lockout")
    @Severity(SeverityLevel.CRITICAL)
    @UserSession
    @DisplayName("A-02.1 API | Locking the account after exceeding the allowed number of failed login attempts")
    void userIsLockedAfterTooManyFailedAttempts() {
        int allowed = settings.failedLoginsBeforeLockout();
        Assumptions.assumeTrue(allowed < MAX_LOCKOUT_ATTEMPTS_TO_TEST,
                LOCKOUT_SETTING + " = " + allowed + " is too large for an automated check");
        TestUser user = SessionStorage.getUser();

        auth.failLogin(user.username(), WRONG_PASSWORD, allowed)
                .forEach(failed -> authCheck.notAuthenticated(failed, "failed attempt"));
        UserProperties atLimit = users.getUser(user.uuid()).getUserProperties();
        assertThat(atLimit).as("userProperties at the limit").isNotNull();
        softly.assertThat(atLimit.getLoginAttempts())
                .as("loginAttempts at the limit").isEqualTo(String.valueOf(allowed));
        softly.assertThat(atLimit.getLockoutTimestamp())
                .as("no lockout at exactly " + allowed + " failed attempts").isNullOrEmpty();

        authCheck.notAuthenticated(auth.attemptLogin(user.username(), WRONG_PASSWORD),
                "failed attempt " + (allowed + 1));
        softly.assertThat(users.getUser(user.uuid()).getUserProperties().getLockoutTimestamp())
                .as("lockoutTimestamp is set after " + (allowed + 1) + " failed attempts").isNotBlank();

        authCheck.notAuthenticated(auth.attemptLogin(user.username(), user.password()),
                "correct password while locked");

        softly.assertThat(loginAsAdmin().body().isAuthenticated())
                .as("admin is not affected by the lockout of another user").isTrue();
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Session management")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("A-04 API | Reauthenticating after session termination")
    void reauthenticationAfterSessionEndGivesNewWorkingSession() {
        AuthSession oldSession = loginAsAdmin();
        auth.logout(oldSession.sessionId());

        authCheck.reauthenticated(oldSession.sessionId(), loginAsAdmin().sessionId());
    }

    @Test
    @Tag("P0")
    @Tag("negative")
    @Feature("Session management")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("A-04.1 API | Rejecting an unknown session ID")
    void unknownSessionIdIsRejected() {
        authCheck.sessionRejected(UUID.randomUUID()
                .toString().replace("-", "").toUpperCase());
    }

    @Test
    @Tag("P0")
    @Tag("negative")
    @Tag("slow")
    @DisplayName("A-04.2 API | Expiring the session after a timeout")
    void sessionExpiresAfterTimeout() throws InterruptedException {
        String configured = System.getProperty("session.timeoutSeconds");
        Assumptions.assumeTrue(configured != null,
                "Run the stand with a short session timeout and pass -Dsession.timeoutSeconds=<seconds>");
        long timeoutSeconds = Long.parseLong(configured.trim());

        AuthSession session = loginAsAdmin();
        authCheck.requireSessionAlive(session.sessionId());

        Thread.sleep(Duration.ofSeconds(timeoutSeconds + EXPIRY_MARGIN_SECONDS));

        authCheck.sessionRejected(session.sessionId());
        authCheck.reauthenticated(session.sessionId(), loginAsAdmin().sessionId());
    }


    private AuthSession loginAsAdmin() {
        return loginAs(Config.getProperty("admin.username"), Config.getProperty("admin.password"));
    }

    private AuthSession loginAs(String username, String password) {

        AuthSession session = auth.login(username, password);

        cleanup.push(() -> auth.logoutQuietly(session.sessionId()));
        return session;
    }
}
