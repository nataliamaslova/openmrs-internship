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

    public static final String VISIT_IS_NOT_VOIDED = "Visit is not voided";
    public static final String VISIT_HISTORY_ENCOUNTERS = "Visit encounters in patient history";
    public static final String CREATED_ENCOUNTER_IS_IN_HISTORY = "Created encounter is present in patient history";
    public static final String ENCOUNTER_IS_NOT_VOIDED = "Encounter is not voided";
    public static final String OBSERVATIONS_ARE_NOT_VOIDED = "Observations are not voided";
    public static final String SEARCH_QUERY_MESSAGE = "Search query for %s";
    public static final String SAVED_PATIENT_FIELD_VALUE = "Saved value for %s";
    public static final String PATIENT_FIELD_VALIDATION_ERRORS = "Validation errors for %s";
    public static final String PATIENT_FIELD_LENGTH_VALIDATION_ERROR = "Length validation error for %s at length %s";
  public static final String APPOINTMENT_FORM_PRESERVATION_NOTE = "C-12 form data preservation";
}
