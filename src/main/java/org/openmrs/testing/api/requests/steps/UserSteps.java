package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.auth_request.UserRequest;
import org.openmrs.testing.api.models.auth_response.UserResponse;
import org.openmrs.testing.api.requests.skeleton.enums.UserEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.Map;

/** Временные пользователи для тестов входа.
 * Работает под администратором (adminSpec)
 * */
public class UserSteps {

    /** Созданный пользователь вместе с паролем,
     * который известен только тесту
     * */
    public record TestUser(UserResponse user, String username, String password) {
        public String uuid() {
            return user.getUuid();
        }
    }

    private final RequestSpecification requestSpecification;

    public UserSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    /** Создаёт пользователя по готовому запросу - TestDataFactory.validUserRequest().
     * Пароль берётся из запроса: сервер его не возвращает
     */
    public TestUser createUser(UserRequest request) {
        return StepLogger.log("Create a test user", () -> {
            UserResponse created = new CrudRequester(requestSpecification, UserEndpoint.CREATE, ResponseSpecs.created())
                    .create(request).extract().as(UserResponse.class);
            return new TestUser(created, request.getUsername(), request.getPassword());
        });
    }

    /** Полное представление пользователя:
     * содержит userProperties (loginAttempts, lockoutTimestamp)
     */
    public UserResponse getUser(String userUuid) {
        return StepLogger.log("Get user: " + userUuid, () -> {
            return new CrudRequester(requestSpecification, UserEndpoint.GET_BY_UUID, ResponseSpecs.ok())
                    .get(userUuid, Map.of("v", "full")).extract().as(UserResponse.class);
        });
    }

    /** Физически удаляет пользователя и связанного с ним человека:
     * оба созданы самим тестом
     */
    public void delete(TestUser testUser) {
        StepLogger.log("Delete a test user and the associated person", () -> {
            new CrudRequester(requestSpecification, UserEndpoint.DELETE, ResponseSpecs.noContent())
                    .delete(testUser.uuid(), Map.of("purge", "true"));

            if (testUser.user().getPerson() != null && testUser.user().getPerson().getUuid() != null) {
                new CrudRequester(requestSpecification, UserEndpoint.DELETE_PERSON, ResponseSpecs.noContent())
                        .delete(testUser.user().getPerson().getUuid(), Map.of("purge", "true"));
            }
        });
    }
}
