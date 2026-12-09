package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.visit_request.UpdateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.constants.TestMessages.CLOSED_VISIT_NOT_FOUND_IN_PATIENT_HISTORY;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;
import static org.openmrs.testing.api.visits.VisitHistoryTestData.DATE_TIME_FORMAT;


public class VisitHistoryTest extends BaseApiTest {

    private VisitSteps visitSteps;
    private EncounterSteps encounterSteps;

    private VisitHistoryScenario scenario;

    // Готовим данные для проверки истории: пациента, открытый визит
    // и клиническую запись с весом и ростом.
    @BeforeEach
    public void prepareSteps() {
        visitSteps = new VisitSteps(requestSpecification);
        encounterSteps = new EncounterSteps(requestSpecification);
        scenario = new VisitHistoryScenario(requestSpecification, entities, visitSteps, encounterSteps);
        scenario.prepare();
    }

    @Test
    @DisplayName("D-06 | Закрытый визит и результаты доступны в истории")
    public void closedVisitAndResultsAreAvailableInHistory() {
        String visitUuid = scenario.getVisitUuid();
        String encounterUuid = scenario.getEncounterUuid();

        // Закрываем визит.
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
        softly.assertThat(visitFromHistory.isVoided()).as("Визит не архивирован").isFalse();
        assertThat(visitFromHistory.getEncounters())
                .as("Клинические записи визита в истории")
                .isNotNull();
        softly.assertThat(visitFromHistory.getEncounters())
                .extracting(encounter -> encounter.getUuid())
                .as("Созданная запись присутствует в истории")
                .contains(encounterUuid);

        // Сверяем сохранённые измерения с данными, отправленными при создании записи.
        EncounterResponse savedEncounter = encounterSteps.getEncounter(encounterUuid);
        softly.assertThat(savedEncounter.getUuid()).isEqualTo(encounterUuid);
        assertThatModels(scenario.getEncounterRequest(), savedEncounter).match(softly);
        softly.assertThat(savedEncounter.isVoided()).as("Запись не архивирована").isFalse();
        softly.assertThat(savedEncounter.getObs())
                .extracting(observation -> observation.isVoided())
                .as("Измерения не архивированы")
                .containsOnly(false);
    }

    // Сценарий удаляет клиническую запись и визит.
    // За очистку пациента отвечает BaseApiTest через TestEntityManager.
    @AfterEach
    public void cleanupTestData() {
        scenario.cleanup();
    }
}
