package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.visit_request.UpdateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.constants.TestMessages.CLOSED_VISIT_NOT_FOUND_IN_PATIENT_HISTORY;
import static org.openmrs.testing.api.constants.TestMessages.CREATED_ENCOUNTER_IS_IN_HISTORY;
import static org.openmrs.testing.api.constants.TestMessages.ENCOUNTER_IS_NOT_VOIDED;
import static org.openmrs.testing.api.constants.TestMessages.OBSERVATIONS_ARE_NOT_VOIDED;
import static org.openmrs.testing.api.constants.TestMessages.VISIT_HISTORY_ENCOUNTERS;
import static org.openmrs.testing.api.constants.TestMessages.VISIT_IS_NOT_VOIDED;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.DATE_TIME_FORMAT;

@Tag("api")
public class VisitHistoryTest extends BaseApiTest {

    private VisitSteps visitSteps;
    private EncounterSteps encounterSteps;

    private VisitHistoryScenario scenario;

    @BeforeEach
    public void prepareSteps() {
        visitSteps = new VisitSteps(requestSpecification);
        encounterSteps = new EncounterSteps(requestSpecification);
        scenario = new VisitHistoryScenario(requestSpecification, entities, visitSteps, encounterSteps);
        scenario.prepare();
    }

    @Test
	@Tag("P0")
	@Tag("positive")
    @DisplayName("D-06 API | Closed visit and results are available in history")
    public void closedVisitAndResultsAreAvailableInHistory() {
        String visitUuid = scenario.getVisitUuid();
        String encounterUuid = scenario.getEncounterUuid();

        UpdateVisitRequest closeRequest = UpdateVisitRequest.builder()
                .stopDatetime(scenario.getVisitEnd().format(DATE_TIME_FORMAT))
                .build();
        visitSteps.closeVisit(visitUuid, closeRequest.getStopDatetime());

        // Проверяем, что закрытый визит есть в истории пациента
        // и содержит созданную клиническую запись.
        VisitResponse visitFromHistory = visitSteps.findPatientVisit(scenario.getPatientUuid(), visitUuid)
                .orElseThrow(() -> new AssertionError(
                        CLOSED_VISIT_NOT_FOUND_IN_PATIENT_HISTORY.formatted(visitUuid)
                ));

        assertThatModels(scenario.getVisitRequest(), visitFromHistory).match(softly);
        assertThatModels(closeRequest, visitFromHistory).match(softly);
        softly.assertThat(visitFromHistory.isVoided()).as(VISIT_IS_NOT_VOIDED).isFalse();
        assertThat(visitFromHistory.getEncounters())
                .as(VISIT_HISTORY_ENCOUNTERS)
                .isNotNull();
        softly.assertThat(visitFromHistory.getEncounters())
                .extracting(encounter -> encounter.getUuid())
                .as(CREATED_ENCOUNTER_IS_IN_HISTORY)
                .contains(encounterUuid);

        // Сверяем сохранённые измерения с данными, отправленными при создании записи.
        EncounterResponse savedEncounter = encounterSteps.getEncounter(encounterUuid);
        softly.assertThat(savedEncounter.getUuid()).isEqualTo(encounterUuid);
        assertThatModels(scenario.getEncounterRequest(), savedEncounter).match(softly);
        softly.assertThat(savedEncounter.isVoided()).as(ENCOUNTER_IS_NOT_VOIDED).isFalse();
        softly.assertThat(savedEncounter.getObs())
                .extracting(observation -> observation.isVoided())
                .as(OBSERVATIONS_ARE_NOT_VOIDED)
                .containsOnly(false);
    }

    // Сценарий удаляет клиническую запись и визит.
    // За очистку пациента отвечает BaseApiTest через TestEntityManager.
    @AfterEach
    public void cleanupTestData() {
        scenario.cleanup();
    }
}
