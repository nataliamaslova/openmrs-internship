package org.openmrs.testing.api.appointment;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.RECURRENCE_TYPE_WEEK;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CANCELLED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;

import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_request.CreateRecurringAppointmentsRequest;
import org.openmrs.testing.api.models.appointment_request.RecurringPatternRequest;

import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringAppointmentResponse;
import org.openmrs.testing.api.models.appointment_response.RecurringPatternResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;

import org.junit.jupiter.api.function.Executable;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;

import java.time.DayOfWeek;
import java.time.OffsetDateTime;

import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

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
    @PatientSession
    @DisplayName("C-06 Reschedule an existing appointment")
    void rescheduleAppointmentTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить исходную встречу с данными, найденными на стенде.
        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-06 API autotest"
                );

        // createDateTime() возвращает завтра в 10:00 UTC.
        // Сдвиг ещё на 6 дней задаёт исходную встречу на следующую неделю.
        OffsetDateTime originalStart = entities.createDateTime()
                .plusDays(6)
                .toOffsetDateTime();

        request.setStartDateTime(originalStart.toString());
        request.setEndDateTime(
                originalStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
        );

        appointmentSteps.checkNoConflicts(request);

        // ШАГ 1: создать исходную встречу.
        // TestEntityManager запомнит её для очистки.
        AppointmentResponse created =
                entities.createAppointment(request);

        softly.assertThat(created.getUuid())
                .as("Created appointment UUID")
                .isNotBlank();

        String appointmentUuid = created.getUuid();

        // Получить исходное состояние до переноса.
        AppointmentResponse before =
                appointmentSteps.getAppointment(appointmentUuid);

        // ШАГ 2: перенести ту же встречу ещё на неделю вперёд.
        OffsetDateTime newStart = originalStart.plusWeeks(1);

        request.setUuid(appointmentUuid);
        request.setStartDateTime(newStart.toString());
        request.setEndDateTime(
                newStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
        );

        // ШАГ 3: убедиться, что новое время свободно.
        appointmentSteps.checkNoConflicts(request);

        // Обновление выполняется через тот же endpoint создания/обновления.
        AppointmentResponse updated =
                appointmentSteps.createAppointment(request);

        // ШАГ 4: прочитать встречу после переноса.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(appointmentUuid);

        // Проверить, что обновлена прежняя встреча, а не создана новая.
        softly.assertThat(updated.getUuid())
                .as("Updated appointment UUID")
                .isEqualTo(appointmentUuid);

        // Сверить сохранённые данные. UUID и статус ожидаются от сервера
        // и задаются для сравнения через overrides.
        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", appointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        // Это проверка именно переноса: новое время отличается от исходного.
        softly.assertThat(actual.getStartDateTime())
                .as("Appointment start time changed")
                .isNotEqualTo(before.getStartDateTime());

        // ПОСТШАГИ: entities.cleanup() отменит встречу;
        // PatientSessionExtension очистит пациента.
    }


    @Test
    @PatientSession
    @DisplayName("C-07 Cancel a scheduled appointment")
    void cancelScheduledAppointmentTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ: подготовить запланированную встречу
        // с данными, найденными на стенде.
        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-07 API autotest"
                );

        appointmentSteps.checkNoConflicts(request);

        // ШАГ 1: создать встречу и сохранить UUID для аварийной очистки.
        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c07AppointmentUuid = created.getUuid();

        softly.assertThat(c07AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        // ШАГ 2: убедиться, что перед отменой встреча запланирована.
        AppointmentResponse before =
                appointmentSteps.getAppointment(c07AppointmentUuid);

        ModelAssertions.assertThatModels(request, before)
                .withExpectedValues(Map.of(
                        "uuid", c07AppointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        // ШАГ 3: отменить встречу.
        AppointmentResponse cancellationResponse =
                appointmentSteps.cancelAppointment(c07AppointmentUuid);

        // Флаг не даст cleanupC07Appointment повторно отменить встречу.
        c07AppointmentCancelled = true;

        softly.assertThat(cancellationResponse.getStatus())
                .as("Status returned by cancellation")
                .isEqualTo(STATUS_CANCELLED);

        // ШАГ 4: получить встречу после отмены и проверить сохранённые данные.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(c07AppointmentUuid);

        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", c07AppointmentUuid,
                        "status", STATUS_CANCELLED
                ))
                .match(softly);

        softly.assertThat(actual.isVoided())
                .as("Cancelled appointment is not voided")
                .isFalse();

        // ПОСТШАГИ:
        // cleanupC07Appointment отменит встречу, если тест прервётся до отмены;
        // PatientSessionExtension очистит пациента.
    }

    @Test
    @PatientSession
    @DisplayName("C-08 Create seven weekly recurring appointments on Mondays")
    void createWeeklyRecurringAppointmentsTest() {
        PatientResponse patient = SessionStorage.getPatient();

        // ПРЕДШАГ 1: выбрать время первой встречи — понедельник в 10:00 UTC.
        // createDateTime() задаёт время 10:00; nextOrSame выбирает ближайший
        // понедельник, включая случай, когда завтра уже понедельник.
        OffsetDateTime firstStart = entities.createDateTime()
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
                .toOffsetDateTime();

        OffsetDateTime firstEnd =
                firstStart.plusMinutes(DEFAULT_DURATION_MINUTES);

        // Последняя, седьмая встреча будет через шесть недель после первой.
        OffsetDateTime lastStart = firstStart.plusWeeks(6);

        OffsetDateTime patternEnd = lastStart
                .withHour(23)
                .withMinute(59);

        // ПРЕДШАГ 2: подготовить первую встречу с данными, найденными на стенде.
        CreateAppointmentRequest appointmentRequest =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-08 API autotest"
                );

        appointmentRequest.setStartDateTime(firstStart.toString());
        appointmentRequest.setEndDateTime(firstEnd.toString());

        // ПРЕДШАГ 3: задать еженедельное повторение по понедельникам.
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

        // Сохранить UUID для очистки даже в случае последующей ошибки проверок.
        response.stream()
                .filter(Objects::nonNull)
                .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                .filter(Objects::nonNull)
                .map(AppointmentResponse::getUuid)
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(c08AppointmentUuids::add);

        // ШАГ 2: проверить количество созданных встреч и UUID.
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
        IntStream.range(0, appointments.size()).forEach(i -> {
            AppointmentResponse appointment = appointments.get(i);

            OffsetDateTime expectedStart = firstStart.plusWeeks(i);
            OffsetDateTime expectedEnd =
                    expectedStart.plusMinutes(DEFAULT_DURATION_MINUTES);

            Map<String, Object> expectedValues = Map.of(
                    "uuid", appointment.getUuid(),
                    "status", STATUS_SCHEDULED,
                    "startDateTime", expectedStart.toString(),
                    "endDateTime", expectedEnd.toString()
            );

            ModelAssertions.assertThatModels(appointmentRequest, appointment)
                    .as("Appointment #" + (i + 1) + " data")
                    .withExpectedValues(expectedValues)
                    .match(softly);

            softly.assertThat(appointment.isRecurring())
                    .as("Appointment #" + (i + 1) + " is recurring")
                    .isTrue();

            // ШАГ 4: проверить ту же встречу отдельным GET-запросом.
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointment.getUuid());

            ModelAssertions.assertThatModels(appointmentRequest, actual)
                    .as("Appointment #" + (i + 1) + " data after GET")
                    .withExpectedValues(expectedValues)
                    .match(softly);
        });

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
        // cleanupC08Appointments() отменит созданные встречи;
        // PatientSessionExtension очистит пациента.
    }

}
