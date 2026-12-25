package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.auth_request.ChangePasswordCredentials;
import org.openmrs.testing.api.models.auth_request.Credentials;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.AuthEndpointInterface;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.Objects;

import static io.restassured.RestAssured.given;

public class AuthRequester extends HttpRequest implements AuthEndpointInterface {

    public AuthRequester(
            RequestSpecification requestSpecification,
            Endpoint endpoint,
            ResponseSpecification responseSpecification
    ) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    // Получить сессию по тому, что есть в requestSpecification (session cookie, или ничего)
    @Override
    public ValidatableResponse getSession() {
        return StepLogger.log("GET request to " + endpoint.getUrl(), () ->
                given()
                        .spec(requestSpecification)
                        .when()
                        .get(endpoint.getUrl())
                        .then()
                        .spec(responseSpecification)
        );
    }

    // Получить сессию по login и password
    @Override
    public ValidatableResponse getSession(Credentials credentials) {
        return StepLogger.log("GET request to " + endpoint.getUrl(), () -> {
            Credentials requiredCredentials = Objects.requireNonNull(
                    credentials, "credentials must not be null"
            );

            return given()
                    .spec(requestSpecification)
                    .auth()
                    .preemptive()
                    .basic(requiredCredentials.getUsername(), requiredCredentials.getPassword())
                    .when()
                    .get(endpoint.getUrl())
                    .then()
                    .spec(responseSpecification);
        });
    }

    @Override
    public ValidatableResponse logout() {
        return StepLogger.log("DELETE request to " + endpoint.getUrl(), () ->
                given()
                        .spec(requestSpecification)
                        .when()
                        .delete(endpoint.getUrl())
                        .then()
                        .spec(responseSpecification)
        );
    }

    /**
     * использование:
     * new AuthRequester(RequestsSpecs.sessionSpec(id), AuthEndpoint.CHANGE_PASSWORD, ResponseSpecs.ok()).changePassword(model)
     */
    @Override
    public ValidatableResponse changePassword(ChangePasswordCredentials changePasswordCredentials) {
        return StepLogger.log("POST request to " + endpoint.getUrl(), () ->
                given()
                        .spec(requestSpecification)
                        .body(changePasswordCredentials)
                        .when()
                        .post(endpoint.getUrl())
                        .then()
                        .spec(responseSpecification)
        );
    }
}
