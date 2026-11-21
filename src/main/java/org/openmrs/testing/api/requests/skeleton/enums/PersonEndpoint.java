package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.PersonResponse;

@Getter
@AllArgsConstructor
public enum PersonEndpoint implements Endpoint {
    UPDATE("/person/{uuid}", PersonUpdateRequest.class, PersonResponse.class);

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
