package org.openmrs.testing.api.constants;

public class TestMessages {
    public static final String REGISTERED_PATIENT_UUID_IS_NOT_BLANK =
            "The newly registered patient should have a non-blank UUID";

    public static final String PATIENT_SEARCH_RETURNS_NEWLY_REGISTERED_PATIENT =
            "Search by %s should return the newly registered patient";

    public static final String SECOND_OPENMRS_ID_SEARCH_RETURNS_NO_PATIENT =
            "Search by the second OpenMRS ID should find no patient";

    public static final String CREATED_VISIT_UUID_IS_NOT_BLANK = "UUID созданного визита";

    public static final String CLOSED_VISIT_NOT_FOUND_IN_PATIENT_HISTORY =
            "Закрытый визит %s не найден в истории пациента";

    public static final String IDENTIFIER_SHOULD_BELONG_ONLY_TO_FIRST_PATIENT =
            "The identifier should still belong only to the first patient";

    public static final String APPOINTMENT_FORM_PRESERVATION_NOTE = "C-12 form data preservation";
}
