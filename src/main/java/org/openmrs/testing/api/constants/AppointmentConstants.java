package org.openmrs.testing.api.constants;

public final class AppointmentConstants {

    private AppointmentConstants() {
    }

    public static final String STATUS_SCHEDULED = "Scheduled";
    public static final String STATUS_CANCELLED = "Cancelled";

    public static final String KIND_SCHEDULED = "Scheduled";

    public static final String CONFLICT_PATIENT_DOUBLE_BOOKING =
            "PATIENT_DOUBLE_BOOKING";

    public static final String CONFLICT_SERVICE_UNAVAILABLE =
            "SERVICE_UNAVAILABLE";

    public static final String RECURRENCE_TYPE_WEEK = "WEEK";

    public static final int DEFAULT_DURATION_MINUTES = 20;
}
