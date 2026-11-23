package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum VisitEndpoint implements Endpoint {
    CREATE(
            "/visit",
            null,
            null
    ),
    GET_BY_UUID(
            "/visit/{uuid}",
            null,
            null
    ),
    GET_ALL(
            "/visit",
            null,
            null
    ),
    UPDATE(
            "/visit/{uuid}",
            null,
            null
    ),
    DELETE(
            "/visit/{uuid}",
            null,
            null
            );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
