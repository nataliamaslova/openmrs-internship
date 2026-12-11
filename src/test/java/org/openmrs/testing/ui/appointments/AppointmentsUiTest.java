package org.openmrs.testing.ui.appointments;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.generators.RandomData;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.storage.SessionStorage;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.PatientChartPage;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentsUiTest extends BaseUiTest {

    @Test
    @PatientSession
    @DisplayName("C-01 UI Create appointment with default Scheduled status")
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
    @PatientSession
    @DisplayName("C-02 UI shows a warning and does not save a double booking")
    void showsConflictAndDoesNotSaveOverlappingAppointment() {
        var patient = SessionStorage.getPatient();
        var requestSpecification = getRequestSpecification();

        // ПРЕДШАГ: создать первую встречу через API.
        // Это исходное состояние для проверки UI.
        var setup = new TestEntityManager(requestSpecification);
        var firstAppointment = setup.createAppointment();
        SessionStorage.add(firstAppointment);

        var service = new AppointmentServiceSteps(requestSpecification)
                .getFirstExistingService();

        // Время берём из созданной встречи, чтобы UI попытался записать пациента
        // ровно на тот же интервал.
        var start = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(firstAppointment.getStartDateTime()),
                ZoneId.systemDefault()
        );

        loginAsAdminAtOutpatientClinic();

        // ШАГ 1: через UI попытаться создать пересекающуюся встречу.
        var appointmentForm = new PatientChartPage(patient.getUuid())
                .open()
                .openAppointments()
                .addAppointment()
                .selectLocation(Config.getProperty("patient.locationName"))
                .selectService(service.getName())
                .setDateTime(start)
                .setDurationMinutes(AppointmentConstants.DEFAULT_DURATION_MINUTES);

        appointmentForm.clickSave();

        // ШАГ 2: проверить сообщение о конфликте и что форма осталась открыта.
        appointmentForm
                .shouldShowPatientDoubleBookingMessage()
                .shouldBeOpened();

        // ШАГ 3: убедиться через API, что вторая встреча не сохранилась.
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

        // ПОСТШАГИ: PatientSessionExtension отменит встречу
        // и архивирует тестового пациента.
    }
}
