package org.openmrs.testing.api.requests.skeleton;

public enum Endpoint {

    PATIENT("/patient"),
    PERSON("/person"),
    GENERATE_IDENTIFIER("/idgen/identifiersource/{sourceUuid}/identifier"),
    IDENTIFIER_SOURCES("/idgen/identifiersource"),
    PATIENT_IDENTIFIER_TYPES("/patientidentifiertype"),
    LOCATIONS("/location"),
    PROVIDERS("/provider"),
    VISIT_TYPES("/visittype"),
    APPOINTMENT_SERVICES("/appointmentService/all/default"),
    ENCOUNTER_TYPES("/encountertype"),
    ENCOUNTER_ROLES("/encounterrole"),
    CONCEPTS("/concept"),
    CONCEPT_BY_UUID("/concept/{conceptUuid}"),
    DRUGS("/drug"),
    ORDER_TYPES("/ordertype"),
    ORDER_FREQUENCIES("/orderfrequency"),
    CARE_SETTINGS("/caresetting"),
    SYSTEM_SETTING("/systemsetting/{property}"),
    TASK_DEFINITIONS("/taskdefinition");

    private final String url;

    Endpoint(String url) {
        this.url = url;
    }

    public String getUrl() {
        return url;
    }
}
