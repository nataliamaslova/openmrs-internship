package org.openmrs.testing.api.appointment;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.*;
import org.openmrs.testing.api.models.appointment_response.AppointmentProviderResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringPatternResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.junit.jupiter.api.function.Executable;

import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public class AppointmentManagementTest extends BaseApiTest {

    private String c07AppointmentUuid;
    private boolean c07AppointmentCancelled;
    private final Set<String> c08AppointmentUuids = new LinkedHashSet<>();

    @AfterEach
    void cleanupC07Appointment() {
        // Если тест завершился до успешной отмены, выполнить её здесь.
        if (c07AppointmentUuid != null
                && !c07AppointmentUuid.isBlank()
                && !c07AppointmentCancelled) {
            new AppointmentSteps(requestSpecification)
                    .cancelAppointment(c07AppointmentUuid);
        }
    }

    @AfterEach
    void cleanupC08Appointments() {
        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // assertAll выполнит отмену для каждого UUID,
        // даже если отмена одной встречи завершится ошибкой.
        assertAll(
                "C-08 cleanup",
                c08AppointmentUuids.stream()
                        .map(uuid -> (Executable)
                                () -> appointmentSteps.cancelAppointment(uuid))
                        .toList()
        );
    }

    @Test
    @DisplayName("C-06 Reschedule an existing appointment")
    void rescheduleAppointmentTest() {

        // ПРЕДШАГ 1: создать тестового пациента.
        PatientResponse patient = entities.createPatient();

        // ПРЕДШАГ 2: получить справочные данные встречи.
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ 3: подготовить исходную встречу.
        CreateAppointmentRequest request =
                appointmentSteps.prepareScheduledAppointment(
                        patient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-06 API autotest"
                );

        OffsetDateTime originalStart = OffsetDateTime.now(ZoneOffset.UTC)
                .plusWeeks(1)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        request.setStatus(STATUS_SCHEDULED);
        request.setStartDateTime(originalStart.toString());
        request.setEndDateTime(
                originalStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
        );

        appointmentSteps.checkNoConflicts(request);

        // ШАГ 1: создать исходную встречу.
        // TestEntityManager запомнит её UUID для очистки.
        AppointmentResponse created =
                entities.createAppointment(request);

        softly.assertThat(created.getUuid())
                .as("Created appointment UUID")
                .isNotBlank();

        String appointmentUuid = created.getUuid();

        // Получить исходное состояние до переноса.
        AppointmentResponse before =
                appointmentSteps.getAppointment(appointmentUuid);

        // ШАГ 2: перенести ту же встречу на неделю вперёд.
        OffsetDateTime newStart = originalStart.plusWeeks(1);

        request.setUuid(appointmentUuid);
        request.setStartDateTime(newStart.toString());
        request.setEndDateTime(
                newStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
        );

        // ШАГ 3: проверить, что новое время свободно.
        appointmentSteps.checkNoConflicts(request);

        // Обновление выполняется через тот же endpoint создания/обновления.
        AppointmentResponse updated =
                appointmentSteps.createAppointment(request);

        // ШАГ 4: прочитать встречу после переноса.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(appointmentUuid);

        // UUID должен остаться прежним — создавалась не новая встреча.
        softly.assertThat(updated.getUuid())
                .as("Updated appointment UUID")
                .isEqualTo(appointmentUuid);

        softly.assertThat(actual.getUuid())
                .as("Appointment UUID remains unchanged")
                .isEqualTo(before.getUuid());

        // Проверить сохранённые значения, в том числе новое время.
        ModelAssertions.assertThatModels(request, actual)
                .match(softly);

        softly.assertThat(actual.getStartDateTime())
                .as("Appointment start time changed")
                .isNotEqualTo(before.getStartDateTime());

        // Убедиться, что назначенные провайдеры не изменились.
        softly.assertThat(actual.getProviders())
                .as("Provider UUIDs remain unchanged")
                .extracting(AppointmentProviderResponse::getUuid)
                .containsExactlyInAnyOrderElementsOf(
                        before.getProviders().stream()
                                .map(AppointmentProviderResponse::getUuid)
                                .toList()
                );

        // ПОСТШАГИ выполняются автоматически:
        // entities.cleanup() отменяет встречу и архивирует пациента.
    }


    @Test
    @DisplayName("C-07 Cancel a scheduled appointment")
    void cancelScheduledAppointmentTest() {

        // ПРЕДШАГ 1: создать тестового пациента.
        // TestEntityManager запомнит его для автоматической архивации.
        PatientResponse patient = entities.createPatient();

        // ПРЕДШАГ 2: получить справочные данные встречи.
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ 3: подготовить запланированную встречу.
        CreateAppointmentRequest request =
                appointmentSteps.prepareScheduledAppointment(
                        patient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-07 API autotest"
                );

        // В этом сценарии статус Scheduled передаётся при создании.
        request.setStatus(STATUS_SCHEDULED);

        // Проверить отсутствие конфликтов перед созданием.
        appointmentSteps.checkNoConflicts(request);

        // ПРЕДШАГ 4: создать встречу и запомнить UUID для аварийной очистки.
        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c07AppointmentUuid = created.getUuid();

        softly.assertThat(c07AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        // Получить исходное состояние до отмены.
        AppointmentResponse before =
                appointmentSteps.getAppointment(c07AppointmentUuid);

        // Убедиться, что до отмены встреча действительно запланирована.
        ModelAssertions.assertThatModels(request, before)
                .match(softly);

        // ШАГ 1: отменить встречу.
        AppointmentResponse cancellationResponse =
                appointmentSteps.cancelAppointment(c07AppointmentUuid);

        // Установить флаг сразу после успешного ответа отмены.
        // @AfterEach не будет отменять эту встречу повторно.
        c07AppointmentCancelled = true;

        softly.assertThat(cancellationResponse.getStatus())
                .as("Status returned by cancellation")
                .isEqualTo(STATUS_CANCELLED);

        // ШАГ 2: прочитать встречу после отмены.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(c07AppointmentUuid);

        // ШАГ 3: проверить итоговый статус и состояние записи.
        softly.assertThat(actual.getStatus())
                .as("Appointment status after cancellation")
                .isEqualTo(STATUS_CANCELLED);

        softly.assertThat(actual.isVoided())
                .as("Cancelled appointment is not voided")
                .isFalse();

        // Убедиться, что отмена не изменила основные данные встречи.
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

        // Убедиться, что назначенные провайдеры не изменились.
        softly.assertThat(actual.getProviders())
                .as("Provider UUIDs remain unchanged")
                .extracting(AppointmentProviderResponse::getUuid)
                .containsExactlyInAnyOrderElementsOf(
                        before.getProviders().stream()
                                .map(AppointmentProviderResponse::getUuid)
                                .toList()
                );

        // ПОСТШАГИ:
        // @AfterEach выполнит отмену только при незавершённой очистке.
        // BaseApiTest архивирует пациента через entities.cleanup().
    }

    @Test
    @DisplayName("C-08 Create seven weekly recurring appointments on Mondays")
    void createWeeklyRecurringAppointmentsTest() {

        // ПРЕДШАГ 1: создать тестового пациента.
        // TestEntityManager запомнит его для архивации.
        PatientResponse patient = entities.createPatient();

        // ПРЕДШАГ 2: получить справочные данные.
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        // ПРЕДШАГ 3: выбрать время первой встречи — следующий понедельник, 10:00 UTC.
        OffsetDateTime firstStart = OffsetDateTime.now(ZoneOffset.UTC)
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        OffsetDateTime firstEnd =
                firstStart.plusMinutes(DEFAULT_DURATION_MINUTES);

        // Последняя, седьмая встреча будет через шесть недель после первой.
        OffsetDateTime lastStart = firstStart.plusWeeks(6);

        OffsetDateTime patternEnd = lastStart
                .withHour(23)
                .withMinute(59);

        // ПРЕДШАГ 4: подготовить данные первой встречи.
        CreateAppointmentRequest appointmentRequest =
                TestDataFactory.validAppointmentRequest(
                        patient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        KIND_SCHEDULED,
                        "",
                        firstStart,
                        firstEnd
                );

        appointmentRequest.setComments("C-08 API autotest");

        // Подготовить еженедельное правило: каждый понедельник,
        // от первой даты до конца дня последней, седьмой недели.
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

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ШАГ 1: создать серию встреч.
        List<RecurringAppointmentResponse> response =
                appointmentSteps.createRecurringAppointments(request);

        // Сразу сохранить UUID всех полученных встреч для постшага.
        response.stream()
                .filter(Objects::nonNull)
                .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                .filter(Objects::nonNull)
                .map(AppointmentResponse::getUuid)
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(c08AppointmentUuids::add);

        // ШАГ 2: проверить количество и уникальность встреч.
        softly.assertThat(response)
                .as("Exactly seven recurring appointments must be created")
                .hasSize(7);

        softly.assertThat(c08AppointmentUuids)
                .as("Every recurring appointment must have a unique UUID")
                .hasSize(response.size())
                .doesNotContainNull();

        List<AppointmentResponse> appointments = response.stream()
                .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                .sorted(Comparator.comparing(AppointmentResponse::getStartDateTime))
                .toList();

        // ШАГ 3: проверить каждую встречу и её сохранённые данные.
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
                    .as("Appointment #" + (i + 1) + " is recurring")
                    .isTrue();

            softly.assertThat(appointment.getPatient().getUuid())
                    .as("Appointment #" + (i + 1) + " patient UUID")
                    .isEqualTo(patient.getUuid());

            softly.assertThat(appointment.getService().getUuid())
                    .as("Appointment #" + (i + 1) + " service UUID")
                    .isEqualTo(serviceUuid);

            softly.assertThat(appointment.getLocation().getUuid())
                    .as("Appointment #" + (i + 1) + " location UUID")
                    .isEqualTo(locationUuid);

            softly.assertThat(appointment.getProviders())
                    .as("Appointment #" + (i + 1) + " provider UUIDs")
                    .extracting(AppointmentProviderResponse::getUuid)
                    .containsExactlyInAnyOrder(providerUuid);

            softly.assertThat(appointment.getComments())
                    .as("Appointment #" + (i + 1) + " comments")
                    .isEqualTo(appointmentRequest.getComments());

            // ШАГ 4: проверить встречу отдельным GET-запросом.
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

        // ШАГ 5: проверить правило повторения.
        for (RecurringAppointmentResponse item : response) {
            RecurringPatternResponse pattern = item.getRecurringPattern();

            softly.assertThat(pattern.getType())
                    .as("Recurrence type")
                    .isEqualTo(RECURRENCE_TYPE_WEEK);

            softly.assertThat(pattern.getPeriod())
                    .as("Recurrence period")
                    .isEqualTo(1);

            softly.assertThat(pattern.getDaysOfWeek())
                    .as("Recurrence day")
                    .containsExactly(DayOfWeek.MONDAY.name());

            softly.assertThat(pattern.getEndDate())
                    .as("Recurrence end date")
                    .isEqualTo(patternEnd.toInstant().toEpochMilli());
        }

        // ПОСТШАГИ:
        // cleanupC08Appointments() отменит встречи.
        // BaseApiTest архивирует пациента через entities.cleanup().
    }

}