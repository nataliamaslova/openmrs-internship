package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.ResultsResponse;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;

@Getter
@AllArgsConstructor
public enum PatientEndpoint implements Endpoint {
    CREATE("/patient", PatientRequest.class, PatientResponse.class),
    GET_BY_UUID("/patient/{uuid}", null, PatientResponse.class),
    SEARCH("/patient", null, ResultsResponse.class),
    DELETE("/patient/{uuid}", null, null);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
