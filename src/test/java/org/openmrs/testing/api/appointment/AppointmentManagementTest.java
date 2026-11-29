package org.openmrs.testing.api.appointment;

import static org.openmrs.testing.api.constants.AppointmentConstants.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.*;
import org.openmrs.testing.api.models.appointment_response.AppointmentProviderResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringPatternResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public class AppointmentManagementTest extends BaseApiTest {



    @Test
    @DisplayName("C-06 Reschedule an existing appointment")
    void rescheduleAppointmentTest() {

        TestDataFactory testDataFactory =
                new TestDataFactory(requestSpecification);
        PatientSteps patientSteps =
                new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        String patientUuid = null;
        String appointmentUuid = null;

        try {
            // Создание пациента и исходной встречи
            PatientResponse patient = testDataFactory.createPatient();
            patientUuid = patient.getUuid();

            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patientUuid);

            OffsetDateTime originalStart = OffsetDateTime.now(ZoneOffset.UTC)
                    .plusDays(7)
                    .withHour(10)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            request.setStatus(STATUS_SCHEDULED);
            request.setComments("C-06 API autotest");
            request.setStartDateTime(originalStart.toString());
            request.setEndDateTime(
                    originalStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
            );

            appointmentSteps.checkNoConflicts(request);

            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            AppointmentResponse before =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Перенос существующей встречи на семь дней
            OffsetDateTime newStart = originalStart.plusDays(7);

            request.setUuid(appointmentUuid);
            request.setStartDateTime(newStart.toString());
            request.setEndDateTime(
                    newStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
            );

            appointmentSteps.checkNoConflicts(request);

            AppointmentResponse updated =
                    appointmentSteps.createAppointment(request);

            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Проверка, что обновлена существующая встреча
            softly.assertThat(updated.getUuid())
                    .as("Updated appointment UUID")
                    .isEqualTo(appointmentUuid);

            softly.assertThat(actual.getUuid())
                    .as("Appointment UUID must remain unchanged")
                    .isEqualTo(before.getUuid());

            // Проверка сохранённых данных, включая точное новое время
            ModelAssertions.assertThatModels(request, actual)
                    .match(softly);

            // Проверка фактического изменения времени начала
            softly.assertThat(actual.getStartDateTime())
                    .as("Appointment start date must change")
                    .isNotEqualTo(before.getStartDateTime());

            // Проверка неизменности назначенных провайдеров
            softly.assertThat(actual.getProviders())
                    .extracting(AppointmentProviderResponse::getUuid)
                    .as("Provider UUIDs must remain unchanged")
                    .containsExactlyInAnyOrderElementsOf(
                            before.getProviders().stream()
                                    .map(AppointmentProviderResponse::getUuid)
                                    .toList()
                    );

        } finally {
            // Отмена встречи и архивация пациента
            try {
                if (appointmentUuid != null) {
                    appointmentSteps.cancelAppointment(appointmentUuid);
                }
            } finally {
                if (patientUuid != null) {
                    patientSteps.deletePatient(
                            patientUuid,
                            "C-06 API test cleanup"
                    );
                }
            }
        }
    }


    @Test
    @DisplayName("C-07 Cancel a scheduled appointment")
    void cancelScheduledAppointmentTest() {

        TestDataFactory testDataFactory =
                new TestDataFactory(requestSpecification);
        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        String appointmentUuid = null;
        boolean cancelled = false;

        try {
            // Создание пациента и запланированной встречи
            PatientResponse patient = testDataFactory.createPatient();

            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            request.setStatus(STATUS_SCHEDULED);
            request.setComments("C-07 API autotest");

            appointmentSteps.checkNoConflicts(request);

            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            // Проверка исходного состояния встречи
            AppointmentResponse before =
                    appointmentSteps.getAppointment(appointmentUuid);

            ModelAssertions.assertThatModels(request, before)
                    .match(softly);

            // Отмена запланированной встречи
            appointmentSteps.cancelAppointment(appointmentUuid);
            cancelled = true;

            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Проверка изменения статуса
            softly.assertThat(actual.getStatus())
                    .as("Appointment status after cancellation")
                    .isEqualTo(STATUS_CANCELLED);

            softly.assertThat(actual.isVoided())
                    .as("Cancelled appointment must not be voided")
                    .isFalse();

            // Проверка неизменности основных данных встречи
            softly.assertThat(actual)
                    .usingRecursiveComparison()
                    .comparingOnlyFields(
                            "uuid",
                            "patient.uuid",
                            "service.uuid",
                            "location.uuid",
                            "startDateTime",
                            "endDateTime",
                            "appointmentKind",
                            "comments"
                    )
                    .isEqualTo(before);

            // Проверка неизменности назначенных провайдеров
            softly.assertThat(actual.getProviders())
                    .extracting(AppointmentProviderResponse::getUuid)
                    .as("Provider UUIDs must remain unchanged")
                    .containsExactlyInAnyOrderElementsOf(
                            before.getProviders().stream()
                                    .map(AppointmentProviderResponse::getUuid)
                                    .toList()
                    );

        } finally {
            // Если отмена не завершилась успешно, повторяем попытку
            if (appointmentUuid != null && !cancelled) {
                appointmentSteps.cancelAppointment(appointmentUuid);
            }
        }
    }


    @Test
    @DisplayName("C-08 Create seven weekly recurring appointments on Mondays")
    void createWeeklyRecurringAppointmentsTest() {

        TestDataFactory testDataFactory =
                new TestDataFactory(requestSpecification);
        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        List<String> appointmentUuids = new ArrayList<>();

        try {
            // Создание тестового пациента
            PatientResponse patient = testDataFactory.createPatient();

            // Дата первой встречи — следующий понедельник
            OffsetDateTime firstStart = OffsetDateTime.now(ZoneOffset.UTC)
                    .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                    .withHour(10)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            OffsetDateTime firstEnd =
                    firstStart.plusMinutes(DEFAULT_DURATION_MINUTES);

            // Правило повторения заканчивается в последний понедельник
            OffsetDateTime lastStart = firstStart.plusWeeks(6);

            OffsetDateTime patternEnd = lastStart
                    .withHour(23)
                    .withMinute(59);

            // Подготовка исходной встречи
            CreateAppointmentRequest appointmentRequest =
                    TestDataFactory.validAppointmentRequest(
                            patient.getUuid(),
                            "4ec5c4fe-cfe0-48ff-9e4d-2f201078feae",
                            "44c3efb0-2583-4c80-a79e-1f756a03c0a1",
                            "705f5791-07a7-44b8-932f-a81f3526fc98",
                            KIND_SCHEDULED,
                            "",
                            firstStart,
                            firstEnd
                    );

            appointmentRequest.setComments("C-08 API autotest");

            // Настройка еженедельного повторения
            RecurringPatternRequest recurringPattern =
                    RecurringPatternRequest.builder()
                            .type(RECURRENCE_TYPE_WEEK)
                            .period(1)
                            .daysOfWeek(List.of(DayOfWeek.MONDAY.name()))
                            .endDate(patternEnd.toString())
                            .build();

            CreateRecurringAppointmentsRequest request =
                    CreateRecurringAppointmentsRequest.builder()
                            .appointmentRequest(appointmentRequest)
                            .recurringPattern(recurringPattern)
                            .build();

            // Создание серии встреч
            List<RecurringAppointmentResponse> response =
                    appointmentSteps.createRecurringAppointments(request);

            // Сохранение UUID для очистки
            for (RecurringAppointmentResponse item : response) {
                AppointmentResponse appointment =
                        item.getAppointmentDefaultResponse();

                if (appointment != null && appointment.getUuid() != null) {
                    appointmentUuids.add(appointment.getUuid());
                }
            }

            // Проверка количества и уникальности встреч
            softly.assertThat(response)
                    .as("Exactly seven recurring appointments must be created")
                    .hasSize(7);

            softly.assertThat(appointmentUuids)
                    .as("Every recurring appointment must have a unique UUID")
                    .hasSize(response.size())
                    .doesNotContainNull()
                    .doesNotHaveDuplicates();

            // Сортировка встреч по дате начала
            List<AppointmentResponse> appointments = response.stream()
                    .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                    .sorted(Comparator.comparing(AppointmentResponse::getStartDateTime))
                    .toList();

            // Проверка каждой встречи в серии
            for (int i = 0; i < appointments.size(); i++) {

                AppointmentResponse appointment = appointments.get(i);

                OffsetDateTime expectedStart = firstStart.plusWeeks(i);
                OffsetDateTime expectedEnd =
                        expectedStart.plusMinutes(DEFAULT_DURATION_MINUTES);

                softly.assertThat(appointment.getStartDateTime())
                        .as("Appointment #" + (i + 1) + " start date")
                        .isEqualTo(expectedStart.toInstant().toEpochMilli());

                softly.assertThat(appointment.getEndDateTime())
                        .as("Appointment #" + (i + 1) + " end date")
                        .isEqualTo(expectedEnd.toInstant().toEpochMilli());

                softly.assertThat(appointment.getStatus())
                        .as("Appointment #" + (i + 1) + " status")
                        .isEqualTo(STATUS_SCHEDULED);

                softly.assertThat(appointment.isRecurring())
                        .as("Appointment #" + (i + 1) + " must be recurring")
                        .isTrue();

                // Проверка связанных сущностей
                softly.assertThat(appointment.getPatient().getUuid())
                        .as("Appointment #" + (i + 1) + " patient UUID")
                        .isEqualTo(patient.getUuid());

                softly.assertThat(appointment.getService().getUuid())
                        .as("Appointment #" + (i + 1) + " service UUID")
                        .isEqualTo(appointmentRequest.getServiceUuid());

                softly.assertThat(appointment.getLocation().getUuid())
                        .as("Appointment #" + (i + 1) + " location UUID")
                        .isEqualTo(appointmentRequest.getLocationUuid());

                softly.assertThat(appointment.getProviders())
                        .extracting(AppointmentProviderResponse::getUuid)
                        .as("Appointment #" + (i + 1) + " provider UUIDs")
                        .containsExactlyInAnyOrderElementsOf(
                                appointmentRequest.getProviders().stream()
                                        .map(AppointmentProviderRequest::getUuid)
                                        .toList()
                        );

                softly.assertThat(appointment.getComments())
                        .as("Appointment #" + (i + 1) + " comments")
                        .isEqualTo(appointmentRequest.getComments());

                // Проверка сохранённой встречи через отдельный GET
                AppointmentResponse actual =
                        appointmentSteps.getAppointment(appointment.getUuid());

                softly.assertThat(actual)
                        .as("Appointment #" + (i + 1) + " data after GET")
                        .usingRecursiveComparison()
                        .comparingOnlyFields(
                                "uuid",
                                "startDateTime",
                                "endDateTime",
                                "status",
                                "recurring"
                        )
                        .isEqualTo(appointment);
            }

            // Проверка правила повторения
            for (RecurringAppointmentResponse item : response) {

                RecurringPatternResponse pattern =
                        item.getRecurringPattern();

                softly.assertThat(pattern.getType())
                        .as("Recurrence type")
                        .isEqualTo(RECURRENCE_TYPE_WEEK);

                softly.assertThat(pattern.getPeriod())
                        .as("Recurrence period")
                        .isEqualTo(1);

                softly.assertThat(pattern.getDaysOfWeek())
                        .as("Recurrence days of week")
                        .containsExactly(DayOfWeek.MONDAY.name());

                softly.assertThat(pattern.getEndDate())
                        .as("Recurrence end date")
                        .isEqualTo(patternEnd.toInstant().toEpochMilli());
            }

        } finally {
            // Отмена всех созданных встреч
            for (String appointmentUuid : appointmentUuids) {
                appointmentSteps.cancelAppointment(appointmentUuid);
            }
        }
    }

}