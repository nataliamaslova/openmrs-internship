package org.openmrs.testing.api.requests.skeleton.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.auth_request.UserRequest;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

@Getter
@AllArgsConstructor
public enum UserEndpoint implements Endpoint {
    CREATE("/user", UserRequest.class, null),
    GET_BY_UUID("/user/{uuid}", null, null),
    DELETE("/user/{uuid}", null, null),
    // человек, созданный вместе с пользователем, после удаления пользователя остаётся в базе
    DELETE_PERSON("/person/{uuid}", null, null);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
