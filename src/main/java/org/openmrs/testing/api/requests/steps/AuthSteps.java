package org.openmrs.testing.api.requests.steps;

import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.auth_request.Credentials;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AuthEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.PatientEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.AuthRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.RequestsSpecs;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.openmrs.testing.api.constants.AuthorizationConstants.SESSION_COOKIE;

/**
 * Вход, выход и работа с сессией. Работает без авторизации администратора:
 * учётные данные передаются в каждый вызов, а сессия определяется cookie.
 * Сами запросы выполняют requester'ы, а ожидаемый ответ
 * задаётся ResponseSpecs при их создании
 */
public class AuthSteps {

    /** Результат успешного входа:
     * идентификатор сессии и разобранный ответ /session */
    public record AuthSession(String sessionId, SessionResponse body) {
    }

    private final RequestSpecification unauthSpec = RequestsSpecs.unauthSpec();

    /** Вход, который должен вернуть 200 и JSON; флаг authenticated проверяет тест.
     * Если вход не удался, тест падает сразу: дальше проверять нечего.
     * Идентификатор сессии берётся из cookie JSESSIONID, а если её нет, из поля sessionId тела */
    public AuthSession login(String username, String password) {
        return StepLogger.log("Log in as user: " + username, () -> {
            ExtractableResponse<Response> response = requestLogin(username, password, ResponseSpecs.ok()).extract();
            SessionResponse body = response.as(SessionResponse.class);
            String sessionId = sessionId(response.response(), body);
            if (sessionId == null || sessionId.isBlank()) {
                throw new IllegalStateException(
                        "The login response contains neither cookie " + SESSION_COOKIE + " nor sessionId");
            }
            return new AuthSession(sessionId, body);
        });
    }

    /** Попытка входа без проверки результата: для негативных тестов */
    public Response attemptLogin(String username, String password) {
        return StepLogger.log("Attempt to log in as user: " + username, () -> {
            return requestLogin(username, password, ResponseSpecs.anyStatus()).extract().response();
        });
    }

    /** GET /session с Basic-данными; ожидаемый ответ задаёт вызывающий шаг */
    private ValidatableResponse requestLogin(String username, String password, ResponseSpecification expected) {
        Credentials credentials = Credentials.builder().username(username).password(password).build();
        return new AuthRequester(unauthSpec, AuthEndpoint.GET_SESSION, expected).getSession(credentials);
    }

    /** Несколько неудачных попыток подряд;
     * ответы возвращаются, проверяет их тест */
    public List<Response> failLogin(String username, String wrongPassword, int times) {
        return StepLogger.log("Attempt to log in " + times + " times with an incorrect password for user: " + username, () -> {
            List<Response> responses = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                responses.add(attemptLogin(username, wrongPassword));
            }
            return responses;
        });
    }

    /** Выход; ожидается 204
     * Шаг создаёт AuthRequester с sessionSpec(sessionId) и
     * спецификацией ResponseSpecs.noContent() и вызывает logout().
     * Реально уходит DELETE /session с одной cookie, без логина и пароля.
     * Код 204 проверяется жёстко внутри requester'а:
     * если сервер ответит иначе, тест упадёт на этом шаге с AssertionError
     * */
    public void logout(String sessionId) {
        StepLogger.log("Log out", () -> {
            new AuthRequester(RequestsSpecs.sessionSpec(sessionId), AuthEndpoint.DELETE_SESSION,
                    ResponseSpecs.noContent())
                    .logout();
        });
    }

    /** Для очистки: выход не должен менять результат теста */
    public void logoutQuietly(String sessionId) {
        if (sessionId == null) {
            return;
        }
        try {
            logout(sessionId);
        } catch (RuntimeException | AssertionError ignored) {
            // сессия уже могла быть завершена
        }
    }

    /** GET /session только с cookie, ответ как есть: для проверки отказа */
    public Response sessionResponse(String sessionId) {
        return StepLogger.log("Get the session response", () -> {
            return requestSession(sessionId, ResponseSpecs.anyStatus()).extract().response();
        });
    }

    /** GET /session только с cookie; ожидается 200 */
    public SessionResponse sessionInfo(String sessionId) {
        return StepLogger.log("Get session information", () -> {
            return requestSession(sessionId, ResponseSpecs.ok()).extract().as(SessionResponse.class);
        });
    }

    private ValidatableResponse requestSession(String sessionId, ResponseSpecification expected) {
        return new AuthRequester(RequestsSpecs.sessionSpec(sessionId), AuthEndpoint.GET_SESSION, expected)
                .getSession();
    }

    /**
     * Код ответа защищённого ресурса (поиск пациентов)
     * при обращении только с cookie сессии.
     * Статус не проверяется внутри: 200 для живой сессии
     * и 401 для мёртвой решает тест
     */
    public int probeProtectedResource(String sessionId) {
        return StepLogger.log("Request a protected resource using the session cookie", () -> {
            return new SearchRequester(RequestsSpecs.sessionSpec(sessionId), PatientEndpoint.SEARCH,
                    ResponseSpecs.anyStatus())
                    .search(Map.of("q", "a", "limit", 1))
                    .extract().statusCode();
        });
    }

    /** Идентификатор сессии: cookie, а если её нет,
     * поле sessionId тела ответа */
    public static String sessionId(Response response) {
        String fromCookie = response.getCookie(SESSION_COOKIE);
        return fromCookie != null ? fromCookie : response.as(SessionResponse.class).getSessionId();
    }

    private static String sessionId(Response response, SessionResponse body) {
        String fromCookie = response.getCookie(SESSION_COOKIE);
        return fromCookie != null ? fromCookie : body.getSessionId();
    }
}
