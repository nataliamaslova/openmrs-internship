package org.openmrs.testing.api.requests.skeleton.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.requests.skeleton.Endpoint;

@Getter
@AllArgsConstructor
public enum EncounterEndpoint implements Endpoint {

    CREATE(
            "/encounter",
            CreateEncounterRequest.class,
            EncounterResponse.class
    ),

    GET_BY_UUID(
            "/encounter/{uuid}",
            null,
            EncounterResponse.class
    ),

    DELETE(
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

    GET_DIAGNOSES(
            "/patientdiagnoses",
            null,
            null
    ),

    GET_DIAGNOSIS(
            "/patientdiagnoses/{uuid}",
            null,
            null
    ),

    DELETE_DIAGNOSIS(
            "/patientdiagnoses/{uuid}",
            null,
            null
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
