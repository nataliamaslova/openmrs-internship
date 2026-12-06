package org.openmrs.testing.api.constants;

public class TestMessages {
    public static final String REGISTERED_PATIENT_UUID_IS_NOT_BLANK =
            "The newly registered patient should have a non-blank UUID";

    public static final String PATIENT_SEARCH_RETURNS_NEWLY_REGISTERED_PATIENT =
            "Search by %s should return the newly registered patient";

    public static final String SECOND_OPENMRS_ID_SEARCH_RETURNS_NO_PATIENT =
            "Search by the second OpenMRS ID should find no patient";
}
