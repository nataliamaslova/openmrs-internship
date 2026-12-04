package org.openmrs.testing.api;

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

/**
 * Авторизация и сессии:
 * A-01  (P0) Логин валидного пользователя
 * A-011 (P0) Логаут валидного пользователя
 * A-02  (P1) Неверный пароль: параметризация
 * A-021 (P1) Блокировка после превышения допустимого числа неудачных попыток
 * A-04  (P0) Повторная аутентификация после завершения сессии
 * A-041 (P0) Неизвестный идентификатор сессии отклоняется
 * A-042 (P0) Сессия истекает по таймауту
 *
 * Тест описывает сценарий, а технические детали (cookie, запросы, создание данных)
 * находятся в шагах и проверках. Пользователи создаются аннотацией @UserSession
 * и удаляются после теста общим механизмом (TestEntityManager), поэтому блокировка
 * тестового пользователя не затрагивает admin. Своя очередь cleanup — только для выхода из сессий
 */
@Tag("api")
@Tag("auth")
public class AuthorizationTest extends BaseApiTest {

    private final Deque<Runnable> cleanup = new ArrayDeque<>();

    private AuthSteps auth;
    private UserSteps users;
    private SystemSettingsSteps settings;
    private AuthAssertions authCheck;

    /** Выполняется после @BeforeEach базового класса,
     * поэтому softly и requestSpecification уже созданы */
    @BeforeEach
    void initSteps() {
        auth = new AuthSteps();
        users = new UserSteps(requestSpecification);
        settings = new SystemSettingsSteps(requestSpecification);
        authCheck = new AuthAssertions(softly, auth);
    }

    /** @AfterEach подкласса выполняется раньше базового,
     * поэтому softly.assertAll() вызывается после очистки */
    @AfterEach
    void cleanUp() {
        while (!cleanup.isEmpty()) {
            try {
                cleanup.pop().run();
            } catch (RuntimeException | AssertionError ignored) {
                // очистка не должна маскировать результат теста
            }
        }
    }

    /**
     * Тест проверяет, что реальный пользователь может войти,
     * а полученная сессия действительно работает
     */
    @Test
    @Tag("P0")
    @DisplayName("A-01 Логин валидного пользователя")
    void validUserCanLogin() {
        AuthSession session = loginAsAdmin();

        SessionResponse body = session.body();

        /** если пользователя в ответе нет, тест остановится с понятным сообщением */
        assertThat(body.getUser()).as("user in the session response").isNotNull();

        /** проверка тела ответа: флаг authenticated true */
        softly.assertThat(body.isAuthenticated()).as("authenticated").isTrue();

        /** проверка тела ответа: user.display совпадает с логином из конфига */
        softly.assertThat(body.getUser().getDisplay())
                .as("user.display").isEqualTo(Config.getProperty("admin.username"));

        /**
         * отправляет GET /patient?q=a&limit=1 через SearchRequester с sessionSpec,
         * то есть только с cookie, без логина и пароля. Спецификация anyStatus()
         * ничего не проверяет внутри, поэтому код сравнивается в тесте: ожидается HttpStatus.SC_OK.
         * Если сервер узнаёт нас по cookie, значит, сессия настоящая
         */
        authCheck.sessionAlive(session.sessionId());

        /**
         * Сессию можно переиспользовать:
         * GET /session снова только с cookie.
         * Флаг authenticated должен остаться true, то есть сервер помнит вход
         */
        softly.assertThat(auth.sessionInfo(session.sessionId()).isAuthenticated())
                .as("the session can be reused without credentials").isTrue();
    }

    @Test
    @Tag("P0")
    @DisplayName("A-011 Логаут валидного пользователя")
    void validUserCanLogout() {
        AuthSession session = loginAsAdmin();

        authCheck.requireSessionAlive(session.sessionId());

        auth.logout(session.sessionId());

        authCheck.sessionRejected(session.sessionId());
    }

