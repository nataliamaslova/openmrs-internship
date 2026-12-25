package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum VisitEndpoint implements Endpoint {

    CREATE(
            "/visit",
            CreateVisitRequest.class,
            VisitResponse.class
    ),

    GET_BY_UUID(
            "/visit/{uuid}",
            null,
            VisitResponse.class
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
