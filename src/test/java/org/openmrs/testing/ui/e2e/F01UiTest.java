package org.openmrs.testing.ui.e2e;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.Concept;
import org.openmrs.testing.api.EncounterType;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.AuthSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;

import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

class F01UiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("F-01 UI E2E | Patient registration, appointment completion and visit history")
    void registersPatientCompletesAppointmentAndConfirmsVisitHistory() {
        var expectedPerson =
                new TestDataFactory(getRequestSpecification()).validPersonWithPhone();

        var name = expectedPerson.getNames().getFirst();

        // ШАГ 1. Войти через UI и открыть главную O3.
        var homePage = loginAsAdminAtOutpatientClinic();

        // API: проверить сессию, созданную UI-входом.
        String sessionId = browserSessionId();
        SessionResponse session = new AuthSteps().sessionInfo(sessionId);

        assertThat(session.isAuthenticated()).isTrue();
        assertThat(session.getUser().getDisplay())
                .isEqualTo(Config.getProperty("admin.username"));

        // ШАГ 2. Заполнить форму через UI и зарегистрировать пациента.
        homePage.header()
                .openPatientRegistration()
                .fillPatientForm(expectedPerson)
                .registerPatient();

        var patientSteps = new PatientSteps(getRequestSpecification());
        String patientLookupName = name.getGivenName() + " " + name.getFamilyName();

        // API: найти созданную карточку, чтобы получить UUID для следующих шагов.
        var patientUuids = patientSteps.findPatientUuids(patientLookupName);
        patientUuids.stream()
                .findFirst()
                .ifPresent(this::registerPatientForCleanup);

        assertThat(patientUuids)
                .as("newly registered patient is found by name")
                .hasSize(1);

        String patientUuid = patientUuids.getFirst();

        // API: проверить сохранённые данные пациента.
        var savedPatient = patientSteps.getPatient(patientUuid);

        assertThatModels(expectedPerson, savedPatient.getPerson()).match();
        assertThat(savedPatient.isVoided()).isFalse();
        assertThat(savedPatient.getIdentifiers()).isNotEmpty();

        String expectedPhone = expectedPerson.getAttributes().getFirst().getValue();
        assertThat(savedPatient.getPerson().getAttributes())
                .anySatisfy(attribute ->
                        assertThat(attribute.getValue()).isEqualTo(expectedPhone));

        // ШАГ 3. Найти этого пациента через UI и открыть его карточку.
        String patientDisplayName =
                savedPatient.getPerson().getPreferredName().getDisplay();
        String openMrsId = savedPatient.getIdentifiers().getFirst().getIdentifier();

        var patientChartPage = new HomePage()
                .open()
                .shouldBeOpened()
                .header()
                .openPatientSearch()
                .search(patientDisplayName)
                .openPatient(patientDisplayName, patientUuid);

        patientChartPage.shouldDisplayOpenMrsId(openMrsId);

        webdriver().shouldHave(urlContaining(
                "/patient/" + patientUuid + "/chart/"
        ));

        // API: проверить, что поиск по имени возвращает того же пациента.
        var patientSearchResults =
                patientSteps.findPatientUuids(patientDisplayName);

        assertThat(patientSearchResults).contains(patientUuid);

        // ШАГ 4. Создать встречу через UI. Тип не выбираем,
        // чтобы проверить, что системе назначается Scheduled по умолчанию.
        var service = new AppointmentServiceSteps(getRequestSpecification())
                .getFirstExistingService();

        var appointmentStart = RandomData.randomFutureDateTime()
                .withSecond(0)
                .withNano(0);

        patientChartPage
                .openAppointments()
                .addAppointment()
                .fillAppointmentDetails(
                        Config.getProperty("patient.locationName"),
                        service.getName(),
                        appointmentStart,
                        AppointmentConstants.DEFAULT_DURATION_MINUTES
                )
                .save()
                .shouldBeOpened()
                .shouldHaveAppointment();

        // API: найти встречу, зарегистрировать её на очистку и проверить статус.
        var appointmentSteps = new AppointmentSteps(getRequestSpecification());
        var savedAppointment = appointmentSteps.findByPatientServiceAndStartTime(
                patientUuid,
                service.getUuid(),
                appointmentStart
        );

        registerAppointmentForCleanup(savedAppointment.getUuid());

        assertThat(savedAppointment.getStatus())
                .as("new appointment has the default Scheduled status")
                .isEqualTo(AppointmentConstants.STATUS_SCHEDULED);

        // ШАГ 5. Отметить прибытие пациента и открыть визит через UI.
        var visitSteps = new VisitSteps(getRequestSpecification());
        var visitType = visitSteps.getFirstAvailableVisitType();

        patientChartPage
                .open()
                .shouldBeOpened()
                .openStartVisit()
                .selectAppointment()
                .selectVisitType(visitType.getDisplay())
                .startVisit();

        // API: получить созданный визит и сразу зарегистрировать его закрытие при очистке.
        var activeVisits = visitSteps.getPatientVisits(patientUuid).stream()
                .filter(visit -> visit.getStopDatetime() == null || visit.getStopDatetime().isBlank())
                .toList();
        activeVisits.stream()
                .map(VisitResponse::getUuid)
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(this::registerVisitForClosure);

        // API: подтвердить, что встреча отмечена как CheckedIn.
        var checkedInAppointment = appointmentSteps.getAppointment(savedAppointment.getUuid());
        assertThat(checkedInAppointment.getStatus())
                .as("appointment is checked in after starting the visit")
                .isEqualTo(AppointmentConstants.STATUS_CHECKED_IN);

        assertThat(activeVisits)
                .as("one active visit exists for the newly registered patient")
                .hasSize(1);

        String visitUuid = activeVisits.getFirst().getUuid();
        assertThat(visitUuid).isNotBlank();

        assertThat(activeVisits.getFirst().getVisitType())
                .as("active visit has a visit type")
                .isNotNull();

        assertThat(activeVisits.getFirst().getVisitType().getUuid())
                .as("active visit has the type selected in the UI")
                .isEqualTo(visitType.getUuid());

        String diagnosis = Concept.PULP_AND_PERIAPICAL_TISSUE_DISEASE.getDisplay();

        // ШАГ 6. Добавить диагноз через UI.
        patientChartPage
                .open()
                .shouldBeOpened()
                .openVisitNote()
                .addDiagnosis(diagnosis)
                .markDiagnosisAsPrimary(diagnosis)
                .save();

        // API: найти созданный Visit Note encounter и зарегистрировать его на очистку.
        var visitWithNote = visitSteps.getVisit(visitUuid);
        var visitNoteEncounters = visitWithNote.getEncounters().stream()
                .filter(encounter -> encounter.getDisplay() != null
                        && encounter.getDisplay().contains(EncounterType.VISIT_NOTE.getDisplay()))
                .toList();
        visitNoteEncounters.stream()
                .map(encounter -> encounter.getUuid())
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(this::registerEncounterForCleanup);

        assertThat(visitNoteEncounters)
                .as("a Visit Note encounter was added to the active visit")
                .hasSize(1);

        String encounterUuid = visitNoteEncounters.getFirst().getUuid();
        var encounterSteps = new EncounterSteps(getRequestSpecification());
        var savedEncounter = encounterSteps.getEncounter(encounterUuid);

        assertThat(savedEncounter.isVoided()).isFalse();
        assertThat(savedEncounter.getVisit().getUuid()).isEqualTo(visitWithNote.getUuid());

        // API: проверить, что диагноз сохранён для пациента в этом encounter.
        var savedDiagnoses = savedEncounter.getDiagnoses();
        savedDiagnoses.stream()
                .map(diagnosisResponse -> diagnosisResponse.getUuid())
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(this::registerDiagnosisForCleanup);

        assertThat(savedDiagnoses)
                .as("diagnosis is saved for the patient and Visit Note encounter")
                .hasSize(1);
        assertThat(savedDiagnoses.getFirst().isVoided()).isFalse();
        assertThat(savedDiagnoses.getFirst().getEncounter().getUuid())
                .isEqualTo(encounterUuid);
        assertThat(savedDiagnoses.getFirst().getPatient().getUuid())
                .isEqualTo(patientUuid);
        assertThat(savedDiagnoses.getFirst().getDisplay())
                .contains(diagnosis);

        // ШАГ 7. Завершить активный визит через UI.
        patientChartPage
                .open()
                .shouldBeOpened()
                .endActiveVisit();

        // API: подтвердить дату закрытия визита и неизменность статуса встречи.
        var closedVisit = visitSteps.getVisit(visitUuid);
        assertThat(closedVisit.getStopDatetime())
                .as("visit has a stop date after ending it in the UI")
                .isNotBlank();

        assertThat(closedVisit.isVoided()).isFalse();

        var appointmentAfterVisitClose = appointmentSteps.getAppointment(savedAppointment.getUuid());
        assertThat(appointmentAfterVisitClose.getStatus())
                .as("closing the visit does not change the appointment status")
                .isEqualTo(AppointmentConstants.STATUS_CHECKED_IN);

        // ШАГ 8. Перевести встречу в Completed через UI и убедиться, что статус виден в карточке.
        patientChartPage
                .openAppointments()
                .editAppointment()
                .openEditAppointmentForm()
                .selectAppointmentStatus(AppointmentConstants.STATUS_COMPLETED)
                .saveEditedAppointment()
                .shouldBeOpened()
                .shouldDisplayAppointmentStatus(AppointmentConstants.STATUS_COMPLETED);

        // API: подтвердить Completed и наличие закрытого визита с Visit Note в истории пациента.
        var completedAppointment = appointmentSteps.getAppointment(savedAppointment.getUuid());
        assertThat(completedAppointment.getStatus())
                .as("appointment is manually completed in the UI")
                .isEqualTo(AppointmentConstants.STATUS_COMPLETED);

        var visitInHistory = visitSteps.findPatientVisit(patientUuid, visitUuid)
                .orElseThrow(() -> new AssertionError(
                        "Closed visit was not found in the patient's visit history"
                ));

        assertThat(visitInHistory.getStopDatetime()).isNotBlank();
        assertThat(visitInHistory.getEncounters())
                .extracting(encounter -> encounter.getUuid())
                .contains(encounterUuid);

        var diagnosesInHistory = encounterSteps.getEncounter(encounterUuid).getDiagnoses();
        assertThat(diagnosesInHistory)
                .as("the Visit Note diagnosis remains available after appointment completion")
                .hasSize(1);
        assertThat(diagnosesInHistory.getFirst().isVoided()).isFalse();
        assertThat(diagnosesInHistory.getFirst().getDisplay()).contains(diagnosis);
    }
}
