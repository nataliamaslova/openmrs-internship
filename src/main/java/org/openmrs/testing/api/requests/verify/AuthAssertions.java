package org.openmrs.testing.api.requests.verify;

import io.restassured.response.Response;
import org.apache.http.HttpStatus;
import org.assertj.core.api.SoftAssertions;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.steps.AuthSteps;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверки отказа в доступе. Используют общий SoftAssertions теста
 */
public class AuthAssertions {

    private final SoftAssertions softly;
    private final AuthSteps auth;

    public AuthAssertions(SoftAssertions softly, AuthSteps auth) {
        this.softly = softly;
        this.auth = auth;
    }

    /**
     * Ответ означает, что пользователь не вошёл: 200 с authenticated = false
     */
    public void notAuthenticated(Response response, String what) {
        int status = response.statusCode();
        softly.assertThat(status).as(what + ": status").isEqualTo(HttpStatus.SC_OK);
        SessionResponse sessionResponse = response.then().extract().as(SessionResponse.class);
        softly.assertThat(sessionResponse.isAuthenticated())
                .as(what + ": authenticated flag").isFalse();
    }

    /**
     * Сессия недействительна: защищённый ресурс даёт 401, а /session не показывает вход
     * Здесь две мягкие проверки (softly) с той же cookie, которой мы только что вышли
     */
    public void sessionRejected(String sessionId) {
        softly.assertThat(auth.probeProtectedResource(sessionId))
                .as("protected resource with a dead session").isEqualTo(HttpStatus.SC_UNAUTHORIZED);
        notAuthenticated(auth.sessionResponse(sessionId), "session endpoint with a dead session");
    }

    /** Сессия действительна: защищённый ресурс отвечает 200. Мягкая проверка результата */
    public void sessionAlive(String sessionId) {
        softly.assertThat(auth.probeProtectedResource(sessionId))
                .as("protected resource with a live session").isEqualTo(HttpStatus.SC_OK);
    }

    /** То же как предусловие: жёсткая проверка, без рабочей сессии тест останавливается сразу */
    public void requireSessionAlive(String sessionId) {
        assertThat(auth.probeProtectedResource(sessionId))
                .as("precondition: the session works").isEqualTo(HttpStatus.SC_OK);
    }

    /**
     * Повторный вход дал новую рабочую сессию, а старая так и осталась недействительной:
     * новый вход не «оживляет» прежнюю cookie
     */
    public void reauthenticated(String oldSessionId, String newSessionId) {
        softly.assertThat(newSessionId)
                .as("a new session id after re-authentication").isNotEqualTo(oldSessionId);
        sessionAlive(newSessionId);
        softly.assertThat(auth.probeProtectedResource(oldSessionId))
                .as("re-authentication does not revive the old session").isEqualTo(HttpStatus.SC_UNAUTHORIZED);
    }
}

