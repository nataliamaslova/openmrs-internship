package org.openmrs.testing.api.requests.skeleton.requesters;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.openmrs.testing.api.models.auth_request.ChangePasswordCredentials;
import org.openmrs.testing.api.models.auth_request.Credentials;
import org.openmrs.testing.api.requests.skeleton.Endpoint;
import org.openmrs.testing.api.requests.skeleton.HttpRequest;
import org.openmrs.testing.api.requests.skeleton.interfaces.AuthEndpointInterface;
import org.openmrs.testing.config.Config;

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

    // Get session without login and password
    @Override
    public Response getSession() {
        return given()
                .spec(requestSpecification)
                .get(endpoint.getUrl());
    }

    @Override
    public Response logout() {
        return given()
                .spec(requestSpecification)
                .delete(endpoint.getUrl());
    }

    // Get session by login and password
    @Override
    public Response getSession(Credentials credentials) {
       Credentials requiredCredentials = Objects.requireNonNull(
               credentials, "credentials must not be null"
       );

       return given()
               .spec(requestSpecification)
               .auth()
               .preemptive()
               .basic(requiredCredentials.getUsername(), requiredCredentials.getPassword())
               .get(endpoint.getUrl());
    }

    // Get session by login and password and session
    @Override
    public Response getSession(Credentials credentials, String sessionId) {
        return given()
                .spec(requestSpecification)
                .cookie(Config.getProperty("cookie.session.name"), sessionId)
                .auth()
                .preemptive()
                .basic(credentials.getUsername(), credentials.getPassword())
                .get(endpoint.getUrl());
    }

    @Override
    public Response logout(String sessionId) {
        return given()
                .spec(requestSpecification)
                .cookie(Config.getProperty("cookie.session.name"), sessionId)
                .delete(endpoint.getUrl());
    }

    @Override
    public Response changePassword(ChangePasswordCredentials changePasswordCredentials, String sessionId) {
        return given()
                .spec(requestSpecification)
                .cookie(Config.getProperty("cookie.session.name"), sessionId)
                .body(changePasswordCredentials)
                .post(endpoint.getUrl());
    }
}
