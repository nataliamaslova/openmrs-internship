package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.ValidatableResponse;
import org.openmrs.testing.api.models.auth_request.ChangePasswordCredentials;
import org.openmrs.testing.api.models.auth_request.Credentials;

/**
 * Запросы к /session и /password. Сессия передаётся только через
 * RequestSpecification(RequestsSpecs.sessionSpec), как и авторизация в остальных requester'ах.
 * Ответ проверяется ResponseSpecification, переданной при создании requester'а
 */
public interface AuthEndpointInterface {

    // Сессия по тому, что есть в RequestSpecification: cookie сессии, логин и пароль или ничего
    ValidatableResponse getSession();

    // Сессия по логину и паролю (Basic); cookie добавится, если она есть в RequestSpecification
    ValidatableResponse getSession(Credentials credentials);

    ValidatableResponse logout();

    ValidatableResponse changePassword(ChangePasswordCredentials changePasswordCredentials);
}
