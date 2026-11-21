package org.openmrs.testing.api.requests.skeleton.enums;

import org.openmrs.testing.api.requests.skeleton.Endpoint;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse;

@Getter
@AllArgsConstructor
public enum ReferenceEndpoint implements Endpoint {

    PATIENT_IDENTIFIER_TYPES(
            "/patientidentifiertype",
            null,
            null
    ),
    LOCATIONS(
            "/location",
            null,
            null
    ),
    PROVIDERS(
            "/provider",
            null,
            null
    ),
    VISIT_TYPES(
            "/visittype",
            null,
            null
    ),
    ENCOUNTER_TYPES(
            "/encountertype",
            null,
            null
    ),
    ENCOUNTER_ROLES(
            "/encounterrole",
            null,
            null
    ),
    APPOINTMENT_SERVICES(
            "/appointmentService/all/default",
            null,
            null
    ),
    CONCEPTS(
            "/concept",
            null,
            null
    ),
    CONCEPT_BY_UUID(
            "/concept/{uuid}",
            null,
            null
    ),
    DRUGS(
            "/drug",
            null,
            null
    ),
    ORDER_TYPES(
            "/ordertype",
            null,
            null
    ),
    ORDER_FREQUENCIES(
            "/orderfrequency",
            null,
            null
    ),
    CARE_SETTINGS(
            "/caresetting",
            null,
            null
    ),
    GET_PERSON_ATTRIBUTE_TYPES(
            "/personattributetype",
            null,
            PersonAttributeTypesResponse.class
    );

    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
