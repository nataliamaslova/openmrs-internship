package org.openmrs.testing.api.visits;

import io.restassured.specification.RequestSpecification;
import lombok.Getter;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterProviderRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.TestMessages.CREATED_VISIT_UUID_IS_NOT_BLANK;
import static org.openmrs.testing.api.constants.TestMessages.REGISTERED_PATIENT_UUID_IS_NOT_BLANK;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.DATE_TIME_FORMAT;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.ENCOUNTER_ROLE_NAME;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.ENCOUNTER_TYPE_NAME;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.PROVIDER_NAME;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.VISIT_HISTORY_CLEANUP_DESCRIPTION;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.VISIT_HISTORY_CLEANUP_REASON;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.VISIT_TYPE_NAME;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.weightAndHeightObservations;

/**
 * Готовит пациента, визит и клиническую запись с весом и ростом для D-06.
 * Хранит UUID клинической записи и визита для удаления после теста,
 * в том числе при частично выполненной подготовке.
 */
@Getter
final class VisitHistoryScenario {
    private final TestDataFactory testDataFactory;
    private final TestEntityManager entities;
    private final VisitSteps visitSteps;
    private final EncounterSteps encounterSteps;
    private String patientUuid;
    private OffsetDateTime visitEnd;
    private String visitUuid;
    private CreateVisitRequest visitRequest;
    private String encounterUuid;
    private CreateEncounterRequest encounterRequest;

    VisitHistoryScenario(RequestSpecification requestSpecification, TestEntityManager entities, VisitSteps visitSteps,
                         EncounterSteps encounterSteps
    ) {
        this.testDataFactory = new TestDataFactory(requestSpecification);
        this.entities = entities;
        this.visitSteps = visitSteps;
        this.encounterSteps = encounterSteps;
    }

    void prepare() {
        String visitTypeUuid = visitSteps.getVisitTypeUuid(VISIT_TYPE_NAME);
        String encounterTypeUuid = encounterSteps.getEncounterTypeUuid(ENCOUNTER_TYPE_NAME);
        String encounterRoleUuid = encounterSteps.getEncounterRoleUuid(ENCOUNTER_ROLE_NAME);
        String providerUuid = encounterSteps.getProviderUuid(PROVIDER_NAME);

        OffsetDateTime visitStart = OffsetDateTime.now(ZoneOffset.UTC).minusHours(1).truncatedTo(ChronoUnit.SECONDS);
        OffsetDateTime encounterTime = visitStart.plusMinutes(15);
        visitEnd = visitStart.plusMinutes(30);

        PatientRequest patientRequest = testDataFactory.validPatientRequest();
        String locationUuid = patientRequest.getIdentifiers().getFirst().getLocation();

        patientUuid = entities.createPatient(patientRequest).getUuid();
        assertThat(patientUuid).as(REGISTERED_PATIENT_UUID_IS_NOT_BLANK).isNotBlank();

        visitRequest = TestDataFactory.validVisitRequest(patientUuid, visitTypeUuid, locationUuid);
        visitRequest.setStartDatetime(visitStart.format(DATE_TIME_FORMAT));

        visitUuid = visitSteps.createVisit(visitRequest).getUuid();
        assertThat(visitUuid).as(CREATED_VISIT_UUID_IS_NOT_BLANK).isNotBlank();

        EncounterProviderRequest provider = EncounterProviderRequest.builder()
                .provider(providerUuid)
                .encounterRole(encounterRoleUuid)
                .build();

        encounterRequest = CreateEncounterRequest.builder()
                .patient(patientUuid)
                .visit(visitUuid)
                .encounterType(encounterTypeUuid)
                .location(locationUuid)
                .encounterDatetime(encounterTime.format(DATE_TIME_FORMAT))
                .encounterProviders(List.of(provider))
                .obs(weightAndHeightObservations())
                .build();

        encounterUuid = encounterSteps.createEncounter(encounterRequest).getUuid();
        assertThat(encounterUuid).as("UUID клинической записи").isNotBlank();

    }
    public void cleanup() {
        assertAll(VISIT_HISTORY_CLEANUP_DESCRIPTION,
                () -> {
                    if (encounterUuid != null && !encounterUuid.isBlank()) {
                        encounterSteps.deleteEncounter(encounterUuid, VISIT_HISTORY_CLEANUP_REASON);
                    }
                },
                () -> {
                    if (visitUuid != null && !visitUuid.isBlank()) {
                        visitSteps.deleteVisit(visitUuid, VISIT_HISTORY_CLEANUP_REASON);
                    }
                }
        );
    }
}
