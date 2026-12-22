package org.openmrs.testing.ui.appointments;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.constants.TestMessages;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.common.annotations.StatusFilterSession;
import org.openmrs.testing.common.extensions.StatusFilterSessionExtension;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.storage.SessionStorage;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;
import org.openmrs.testing.ui.pages.PatientChartPage;
import org.openmrs.testing.ui.pages.components.AppointmentForm;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@Epic("Appointments")
@Tag("ui")
class AppointmentsUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment creation")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession
    @DisplayName("C-01 UI | Creating an appointment with the default Scheduled status")
    void createsScheduledAppointment() {
        var patient = SessionStorage.getPatient();
        var service = new AppointmentServiceSteps(getRequestSpecification())
                .getFirstExistingService();
        var start = RandomData.randomFutureDateTime()
                .withSecond(0)
                .withNano(0);

        loginAsAdminAtOutpatientClinic();

        new PatientChartPage(patient.getUuid())
                .open()
                .openAppointments()
                .addAppointment()
                .selectLocation(Config.getProperty("patient.locationName"))
                .selectService(service.getName())
                .setDateTime(start)
                .setDurationMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES)
                .save()
                .shouldBeOpened();

        var saved = new AppointmentSteps(getRequestSpecification())
                .findByPatientServiceAndStartTime(
                        patient.getUuid(), service.getUuid(), start);

        SessionStorage.add(saved);
        assertThat(saved.getStatus())
                .isEqualTo(AppointmentConstants.STATUS_SCHEDULED);
    }

    @Test
    @Tag("P0")
    @Tag("negative")
    @Feature("Appointment creation")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession
    @DisplayName("C-02 UI | Showing a warning and not saving a double booking")
    void showsConflictAndDoesNotSaveOverlappingAppointment() {
        var patient = SessionStorage.getPatient();
        var requestSpecification = getRequestSpecification();

        var setup = new TestEntityManager(requestSpecification);
        var firstAppointment = setup.createAppointment();
        SessionStorage.add(firstAppointment);

        var service = new AppointmentServiceSteps(requestSpecification)
                .getFirstExistingService();

        var start = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(firstAppointment.getStartDateTime()),
                ZoneId.systemDefault()
        );

        loginAsAdminAtOutpatientClinic();

        var appointmentForm = new PatientChartPage(patient.getUuid())
                .open()
                .openAppointments()
                .addAppointment()
                .selectLocation(Config.getProperty("patient.locationName"))
                .selectService(service.getName())
                .setDateTime(start)
                .setDurationMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES);

        appointmentForm.clickSave();

        appointmentForm
                .shouldShowPatientDoubleBookingMessage()
                .shouldBeOpened();

        var searchRequest = AppointmentSearchRequest.builder()
                .patientUuid(patient.getUuid())
                .startDate(start.toLocalDate().minusDays(1).toString())
                .endDate(start.toLocalDate().plusDays(1).toString())
                .build();

        var appointments = new AppointmentSteps(requestSpecification)
                .searchAppointments(searchRequest);

        var appointmentUuids = appointments.stream()
                .map(AppointmentResponse::getUuid)
                .toList();

        assertThat(appointmentUuids)
                .containsExactly(firstAppointment.getUuid());
    }

    @Test
    @Tag("P1")
    @Tag("positive")
    @Feature("Appointment management")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-07 UI | Cancelling a scheduled appointment")
    void cancelsScheduledAppointmentViaUi() {
        PatientResponse patient = SessionStorage.getPatient();

        TestEntityManager setup = new TestEntityManager(getRequestSpecification());
        ZonedDateTime start = setup.createDateTime(1, ZoneId.systemDefault());

        CreateAppointmentRequest request = setup.prepareScheduledAppointmentRequest(patient.getUuid(), "C-07 cancellation");
        request.setStartDateTime(setup.formatDateTime(start));
        request.setEndDateTime(setup.formatDateTime(start.plusMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES)));

        AppointmentResponse appointment = setup.createAppointment(request);
        SessionStorage.add(appointment);
        loginAsAdminAtOutpatientClinic();

        new PatientChartPage(patient.getUuid())
                .open()
                .shouldBeOpened()
                .openAppointments()
                .shouldHaveAppointment()
                .editAppointment()
                .openEditAppointmentForm()
                .selectAppointmentStatus(AppointmentConstants.STATUS_CANCELLED)
                .saveEditedAppointment()
                .shouldHaveNoUpcomingAppointments();

        AppointmentResponse savedAppointment = new AppointmentSteps(getRequestSpecification())
                .getAppointment(appointment.getUuid());

        assertThat(savedAppointment.getStatus())
                .isEqualTo(AppointmentConstants.STATUS_CANCELLED);
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment search")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession(6)
    @StatusFilterSession
    @DisplayName("C-10.1 UI | Filtering appointments by status")
    void filtersDailyAppointmentsByStatus(List<AppointmentResponse> appointments) {
        List<String> statuses = StatusFilterSessionExtension.STATUSES;

        LocalDate appointmentDate = Instant.ofEpochMilli(appointments.getFirst().getStartDateTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        loginAsAdminAtOutpatientClinic();

        new HomePage()
                .open()
                .shouldBeOpened()
                .openAppointments()
                .shouldBeOpened()
                .selectAppointmentDate(appointmentDate)
                .shouldHaveAppointments()
                .openStatusFilter()
                .shouldFilterAppointmentsByStatuses(appointments, statuses);
    }

    @Disabled("Known bug: ascending Appointment time sorting places 17:46 before 09:00")
    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment search")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession(3)
    @DisplayName("C-10.2 UI | Sorting daily appointments by appointment time")
    void sortsDailyAppointmentsByTime() {
        List<PatientResponse> patients = SessionStorage.getPatients();

        List<String> statuses = Collections.nCopies(patients.size(), AppointmentConstants.STATUS_SCHEDULED);

        TestEntityManager setup = new TestEntityManager(getRequestSpecification());
        List<AppointmentResponse> appointments = setup.createAppointmentsWithStatuses(
                patients, statuses, AppointmentConstants.SORTING_TEST_TIMES, "C-10.2 sorting by time");
        LocalDate appointmentDate = Instant.ofEpochMilli(appointments.getFirst().getStartDateTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        loginAsAdminAtOutpatientClinic();

        List<String> ascendingPatientIdentifiers = appointments.stream()
                .sorted(Comparator.comparing(AppointmentResponse::getStartDateTime))
                .map(appointment -> appointment.getPatient().getOpenMRSID())
                .toList();

        List<String> descendingPatientIdentifiers = ascendingPatientIdentifiers.reversed();

        new HomePage()
                .open()
                .shouldBeOpened()
                .openAppointments()
                .shouldBeOpened()
                .selectAppointmentDate(appointmentDate)
                .shouldHaveAppointments()
                .sortByAppointmentTime()
                .shouldHaveAppointmentTimeSortDirection(AppointmentConstants.SORT_ASCENDING)
                .shouldHaveAppointmentsInOrder(ascendingPatientIdentifiers)
                .sortByAppointmentTime()
                .shouldHaveAppointmentTimeSortDirection(AppointmentConstants.SORT_DESCENDING)
                .shouldHaveAppointmentsInOrder(descendingPatientIdentifiers);
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment search")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession(5)
    @DisplayName("C-10.3 UI | Sorting daily appointments by patient name")
    void sortsDailyAppointmentsByPatientName() {
        List<PatientResponse> patients = SessionStorage.getPatients();
        List<String> statuses = Collections.nCopies(patients.size(), AppointmentConstants.STATUS_SCHEDULED);

        TestEntityManager setup = new TestEntityManager(getRequestSpecification());
        List<AppointmentResponse> appointments = setup.createAppointmentsWithStatuses(patients, statuses, "C-10.3 sorting by name");

        LocalDate appointmentDate = Instant.ofEpochMilli(appointments.getFirst().getStartDateTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        List<String> ascendingPatientIdentifiers = appointments.stream()
                .sorted(Comparator.comparing(appointment -> appointment.getPatient().getName(), String.CASE_INSENSITIVE_ORDER))
                .map(appointment -> appointment.getPatient().getOpenMRSID())
                .toList();

        List<String> descendingPatientIdentifiers = ascendingPatientIdentifiers.reversed();

        loginAsAdminAtOutpatientClinic();

        new HomePage()
                .open()
                .shouldBeOpened()
                .openAppointments()
                .shouldBeOpened()
                .selectAppointmentDate(appointmentDate)
                .shouldHaveAppointments()
                .sortByPatientName()
                .shouldHaveAppointmentsInOrder(ascendingPatientIdentifiers)
                .sortByPatientName()
                .shouldHaveAppointmentsInOrder(descendingPatientIdentifiers);
    }

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Appointment creation")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-12 UI | Preserve entered form data after a double booking attempt")
    void preservesEnteredFormDataAfterDoubleBookingAttempt() {
        PatientResponse patient = SessionStorage.getPatient();
        TestEntityManager setup = new TestEntityManager(getRequestSpecification());

        AppointmentResponse firstAppointment = setup.createAppointment();
        SessionStorage.add(firstAppointment);

        String serviceName = new AppointmentServiceSteps(getRequestSpecification())
                .getFirstExistingService()
                .getName();
        String locationName = Config.getProperty("patient.locationName");

        LocalDateTime start = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(firstAppointment.getStartDateTime()),
                ZoneId.systemDefault()
        );

        loginAsAdminAtOutpatientClinic();

        new PatientChartPage(patient.getUuid())
                .open()
                .openAppointments()
                .addAppointment()
                .selectLocation(locationName)
                .selectService(serviceName)
                .setDateTime(start)
                .setDurationMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES)
                .enterNotes(TestMessages.APPOINTMENT_FORM_PRESERVATION_NOTE)
                .clickSave()
                .shouldShowPatientDoubleBookingMessage()
                .shouldBeOpened()
                .shouldHaveLocation(locationName)
                .shouldHaveService(serviceName)
                .shouldHaveDateTime(start)
                .shouldHaveDurationMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES)
                .shouldHaveNotes(TestMessages.APPOINTMENT_FORM_PRESERVATION_NOTE);
    }
}
