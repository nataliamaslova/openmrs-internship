package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.ResultsResponse;
import org.openmrs.testing.api.models.identifier_response.GeneratedIdentifierResponse;

@Getter
@AllArgsConstructor
public enum IdentifierEndpoint implements Endpoint {
    GET_SOURCES("/idgen/identifiersource", null, ResultsResponse.class),
    GENERATE("/idgen/identifiersource/{uuid}/identifier", null, GeneratedIdentifierResponse.class);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
