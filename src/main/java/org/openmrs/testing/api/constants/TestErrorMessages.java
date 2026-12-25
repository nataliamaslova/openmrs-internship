package org.openmrs.testing.api.constants;

public final class TestErrorMessages {


    private TestErrorMessages() {
    }

    public static final String PERSON_ATTRIBUTE_TYPE_NOT_FOUND =
            "Person attribute type '%s' was not found in OpenMRS";

    public static final String DUPLICATE_PATIENT_REGISTRATION_RETURNED_CREATED =
            "Repeat patient registration returned HTTP 201 Created with the same personal details and a new OpenMRS ID.";

    public static final String PHONE_ATTRIBUTE_TYPE_NOT_FOUND =
            "OpenMRS person attribute type 'Telephone Number' was not found.";

    public static final String UNKNOWN_PATIENT_SEARCH_CRITERION =
            "Unknown patient search criterion: %s";
}

