package org.openmrs.testing.api.constants;

public final class ApiErrorMessage {

    private ApiErrorMessage() {
    }

    public static final String NONSENSICAL_DATE = "Nonsensical date, please check.";
    public static final String EXCEEDED_MAX_LENGTH_CODE = "error.exceededMaxLengthOfField";
    public static final String VISIT_OVERLAPS_ANOTHER_VISIT  = "This visit overlaps with another visit of the same patient.";
    public static final String APPOINTMENT_STATUS_CAN_NOT_BE_CHANGED_FROM_MISSED_TO_CHECKEDIN =
            "[Appointment status can not be changed from Missed to CheckedIn]";
    public static final String USER_DOES_NOT_HAVE_PRIVILEGE =
            "User is logged in but doesn't have the relevant privilege [Privileges required: View Appointments,Manage Appointments]";
    public static final String MAXIMUM_LENGTH_MESSAGE_TEMPLATE = "maximum length of %s";
}
