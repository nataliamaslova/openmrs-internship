package org.openmrs.testing.api;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmrs.testing.api.constants.Authorization;
import org.openmrs.testing.api.models.auth_request.Credentials;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AuthEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.AuthRequester;
import org.openmrs.testing.api.specs.RequestsSpecs;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.config.Config;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Авторизация и сессии: A-01, A-011, A-02, A-04.
 *
 * Тесты не используют общие данные: данные удаляются в cleanup,
 * поэтому блокировка тестового пользователя не затрагивает admin.
 */
@Tag("api")
@Tag("auth")
public class AuthorizationTest extends BaseApiTest {

    private final Deque<Runnable> cleanup = new ArrayDeque<>();

    // JUnit запускает @AfterEach подкласса раньше, чем @AfterEach базового класса,
    // поэтому softly.assertAll() выполнится уже после очистки.
    @AfterEach
    void cleanUp() {
        while (!cleanup.isEmpty()) {
            try {
                cleanup.pop().run();
            } catch (RuntimeException ignored) {
                // очистка не должна маскировать результат теста
            }
        }
    }

    // ---------------------------------------------------------------- A-01

    @Test
    @Tag("P0")
    @DisplayName("A-01 Логин валидного пользователя")
    void validUserCanLogin() {
        Response login = anonymousRequester().getSession(adminCredentials());
        login.then().spec(ResponseSpecs.ok());
        String sessionId = extractSessionId(login);

        SessionResponse sessionResponse = login.then()
                .spec(ResponseSpecs.ok()).extract().body().as(SessionResponse.class);

        softly.assertThat(sessionResponse.isAuthenticated()).isTrue();
        softly.assertThat(sessionResponse.getUser().getSystemId()).isEqualTo(adminCredentials().getUsername());
        softly.assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(sessionId)).statusCode())
                .as("protected resource with the new session").isEqualTo(HttpStatus.SC_OK);

        cleanup.push(() -> logoutQuietly(sessionId));
    }

    // --------------------------------------------------------------- A-011

    @Test
    @Tag("P0")
    @DisplayName("A-011 Логаут валидного пользователя")
    void validUserCanLogout() {
        String sessionId = login(adminCredentials());

        Response logout = logoutRequester().logout(sessionId);
        logout.then().spec(ResponseSpecs.noContent());

        assertSessionRejected(sessionId);
    }

    // ---------------------------------------------------------------- A-02

    @ParameterizedTest(name = "A-02 Неверный пароль [{index}]: «{0}»")
    @ValueSource(strings = {Authorization.WRONG_PASSWORD, "", " "})
    @Tag("P0")
    void wrongPasswordIsRejected(String wrongPassword) {
        TestUser user = createUser();

        Response attempt = anonymousRequester()
                .getSession(credentials(user.username(), wrongPassword));
        assertNotAuthenticated(attempt, "wrong password");

        String issuedSession = attempt.getCookie(Authorization.SESSION_COOKIE);
        if (issuedSession != null) {
            softly.assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(issuedSession)).statusCode())
                    .as("a session issued after a failed login must not give access").isEqualTo(HttpStatus.SC_UNAUTHORIZED);
        }

        // одна ошибка не блокирует пользователя: верный пароль после неё работает
        Response valid = anonymousRequester().getSession(credentials(user.username(), user.password()));
        softly.assertThat(valid.jsonPath().getBoolean("authenticated"))
                .as("correct password after a single failed attempt").isTrue();
        cleanup.push(() -> logoutQuietly(extractSessionIdOrNull(valid)));
    }

    @Test
    @Tag("P1")
    @DisplayName("A-02 Блокировка после N неудачных попыток")
    void userIsLockedAfterTooManyFailedAttempts() {
        int attempts = failedLoginsBeforeLockout();
        Assumptions.assumeTrue(attempts <= Authorization.MAX_LOCKOUT_ATTEMPTS_TO_TEST,
                Authorization.LOCKOUT_SETTING + " = " + attempts + " is too large for an automated check");
        TestUser user = createUser();

        for (int i = 1; i <= attempts; i++) {
            Response failed = anonymousRequester().getSession(credentials(user.username(), Authorization.WRONG_PASSWORD));
            assertNotAuthenticated(failed, "failed attempt " + i);
        }

        Response afterLimit = anonymousRequester().getSession(credentials(user.username(), user.password()));
        assertNotAuthenticated(afterLimit,
                "correct password after " + attempts + " failed attempts: the account must be locked");

        // блокировка действует на одного пользователя, остальные работают
        Response admin = anonymousRequester().getSession(adminCredentials());
        softly.assertThat(admin.jsonPath().getBoolean("authenticated"))
                .as("admin is not affected by the lockout of another user").isTrue();
        cleanup.push(() -> logoutQuietly(extractSessionIdOrNull(admin)));
    }

    // ---------------------------------------------------------------- A-04

    @Test
    @Tag("P0")
    @DisplayName("A-04 Инвалидированная сессия: 401, затем повторная аутентификация")
    void invalidatedSessionReturns401AndReauthenticationWorks() {
        String oldSession = login(adminCredentials());
        logoutRequester().logout(oldSession).then().spec(ResponseSpecs.noContent());

        assertSessionRejected(oldSession);

        String newSession = login(adminCredentials());
        softly.assertThat(newSession).as("a new session id after re-authentication").isNotEqualTo(oldSession);
        softly.assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(newSession)).statusCode())
                .as("protected resource with the new session").isEqualTo(HttpStatus.SC_OK);
    }

    @Test
    @Tag("P1")
    @DisplayName("A-04 Неизвестный идентификатор сессии отклоняется")
    void unknownSessionIdIsRejected() {
        assertSessionRejected(UUID.randomUUID().toString().replace("-", "").toUpperCase());
    }

    /**
     * Настоящее истечение сессии по таймауту. Запускается, только если стенд поднят с коротким
     * таймаутом сессии (Tomcat задаёт его в минутах), а тест получил то же значение:
     * mvn test -Dsession.timeoutSeconds=60 -Dgroups=slow
     */
    @Test
    @Tag("P1")
    @Tag("slow")
    @DisplayName("A-04 Сессия истекает по таймауту")
    void sessionExpiresAfterTimeout() throws InterruptedException {
        String configured = System.getProperty("session.timeoutSeconds");
        Assumptions.assumeTrue(configured != null,
                "Run the stand with a short session timeout and pass -Dsession.timeoutSeconds=<seconds>");
        long timeoutSeconds = Long.parseLong(configured.trim());

        String sessionId = login(adminCredentials());
        assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(sessionId)).statusCode())
                .as("the session works before the timeout").isEqualTo(HttpStatus.SC_OK);

        Thread.sleep(Duration.ofSeconds(timeoutSeconds + Authorization.EXPIRY_MARGIN_SECONDS));

        assertSessionRejected(sessionId);
        String fresh = login(adminCredentials());
        assertThat(fresh).as("a new session after expiry").isNotEqualTo(sessionId);
        assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(fresh)).statusCode()).isEqualTo(HttpStatus.SC_OK);
    }

    // --- helpers

    private void assertNotAuthenticated(Response response, String what) {
        int status = response.statusCode();
        softly.assertThat(status).as(what + ": status").isIn(HttpStatus.SC_OK, HttpStatus.SC_UNAUTHORIZED, HttpStatus.SC_FORBIDDEN);
        if (status == HttpStatus.SC_OK) {
            softly.assertThat(response.jsonPath().getBoolean("authenticated"))
                    .as(what + ": authenticated flag").isFalse();
        }
    }

    private void assertSessionRejected(String sessionId) {
        softly.assertThat(probeProtectedResource(RequestsSpecs.sessionSpec(sessionId)).statusCode())
                .as("protected resource with a dead session").isEqualTo(HttpStatus.SC_UNAUTHORIZED);
        assertNotAuthenticated(sessionRequester(sessionId).getSession(), "session endpoint with a dead session");
    }

    private Response probeProtectedResource(RequestSpecification spec) {
        return given().spec(spec).queryParam("q", "a").queryParam("limit", 1).get("/patient");
    }

    private String login(Credentials credentials) {
        Response response = anonymousRequester().getSession(credentials);
        response.then().spec(ResponseSpecs.ok());
        String sessionId = extractSessionId(response);
        cleanup.push(() -> logoutQuietly(sessionId));
        return sessionId;
    }

    private String extractSessionId(Response response) {
        String sessionId = extractSessionIdOrNull(response);
        assertThat(sessionId).as("session id (cookie " + Authorization.SESSION_COOKIE + " or body.sessionId)").isNotBlank();
        return sessionId;
    }

    private String extractSessionIdOrNull(Response response) {
        String fromCookie = response.getCookie(Authorization.SESSION_COOKIE);
        return fromCookie != null ? fromCookie : response.jsonPath().getString("sessionId");
    }

    private void logoutQuietly(String sessionId) {
        if (sessionId != null) {
            logoutRequester().logout(sessionId);
        }
    }

    private AuthRequester anonymousRequester() {
        return new AuthRequester(RequestsSpecs.unauthSpec(), AuthEndpoint.GET_SESSION, ResponseSpecs.ok());
    }

    private AuthRequester sessionRequester(String sessionId) {
        return new AuthRequester(RequestsSpecs.sessionSpec(sessionId), AuthEndpoint.GET_SESSION, ResponseSpecs.ok());
    }

    private AuthRequester logoutRequester() {
        return new AuthRequester(RequestsSpecs.unauthSpec(), AuthEndpoint.DELETE_SESSION, ResponseSpecs.noContent());
    }

    private Credentials adminCredentials() {
        return credentials(Config.getProperty("admin.username"), Config.getProperty("admin.password"));
    }

    private Credentials credentials(String username, String password) {
        return Credentials.builder().username(username).password(password).build();
    }


    // --- test data

    private record TestUser(String uuid, String personUuid, String username, String password) {
    }

    /** Временный пользователь без ролей: для него можно безопасно ошибаться в пароле и блокировать его. */
    private TestUser createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "qa_auth_" + suffix;
        String password = "Qa" + suffix + "9x"; // верхний и нижний регистр, цифры, длина не меньше 8

        Map<String, Object> body = Map.of(
                "username", username,
                "password", password,
                "person", Map.of(
                        "gender", "M",
                        "names", List.of(Map.of("givenName", "Auth", "familyName", "Test" + suffix))));

        Response response = given().spec(requestSpecification).body(body).post("/user");
        assertThat(response.statusCode()).as("create user: " + response.asString()).isEqualTo(HttpStatus.SC_CREATED);

        String uuid = response.jsonPath().getString("uuid");
        String personUuid = response.jsonPath().getString("person.uuid");
        cleanup.push(() -> {
            given().spec(requestSpecification).queryParam("purge", true).delete("/user/{uuid}", uuid);
            if (personUuid != null) {
                given().spec(requestSpecification).queryParam("purge", true).delete("/person/{uuid}", personUuid);
            }
        });
        return new TestUser(uuid, personUuid, username, password);
    }

    /** Порог блокировки берётся из настройки стенда; если её не удалось прочитать, используем значение по умолчанию. */
    private int failedLoginsBeforeLockout() {
        try {
            Response response = given().spec(requestSpecification)
                    .queryParam("q", Authorization.LOCKOUT_SETTING).queryParam("v", "full").get("/systemsetting");
            if (response.statusCode() == HttpStatus.SC_OK) {
                List<Map<String, Object>> results = response.jsonPath().getList("results");
                for (Map<String, Object> setting : results) {
                    if (Authorization.LOCKOUT_SETTING.equals(setting.get("property")) && setting.get("value") != null) {
                        return Integer.parseInt(String.valueOf(setting.get("value")).trim());
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // используем значение по умолчанию
        }
        return Authorization.DEFAULT_LOCKOUT_ATTEMPTS;
    }
}

