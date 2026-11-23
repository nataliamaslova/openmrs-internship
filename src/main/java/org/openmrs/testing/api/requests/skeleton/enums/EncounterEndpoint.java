package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;

@Getter
@AllArgsConstructor
public enum EncounterEndpoint implements Endpoint {

    CREATE(
            "/encounter",
            null,
            null
    ),
    GET_BY_UUID(
            "/encounter/{uuid}",
            null,
            null
    ),
    GET_OBSERVATION(
            "/obs/{uuid}",
            null,
            null
    ),
    CREATE_DIAGNOSIS(
            "/patientdiagnoses",
            null,
            null
    ),
    GET_DIAGNOSIS(
            "/patientdiagnoses/{uuid}",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
