package org.openmrs.testing.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterProviderRequest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_request.UpdateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

public class VisitHistoryTest extends BaseApiTest {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

    private static final String WEIGHT_CONCEPT_UUID =
            "5089AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
    private static final String HEIGHT_CONCEPT_UUID =
            "5090AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

    private PatientSteps patientSteps;
    private VisitSteps visitSteps;
    private EncounterSteps encounterSteps;

    private String patientUuid;
    private String visitUuid;
    private String encounterUuid;

    @BeforeEach
    public void prepareSteps() {
        patientSteps = new PatientSteps(requestSpecification);
        visitSteps = new VisitSteps(requestSpecification);
        encounterSteps = new EncounterSteps(requestSpecification);
    }

    @Test
    @DisplayName("D-06 | Закрытый визит и результаты доступны в истории")
    public void closedVisitAndResultsAreAvailableInHistory() {
        String visitTypeUuid = visitSteps.getVisitTypeUuid("Facility Visit");
        String encounterTypeUuid = encounterSteps.getEncounterTypeUuid("Vitals");
        String encounterRoleUuid = encounterSteps.getEncounterRoleUuid("Clinician");
        String providerUuid = encounterSteps.getProviderUuid("doctor");

        OffsetDateTime visitStart = OffsetDateTime.now(ZoneOffset.UTC)
                .minusHours(1)
                .truncatedTo(ChronoUnit.SECONDS);
        OffsetDateTime encounterTime = visitStart.plusMinutes(15);
        OffsetDateTime visitEnd = visitStart.plusMinutes(30);

        // 1. Создать нового пациента.
        IdentifierRequest identifier = patientSteps.preparePatientIdentifier();
        PatientRequest patientRequest = TestDataFactory.validPatientRequest(
                identifier.getIdentifier(),
                identifier.getIdentifierType(),
                identifier.getLocation()
        );
        patientUuid = patientSteps.createPatient(patientRequest).getUuid();
        assertThat(patientUuid).as("UUID созданного пациента").isNotBlank();

        // 2. Открыть визит.
        CreateVisitRequest visitRequest = TestDataFactory.validVisitRequest(
                patientUuid,
                visitTypeUuid,
                identifier.getLocation()
        );
        visitRequest.setStartDatetime(visitStart.format(DATE_TIME_FORMAT));

        visitUuid = visitSteps.createVisit(visitRequest).getUuid();
        assertThat(visitUuid).as("UUID созданного визита").isNotBlank();

        // 3. Сохранить вес и рост в клинической записи.
        CreateEncounterRequest encounterRequest = CreateEncounterRequest.builder()
                .patient(patientUuid)
                .visit(visitUuid)
                .encounterType(encounterTypeUuid)
                .location(identifier.getLocation())
                .encounterDatetime(encounterTime.format(DATE_TIME_FORMAT))
                .encounterProviders(List.of(
                        EncounterProviderRequest.builder()
                                .provider(providerUuid)
                                .encounterRole(encounterRoleUuid)
                                .build()
                ))
                .obs(List.of(
                        EncounterObservationRequest.builder()
                                .concept(WEIGHT_CONCEPT_UUID)
                                .value(70.0)
                                .build(),
                        EncounterObservationRequest.builder()
                                .concept(HEIGHT_CONCEPT_UUID)
                                .value(172.0)
                                .build()
                ))
                .build();

        encounterUuid = encounterSteps.createEncounter(encounterRequest).getUuid();
        assertThat(encounterUuid).as("UUID клинической записи").isNotBlank();

        // 4. Закрыть визит.
        UpdateVisitRequest closeRequest = UpdateVisitRequest.builder()
                .stopDatetime(visitEnd.format(DATE_TIME_FORMAT))
                .build();
        visitSteps.closeVisit(visitUuid, closeRequest.getStopDatetime());

        // 5. Найти закрытый визит и клиническую запись в истории пациента.
        VisitResponse visitFromHistory = visitSteps.getPatientVisits(patientUuid)
                .stream()
                .filter(visit -> visitUuid.equals(visit.getUuid()))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Закрытый визит " + visitUuid + " не найден в истории пациента"
                ));

        assertThatModels(visitRequest, visitFromHistory).match(softly);
        assertThatModels(closeRequest, visitFromHistory).match(softly);
        softly.assertThat(visitFromHistory.isVoided()).as("Визит не архивирован").isFalse();
        assertThat(visitFromHistory.getEncounters())
                .as("Клинические записи визита в истории")
                .isNotNull();
        softly.assertThat(visitFromHistory.getEncounters())
                .extracting(encounter -> encounter.getUuid())
                .as("Созданная запись присутствует в истории")
                .contains(encounterUuid);

        // 6. Прочитать запись и проверить сохранённые результаты.
        EncounterResponse savedEncounter = encounterSteps.getEncounter(encounterUuid);
        softly.assertThat(savedEncounter.getUuid()).isEqualTo(encounterUuid);
        assertThatModels(encounterRequest, savedEncounter).match(softly);
        softly.assertThat(savedEncounter.isVoided()).as("Запись не архивирована").isFalse();
        softly.assertThat(savedEncounter.getObs())
                .extracting(observation -> observation.isVoided())
                .as("Измерения не архивированы")
                .containsOnly(false);
    }

    @AfterEach
    public void cleanupTestData() {
        assertAll("Очистка данных D-06",
                () -> {
                    if (encounterUuid != null && !encounterUuid.isBlank()) {
                        encounterSteps.deleteEncounter(encounterUuid, "D-06 test cleanup");
                    }
                },
                () -> {
                    if (visitUuid != null && !visitUuid.isBlank()) {
                        visitSteps.deleteVisit(visitUuid, "D-06 test cleanup");
                    }
                },
                () -> {
                    if (patientUuid != null && !patientUuid.isBlank()) {
                        patientSteps.deletePatient(patientUuid, "D-06 test cleanup");
                    }
                }
        );
    }
}
