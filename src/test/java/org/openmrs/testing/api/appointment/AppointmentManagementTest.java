package org.openmrs.testing.api.appointment;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.RECURRENCE_TYPE_WEEK;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CANCELLED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;

@Epic("Appointments")
@Feature("Appointment management")
@Tag("api")
public class AppointmentManagementTest extends BaseApiTest {

    private String c07AppointmentUuid;
    private boolean c07AppointmentCancelled;
    private final Set<String> c08AppointmentUuids = new LinkedHashSet<>();

    @AfterEach
    void cleanupC07Appointment() {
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

        assertAll(
                "C-08 cleanup",
                c08AppointmentUuids.stream()
                        .map(uuid -> (Executable)
                                () -> appointmentSteps.cancelAppointment(uuid))
                        .toList()
        );
    }

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-06 API | Reschedule an existing appointment")
    void rescheduleAppointmentTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-06 API autotest"
                );

        OffsetDateTime originalStart = entities.createDateTime()
                .plusDays(6)
                .toOffsetDateTime();

        request.setStartDateTime(originalStart.toString());
        request.setEndDateTime(
                originalStart.plusMinutes(DEFAULT_DURATION_MINUTES).toString()
        );

        appointmentSteps.checkNoConflicts(request);

        AppointmentResponse created =
                entities.createAppointment(request);

        softly.assertThat(created.getUuid())
                .as("Created appointment UUID")
                .isNotBlank();

        String appointmentUuid = created.getUuid();

        AppointmentResponse before =
                appointmentSteps.getAppointment(appointmentUuid);

        OffsetDateTime newStart = originalStart.plusWeeks(1);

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

        softly.assertThat(updated.getUuid())
                .as("Updated appointment UUID")
                .isEqualTo(appointmentUuid);

        ModelAssertions.assertThatModels(request, actual)
                .withExpectedValues(Map.of(
                        "uuid", appointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        softly.assertThat(actual.getStartDateTime())
                .as("Appointment start time changed")
                .isNotEqualTo(before.getStartDateTime());
    }


    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-07 API | Cancel a scheduled appointment")
    void cancelScheduledAppointmentTest() {
        PatientResponse patient = SessionStorage.getPatient();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        CreateAppointmentRequest request =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-07 API autotest"
                );

        appointmentSteps.checkNoConflicts(request);

        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c07AppointmentUuid = created.getUuid();

        softly.assertThat(c07AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        AppointmentResponse before =
                appointmentSteps.getAppointment(c07AppointmentUuid);

        ModelAssertions.assertThatModels(request, before)
                .withExpectedValues(Map.of(
                        "uuid", c07AppointmentUuid,
                        "status", STATUS_SCHEDULED
                ))
                .match(softly);

        AppointmentResponse cancellationResponse =
                appointmentSteps.cancelAppointment(c07AppointmentUuid);

        c07AppointmentCancelled = true;

        softly.assertThat(cancellationResponse.getStatus())
                .as("Status returned by cancellation")
                .isEqualTo(STATUS_CANCELLED);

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
    }

    @Test
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.NORMAL)
    @PatientSession
    @DisplayName("C-08 API | Create seven weekly recurring appointments on Mondays")
    void createWeeklyRecurringAppointmentsTest() {
        PatientResponse patient = SessionStorage.getPatient();

        OffsetDateTime firstStart = entities.createDateTime()
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
                .toOffsetDateTime();

        OffsetDateTime firstEnd =
                firstStart.plusMinutes(DEFAULT_DURATION_MINUTES);

        OffsetDateTime lastStart = firstStart.plusWeeks(6);

        OffsetDateTime patternEnd = lastStart
                .withHour(23)
                .withMinute(59);

        CreateAppointmentRequest appointmentRequest =
                entities.prepareScheduledAppointmentRequest(
                        patient.getUuid(),
                        "C-08 API autotest"
                );

        appointmentRequest.setStartDateTime(firstStart.toString());
        appointmentRequest.setEndDateTime(firstEnd.toString());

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

        List<RecurringAppointmentResponse> response =
                appointmentSteps.createRecurringAppointments(request);

        response.stream()
                .filter(Objects::nonNull)
                .map(RecurringAppointmentResponse::getAppointmentDefaultResponse)
                .filter(Objects::nonNull)
                .map(AppointmentResponse::getUuid)
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .forEach(c08AppointmentUuids::add);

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

            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointment.getUuid());

            ModelAssertions.assertThatModels(appointmentRequest, actual)
                    .as("Appointment #" + (i + 1) + " data after GET")
                    .withExpectedValues(expectedValues)
                    .match(softly);
        });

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
    }
}