    /**
     * Неверный пароль строится из верного:
     * (регистр, лишний пробел, недостающий символ), также совсем чужой пароль
     */
    @ParameterizedTest(name = "A-02 Неверный пароль: {0}")
    @UserSession
    @MethodSource("wrongPasswords")
    @Tag("P1")
    void wrongPasswordIsRejectedAndValidLoginStillWorks(UnaryOperator<String> toWrongPassword) {
        TestUser user = SessionStorage.getUser();

        Response attempt = auth.attemptLogin(user.username(), toWrongPassword.apply(user.password()));
        authCheck.notAuthenticated(attempt, "wrong password");

        String issuedSession = AuthSteps.sessionId(attempt);
        authCheck.sessionRejected(issuedSession);

        /** одна ошибка не блокирует пользователя: верный пароль после неё работает */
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

    /** Named даёт понятное имя случая в отчёте вместо адреса лямбды */
    private static Named<UnaryOperator<String>> wrong(String name, UnaryOperator<String> toWrongPassword) {
        return Named.of(name, toWrongPassword);
    }

    @Test
    @Tag("P1")
    @DisplayName("A-021 Блокировка после превышения допустимого числа неудачных попыток")
    @UserSession
    void userIsLockedAfterTooManyFailedAttempts() {
        int allowed = settings.failedLoginsBeforeLockout();
        Assumptions.assumeTrue(allowed < MAX_LOCKOUT_ATTEMPTS_TO_TEST,
                LOCKOUT_SETTING + " = " + allowed + " is too large for an automated check");
        TestUser user = SessionStorage.getUser();

        // ровно на пороге: попытки считаются, но блокировки ещё нет
        auth.failLogin(user.username(), WRONG_PASSWORD, allowed)
                .forEach(failed -> authCheck.notAuthenticated(failed, "failed attempt"));
        UserProperties atLimit = users.getUser(user.uuid()).getUserProperties();
        assertThat(atLimit).as("userProperties at the limit").isNotNull();
        softly.assertThat(atLimit.getLoginAttempts())
                .as("loginAttempts at the limit").isEqualTo(String.valueOf(allowed));
        softly.assertThat(atLimit.getLockoutTimestamp())
                .as("no lockout at exactly " + allowed + " failed attempts").isNullOrEmpty();

        // ещё одна ошибка сверх порога включает блокировку
        authCheck.notAuthenticated(auth.attemptLogin(user.username(), WRONG_PASSWORD),
                "failed attempt " + (allowed + 1));
        softly.assertThat(users.getUser(user.uuid()).getUserProperties().getLockoutTimestamp())
                .as("lockoutTimestamp is set after " + (allowed + 1) + " failed attempts").isNotBlank();

        // заблокированный пользователь не может войти даже с верным паролем
        authCheck.notAuthenticated(auth.attemptLogin(user.username(), user.password()),
                "correct password while locked");

        // блокировка касается только этого пользователя
        softly.assertThat(loginAsAdmin().body().isAuthenticated())
                .as("admin is not affected by the lockout of another user").isTrue();
    }

    @Test
    @Tag("P0")
    @DisplayName("A-04 Повторная аутентификация после завершения сессии")
    void reauthenticationAfterSessionEndGivesNewWorkingSession() {
        /** предусловие: сессия завершена; сам отказ после выхода проверяет A-011 */
        AuthSession oldSession = loginAsAdmin();
        auth.logout(oldSession.sessionId());

        authCheck.reauthenticated(oldSession.sessionId(), loginAsAdmin().sessionId());
    }

    @Test
    @Tag("P0")
    @DisplayName("A-041 Неизвестный идентификатор сессии отклоняется")
    void unknownSessionIdIsRejected() {
        authCheck.sessionRejected(UUID.randomUUID()
                .toString().replace("-", "").toUpperCase());
    }

    /**
     * Настоящее истечение сессии по таймауту. Запускается, только если стенд поднят с коротким
     * таймаутом сессии (Tomcat задаёт его в минутах), а тест получил то же значение:
     * mvn test -Dsession.timeoutSeconds=60 -Dgroups=slow
     */
    @Test
    @Tag("P0")
    @Tag("slow")
    @DisplayName("A-042 Сессия истекает по таймауту")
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

    /** вспомогательные методы */

    private AuthSession loginAsAdmin() {
        return loginAs(Config.getProperty("admin.username"), Config.getProperty("admin.password"));
    }

    private AuthSession loginAs(String username, String password) {

        /** AuthSession(sessionId, body): sessionId и body - разобранный SessionResponse */
        AuthSession session = auth.login(username, password);

        /** В cleanup кладётся выход, чтобы после теста сессия не осталась висеть.
         *  Затем cleanUp() достанет из cleanup.pop() выход и вызовет DELETE /session (ожидается 204).
         *  Затем базовый класс выполнит softly.assertAll().
         */
        cleanup.push(() -> auth.logoutQuietly(session.sessionId()));
        return session;
    }

}
