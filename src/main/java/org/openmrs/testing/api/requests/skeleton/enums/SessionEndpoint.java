package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum SessionEndpoint implements Endpoint {

    GET_SESSION(
            "/session",
            null,
            null
    ),
    DELETE_SESSION(
            "/session",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
