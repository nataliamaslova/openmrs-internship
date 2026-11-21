package org.openmrs.testing.api.requests.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter@AllArgsConstructor
public enum IdentifierEndpoint implements Endpoint {

    GET_SOURCES(
            "/idgen/identifiersource",
            null,
            null
    ),
    GENERATE(
            "/idgen/identifiersource/{uuid}/identifier",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
