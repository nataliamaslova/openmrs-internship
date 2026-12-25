package org.openmrs.testing.ui.e2e;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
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
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;

import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

@Epic("E2E")
@Feature("Patient registration, appointment completion and visit history")
@Tag("ui")
class F01UiTest extends BaseUiTest {

    private static final String APPOINTMENT_LOCATION =
            Config.getProperty("patient.locationName");

    @Test
    @Tag("P0")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("F-01 UI E2E | Patient registration, appointment completion and visit history")
    void registersPatientCompletesAppointmentAndConfirmsVisitHistory() {
        var expectedPerson =
                new TestDataFactory(getRequestSpecification()).validPersonWithPhone();
        var patientSteps = new PatientSteps(getRequestSpecification());
        var appointmentSteps = new AppointmentSteps(getRequestSpecification());
        var visitSteps = new VisitSteps(getRequestSpecification());
        var encounterSteps = new EncounterSteps(getRequestSpecification());

        var homePage = StepLogger.log("ШАГ 1. Войти через UI и открыть главную O3", () -> {
            var page = loginAsAdminAtOutpatientClinic();

            String sessionId = browserSessionId();
            SessionResponse session = new AuthSteps().sessionInfo(sessionId);

            assertThat(session.isAuthenticated()).isTrue();
            assertThat(session.getUser().getDisplay()).isEqualTo(ADMIN_USERNAME);

            return page;
        });

        var savedPatient = StepLogger.log("ШАГ 2. Зарегистрировать пациента", () -> {
            homePage.header()
                    .openPatientRegistration()
                    .fillPatientForm(expectedPerson)
                    .registerPatient();

            var name = expectedPerson.getNames().getFirst();
            String patientLookupName = name.getGivenName() + " " + name.getFamilyName();

            var patientUuids = patientSteps.findPatientUuids(patientLookupName);
            patientUuids.stream()
                    .findFirst()
                    .ifPresent(this::registerPatientForCleanup);

            assertThat(patientUuids)
                    .as("newly registered patient is found by name")
                    .hasSize(1);

            var patient = patientSteps.getPatient(patientUuids.getFirst());

            assertThatModels(expectedPerson, patient.getPerson()).match();
            assertThat(patient.isVoided()).isFalse();
            assertThat(patient.getIdentifiers()).isNotEmpty();

            String expectedPhone = expectedPerson.getAttributes().getFirst().getValue();
            assertThat(patient.getPerson().getAttributes())
                    .anySatisfy(attribute ->
                            assertThat(attribute.getValue()).isEqualTo(expectedPhone));

            return patient;
        });

        String patientUuid = savedPatient.getUuid();

        var patientChartPage = StepLogger.log("ШАГ 3. Найти пациента и открыть его карточку", () -> {
            String patientDisplayName = savedPatient.getPerson().getPreferredName().getDisplay();
            String openMrsId = savedPatient.getIdentifiers().getFirst().getIdentifier();

            var chart = new HomePage()
                    .open()
                    .shouldBeOpened()
                    .header()
                    .openPatientSearch()
                    .search(patientDisplayName)
                    .openPatient(patientDisplayName, patientUuid);

            chart.shouldDisplayOpenMrsId(openMrsId);
            webdriver().shouldHave(urlContaining("/patient/" + patientUuid + "/chart/"));

            assertThat(patientSteps.findPatientUuids(patientDisplayName))
                    .contains(patientUuid);

            return chart;
        });

        String appointmentUuid = StepLogger.log("ШАГ 4. Назначить встречу пациенту", () -> {
            var service = new AppointmentServiceSteps(getRequestSpecification())
                    .getFirstExistingService();
            var appointmentStart = RandomData.randomFutureDateTime()
                    .withSecond(0)
                    .withNano(0);

            patientChartPage
                    .openAppointments()
                    .addAppointment()
                    .fillAppointmentDetails(
                            APPOINTMENT_LOCATION,
                            service.getName(),
                            appointmentStart,
                            AppointmentConstants.DEFAULT_DURATION_MINUTES
                    )
                    .save()
                    .shouldBeOpened()
                    .shouldHaveAppointment();

            var appointment = appointmentSteps.findByPatientServiceAndStartTime(
                    patientUuid, service.getUuid(), appointmentStart);

            registerAppointmentForCleanup(appointment.getUuid());

            assertThat(appointment.getStatus())
                    .as("new appointment has the default Scheduled status")
                    .isEqualTo(AppointmentConstants.STATUS_SCHEDULED);

            return appointment.getUuid();
        });

        String visitUuid = StepLogger.log("ШАГ 5. Отметить прибытие и открыть визит", () -> {
            var visitType = visitSteps.getFirstAvailableVisitType();

            patientChartPage
                    .open()
                    .shouldBeOpened()
                    .openStartVisit()
                    .selectAppointment()
                    .selectVisitType(visitType.getDisplay())
                    .startVisit();

            var activeVisits = visitSteps.getPatientVisits(patientUuid).stream()
                    .filter(visit -> visit.getStopDatetime() == null
                            || visit.getStopDatetime().isBlank())
                    .toList();

            activeVisits.stream()
                    .map(VisitResponse::getUuid)
                    .filter(uuid -> uuid != null && !uuid.isBlank())
                    .forEach(this::registerVisitForClosure);

            var checkedInAppointment = appointmentSteps.getAppointment(appointmentUuid);
            assertThat(checkedInAppointment.getStatus())
                    .as("appointment is checked in after starting the visit")
                    .isEqualTo(AppointmentConstants.STATUS_CHECKED_IN);

            assertThat(activeVisits)
                    .as("one active visit exists for the newly registered patient")
                    .hasSize(1);

            var activeVisit = activeVisits.getFirst();
            assertThat(activeVisit.getUuid()).isNotBlank();
            assertThat(activeVisit.getVisitType())
                    .as("active visit has a visit type")
                    .isNotNull();
            assertThat(activeVisit.getVisitType().getUuid())
                    .as("active visit has the type selected in the UI")
                    .isEqualTo(visitType.getUuid());

            return activeVisit.getUuid();
        });

        String diagnosis = Concept.PULP_AND_PERIAPICAL_TISSUE_DISEASE.getDisplay();

        String encounterUuid = StepLogger.log("ШАГ 6. Сохранить диагноз в записи приёма", () -> {
            patientChartPage
                    .open()
                    .shouldBeOpened()
                    .openVisitNote()
                    .addDiagnosis(diagnosis)
                    .markDiagnosisAsPrimary(diagnosis)
                    .save();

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

            String noteUuid = visitNoteEncounters.getFirst().getUuid();
            var savedEncounter = encounterSteps.getEncounter(noteUuid);

            assertThat(savedEncounter.isVoided()).isFalse();
            assertThat(savedEncounter.getVisit().getUuid()).isEqualTo(visitWithNote.getUuid());

            var savedDiagnoses = savedEncounter.getDiagnoses();
            savedDiagnoses.stream()
                    .map(diagnosisResponse -> diagnosisResponse.getUuid())
                    .filter(uuid -> uuid != null && !uuid.isBlank())
                    .forEach(this::registerDiagnosisForCleanup);

            assertThat(savedDiagnoses)
                    .as("diagnosis is saved for the patient and Visit Note encounter")
                    .hasSize(1);
            assertThat(savedDiagnoses.getFirst().isVoided()).isFalse();
            assertThat(savedDiagnoses.getFirst().getEncounter().getUuid()).isEqualTo(noteUuid);
            assertThat(savedDiagnoses.getFirst().getPatient().getUuid()).isEqualTo(patientUuid);
            assertThat(savedDiagnoses.getFirst().getDisplay()).contains(diagnosis);

            return noteUuid;
        });

        StepLogger.log("ШАГ 7. Завершить визит", () -> {
            patientChartPage
                    .open()
                    .shouldBeOpened()
                    .endActiveVisit();

            var closedVisit = visitSteps.getVisit(visitUuid);
            assertThat(closedVisit.getStopDatetime())
                    .as("visit has a stop date after ending it in the UI")
                    .isNotBlank();
            assertThat(closedVisit.isVoided()).isFalse();

            var appointmentAfterVisitClose = appointmentSteps.getAppointment(appointmentUuid);
            assertThat(appointmentAfterVisitClose.getStatus())
                    .as("closing the visit does not change the appointment status")
                    .isEqualTo(AppointmentConstants.STATUS_CHECKED_IN);
        });

        StepLogger.log("ШАГ 8. Перевести встречу в Completed и проверить историю визита", () -> {
            patientChartPage
                    .openAppointments()
                    .editAppointment()
                    .openEditAppointmentForm()
                    .selectAppointmentStatus(AppointmentConstants.STATUS_COMPLETED)
                    .saveEditedAppointment()
                    .shouldBeOpened()
                    .shouldDisplayAppointmentStatus(AppointmentConstants.STATUS_COMPLETED);

            var completedAppointment = appointmentSteps.getAppointment(appointmentUuid);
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
        });
    }
}
