package org.openmrs.testing.api.visits;

import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;

import java.time.format.DateTimeFormatter;
import java.util.List;

final class VisitHistoryTestData {

    static final String WEIGHT_CONCEPT_UUID = "5089AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
    static final String HEIGHT_CONCEPT_UUID = "5090AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

    static final String VISIT_TYPE_NAME = "Facility Visit";
    static final String ENCOUNTER_TYPE_NAME = "Vitals";
    static final String ENCOUNTER_ROLE_NAME = "Clinician";
    static final String PROVIDER_NAME = "doctor";

    public static final String VISIT_HISTORY_CLEANUP_DESCRIPTION = "Очистка данных D-06";
    public static final String VISIT_HISTORY_CLEANUP_REASON = "D-06 test cleanup";

    static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

    /**
     * Подготавливает два измерения для клинической записи: вес в килограммах
     * и рост в сантиметрах.
     */
    static List<EncounterObservationRequest> weightAndHeightObservations() {
        double weightKg = RandomData.randomInt(60, 91);
        double heightCm = RandomData.randomInt(160, 191);
        return List.of(
                EncounterObservationRequest.builder()
                        .concept(WEIGHT_CONCEPT_UUID)
                        .value(weightKg)
                        .build(),
                EncounterObservationRequest.builder()
                        .concept(HEIGHT_CONCEPT_UUID)
                        .value(heightCm)
                        .build()
        );
    }
}
