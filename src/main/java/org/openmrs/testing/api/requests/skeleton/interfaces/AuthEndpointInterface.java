package org.openmrs.testing.api.requests.skeleton.interfaces;

import io.restassured.response.Response;
import org.openmrs.testing.api.models.auth_request.ChangePasswordCredentials;
import org.openmrs.testing.api.models.auth_request.Credentials;

public interface AuthEndpointInterface {
    Response getSession();
    Response logout();
    Response logout(String sessionId);
    Response getSession(Credentials credentials);
    Response getSession(Credentials credentials, String sessionId);
    Response changePassword(ChangePasswordCredentials changePasswordCredentials, String sessionId);
}
