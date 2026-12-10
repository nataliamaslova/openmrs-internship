package org.openmrs.testing.api.constants;

public final class ApiErrorMessage {

    private ApiErrorMessage() {
    }

    public static final String NONSENSICAL_DATE = "Nonsensical date, please check.";
    public static final String EXCEEDED_MAX_LENGTH_CODE = "error.exceededMaxLengthOfField";
    public static final String VISIT_OVERLAPS_ANOTHER_VISIT  = "This visit overlaps with another visit of the same patient.";
}