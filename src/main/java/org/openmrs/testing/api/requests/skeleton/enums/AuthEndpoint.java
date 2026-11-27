package org.openmrs.testing.api.requests.skeleton.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.auth_request.ChangePasswordCredentials;
import org.openmrs.testing.api.models.auth_request.Credentials;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

@Getter
@AllArgsConstructor
public enum AuthEndpoint implements Endpoint {
    GET_SESSION("/session", Credentials.class, SessionResponse.class),
    DELETE_SESSION("/session", null, null),
    CHANGE_PASSWORD("/password", ChangePasswordCredentials.class, null);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
