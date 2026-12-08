package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.auth_request.UserRequest;
import org.openmrs.testing.api.models.auth_response.UserResponse;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.requests.skeleton.enums.UserEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    /** Пользователь без ролей; пароль удовлетворяет правилам OpenMRS
     * (регистры, цифры, длина не меньше 8)
     * */
    public TestUser createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "qa_auth_" + suffix;
        String password = "Qa" + suffix + "9x";

        UserRequest request = UserRequest.builder()
                .username(username)
                .password(password)
                .person(PersonRequest.builder()
                        .gender("M")
                        .names(List.of(NameRequest.builder()
                                .givenName("Auth")
                                .familyName("Test" + suffix)
                                .build()))
                        .build())
                .build();

        UserResponse created = new CrudRequester(requestSpecification, UserEndpoint.CREATE, ResponseSpecs.created())
                .create(request).extract().as(UserResponse.class);
        return new TestUser(created, username, password);
    }

    /** Полное представление пользователя:
     * содержит userProperties (loginAttempts, lockoutTimestamp)
     */
    public UserResponse getUser(String userUuid) {
        return new CrudRequester(requestSpecification, UserEndpoint.GET_BY_UUID, ResponseSpecs.ok())
                .get(userUuid, Map.of("v", "full")).extract().as(UserResponse.class);
    }

    /** Физически удаляет пользователя и связанного с ним человека:
     * оба созданы самим тестом
     */
    public void delete(TestUser testUser) {
        new CrudRequester(requestSpecification, UserEndpoint.DELETE, ResponseSpecs.noContent())
                .delete(testUser.uuid(), Map.of("purge", "true"));

        if (testUser.user().getPerson() != null && testUser.user().getPerson().getUuid() != null) {
            new CrudRequester(requestSpecification, UserEndpoint.DELETE_PERSON, ResponseSpecs.noContent())
                    .delete(testUser.user().getPerson().getUuid(), Map.of("purge", "true"));
        }
    }
}
