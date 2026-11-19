package org.openmrs.testing.api.requests.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;

@Getter
@AllArgsConstructor
public enum PatientEndpoint implements Endpoint {
    GET_IDENTIFIER_SOURCE(
            "/idgen/identifiersource",
            IdentifierRequest.class,
            IdentifierResponse.class
            ),

    PATIENT_IDENTIFIER(
            "/idgen/identifiersource/ + identifiersourceUUID + /identifier",

    )

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
