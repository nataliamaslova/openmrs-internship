package org.openmrs.testing.api.requests.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum PatientEndpoint implements Endpoint {
    CREATE(
            "/patient",
            null,
            null
    ),
    GET_BY_UUID(
            "/patient/{uuid}",
            null,
            null
    ),
    SEARCH(
            "/patient?q={query}",
            null,
            null
    ),
    DELETE(
            "/patient/{uuid}",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
