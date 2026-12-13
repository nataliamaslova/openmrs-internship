package org.openmrs.testing.api.constants;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public final class AppointmentConstants {

    private AppointmentConstants() {
    }

    public static final String STATUS_SCHEDULED = "Scheduled";
    public static final String STATUS_CANCELLED = "Cancelled";
    public static final String STATUS_REQUESTED = "Requested";
    public static final String STATUS_CHECKED_IN = "CheckedIn";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_MISSED = "Missed";

    public static final String KIND_SCHEDULED = "Scheduled";

    public static final String CONFLICT_PATIENT_DOUBLE_BOOKING =
            "PATIENT_DOUBLE_BOOKING";

    public static final String CONFLICT_SERVICE_UNAVAILABLE =
            "SERVICE_UNAVAILABLE";

    public static final String RECURRENCE_TYPE_WEEK = "WEEK";

    public static final int DEFAULT_DURATION_MINUTES = 30;

    public static final DayOfWeek UNAVAILABLE_SERVICE_DAY =
            DayOfWeek.MONDAY;

    public static final LocalTime UNAVAILABLE_SERVICE_START_TIME =
            LocalTime.of(9, 0);

    public static final LocalTime UNAVAILABLE_SERVICE_END_TIME =
            LocalTime.of(12, 0);

    public static final LocalTime C05_APPOINTMENT_TIME =
            LocalTime.of(15, 0);

    public static final int UNAVAILABLE_SERVICE_MAX_APPOINTMENTS_LIMIT = 5;

    public static final List<LocalTime> SORTING_TEST_TIMES = List.of(
            LocalTime.of(16, 46),
            LocalTime.of(8, 0),
            LocalTime.of(22, 30)
    );

    public static final String SORT_ASCENDING = "ascending";
    public static final String SORT_DESCENDING = "descending";
}
