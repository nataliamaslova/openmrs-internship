package org.openmrs.testing.ui.e2e;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.AppointmentsPage;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("E2E")
@Feature("Missed appointment and patient rebooking")
@Tag("ui")
public class F03UiTest extends BaseUiTest {

    private static final String APPOINTMENT_LOCATION =
            Config.getProperty("patient.locationName");

    private final TestDataFactory factory =
            new TestDataFactory(getRequestSpecification());
    private final PatientSteps patientSteps =
            new PatientSteps(getRequestSpecification());
    private final AppointmentSteps appointmentSteps =
            new AppointmentSteps(getRequestSpecification());
    private final AppointmentServiceSteps appointmentServiceSteps =
            new AppointmentServiceSteps(getRequestSpecification());
    private final VisitSteps visitSteps =
            new VisitSteps(getRequestSpecification());

    private String createdPatientUuid;

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("F-03 UI E2E | Registering a patient, creating an appointment and marking it as Missed: "
            + "no visit is created and rebooking remains available")

    public void patientDidNotShow() {
        loginAsAdminAtOutpatientClinic();

        PatientRequest request = factory.validPatientRequest();
        String givenName = request.getPerson()
                .getNames().get(0).getGivenName();
        String familyName = request.getPerson()
                .getNames().get(0).getFamilyName();
        LocalDate birthDate = LocalDate.parse(
                request.getPerson().getBirthdate().substring(0, 10)
        );

        new PatientRegistrationPage()
                .open()
                .shouldBeOpened()
                .enterName(givenName, null, familyName)
                .selectGender(request.getPerson().getGender())
                .enterBirthDate(birthDate)
                .registerPatient();

        List<String> patientUuids = patientSteps.findPatientUuids(givenName);
        assertEquals(
                1,
                patientUuids.size(),
                "Пациент с уникальным именем не найден через API"
        );

        createdPatientUuid = patientUuids.getFirst();
        registerPatientForCleanup(createdPatientUuid);

        PatientResponse patient = patientSteps.getPatient(createdPatientUuid);

        assertEquals(
                familyName,
                patient.getPerson().getPreferredName().getFamilyName()
        );
        assertEquals(
                request.getPerson().getGender(),
                patient.getPerson().getGender()
        );
        assertTrue(
                patient.getPerson().getBirthdate()
                        .startsWith(birthDate.toString()),
                "Дата рождения в БД не совпадает с введённой в UI"
        );

        String serviceName = appointmentServiceSteps
                .getFirstExistingService()
                .getName();

        LocalDateTime appointmentStart = RandomData.randomFutureDateTime()
                .withSecond(0)
                .withNano(0);

        AppointmentsPage appointmentsPage =
                new AppointmentsPage(createdPatientUuid)
                        .open()
                        .shouldBeOpened();

        createAppointment(
                appointmentsPage,
                appointmentStart,
                serviceName,
                "F-3 auto test"
        );

        List<AppointmentResponse> createdAppointments =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        assertEquals(
                1,
                createdAppointments.size(),
                "После создания первой встречи у пациента должна быть одна встреча"
        );

        registerAppointmentForCleanup(
                createdAppointments.getFirst().getUuid()
        );

        appointmentsPage
                .editAppointment()
                .selectAppointmentStatus(AppointmentConstants.STATUS_MISSED)
                .saveEditedAppointment();

        List<AppointmentResponse> missedAppointments =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        assertEquals(1, missedAppointments.size());
        assertEquals(
                AppointmentConstants.STATUS_MISSED,
                missedAppointments.getFirst().getStatus()
        );

        assertTrue(
                visitSteps.getPatientVisits(createdPatientUuid).isEmpty(),
                "У пациента со статусом Missed не должно быть визитов"
        );

        createAppointment(
                appointmentsPage,
                appointmentStart.plusDays(1),
                serviceName,
                "F-3 rebooking"
        );

        List<AppointmentResponse> appointmentsAfterRebooking =
                appointmentSteps.findAllByPatient(createdPatientUuid);

        appointmentsAfterRebooking.stream()
                .map(AppointmentResponse::getUuid)
                .forEach(this::registerAppointmentForCleanup);

        List<String> statuses = appointmentsAfterRebooking.stream()
                .map(AppointmentResponse::getStatus)
                .toList();

        assertEquals(2, statuses.size());
        assertTrue(
                statuses.containsAll(List.of(
                        AppointmentConstants.STATUS_MISSED,
                        AppointmentConstants.STATUS_SCHEDULED
                )),
                "Ожидались встречи Missed и Scheduled, фактически: " + statuses
        );
    }

    private void createAppointment(
            AppointmentsPage page,
            LocalDateTime start,
            String serviceName,
            String notes
    ) {
        page.addAppointment()
                .selectLocation(APPOINTMENT_LOCATION)
                .selectService(serviceName)
                .selectAppointmentType(AppointmentConstants.KIND_SCHEDULED)
                .setDateTime(start)
                .setDurationMinutes(
                        AppointmentConstants.DEFAULT_DURATION_MINUTES
                )
                .enterNotes(notes)
                .save()
                .shouldHaveAppointment();
    }
}
