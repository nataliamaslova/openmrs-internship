package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.models.patient_request.Address;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PersonAttributeRequest;
import org.openmrs.testing.api.models.patient_response.PersonAttributeResponse;
import org.openmrs.testing.api.models.patient_response.PreferredAddress;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.PersonResponse;

@Getter
@AllArgsConstructor
public enum PersonEndpoint implements Endpoint {
    UPDATE("/person/{uuid}", PersonUpdateRequest.class, PersonResponse.class),
    UPDATE_NAME("/person/{uuid}/name/{nameUuid}", NameRequest.class, PersonResponse.class),
    UPDATE_ADDRESS("/person/{uuid}/address/{addressUuid}", Address.class, PreferredAddress.class),
    UPDATE_ATTRIBUTE("/person/{uuid}/attribute/{attributeUuid}", PersonAttributeRequest.class, PersonAttributeResponse.class);


    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
