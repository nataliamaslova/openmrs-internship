
package org.openmrs.testing.api.appointment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentTest extends BaseApiTest {

    @Test
    @DisplayName("C-01 Creating an appointment for an existing patient")
    public void createScheduledAppointmentForExistingPatientTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        String appointmentUuid = null;

        // 1. Создание пациента для тестового сценария
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // 2. Подготовка данных для записи на приём
            CreateAppointmentRequest expected =
                    appointmentSteps.prepareScheduledAppointment(
                            patient.getUuid()
                    );

            // 3. Проверка отсутствия конфликтов (204)
            appointmentSteps.checkNoConflicts(expected);

            // 4. Создание встречи (200)
            AppointmentResponse created =
                    appointmentSteps.createAppointment(expected);

            // Сохраняем UUID для последующей очистки
            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            // 5. Получение созданной встречи по UUID (200)
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(created.getUuid());

            // Проверка обязательных вложенных объектов
            assertThat(actual.getPatient())
                    .as("Appointment patient")
                    .isNotNull();

            assertThat(actual.getService())
                    .as("Appointment service")
                    .isNotNull();

            assertThat(actual.getLocation())
                    .as("Appointment location")
                    .isNotNull();

            assertThat(actual.getProviders())
                    .as("Assigned appointment providers")
                    .isNotEmpty();

            // 6. Проверка сохранённых данных
            softly.assertThat(actual.getUuid())
                    .as("Appointment UUID")
                    .isEqualTo(created.getUuid());

            softly.assertThat(actual.getStatus())
                    .as("Appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(actual.getAppointmentKind())
                    .as("Appointment kind")
                    .isEqualTo("Scheduled");

            softly.assertThat(actual.isVoided())
                    .as("Appointment is not voided")
                    .isFalse();

            softly.assertThat(actual.getPatient().getUuid())
                    .as("Patient UUID")
                    .isEqualTo(expected.getPatientUuid());

            softly.assertThat(actual.getService().getUuid())
                    .as("Service UUID")
                    .isEqualTo(expected.getServiceUuid());

            softly.assertThat(actual.getLocation().getUuid())
                    .as("Location UUID")
                    .isEqualTo(expected.getLocationUuid());

            softly.assertThat(
                            actual.getProviders().stream()
                                    .map(provider -> provider.getUuid())
                                    .filter(Objects::nonNull)
                                    .toList()
                    )
                    .as("Assigned provider UUID")
                    .contains(expected.getProviders().get(0).getUuid());

            // 7. Проверка времени встречи
            long expectedStart = OffsetDateTime
                    .parse(expected.getStartDateTime())
                    .toInstant()
                    .toEpochMilli();

            long expectedEnd = OffsetDateTime
                    .parse(expected.getEndDateTime())
                    .toInstant()
                    .toEpochMilli();

            softly.assertThat(actual.getStartDateTime())
                    .as("Appointment start date and time")
                    .isEqualTo(expectedStart);

            softly.assertThat(actual.getEndDateTime())
                    .as("Appointment end date and time")
                    .isEqualTo(expectedEnd);

            // Поиск созданной встречи по пациенту и диапазону дат
            LocalDate appointmentDate = OffsetDateTime
                    .parse(expected.getStartDateTime())
                    .toLocalDate();

            AppointmentSearchRequest searchRequest =
                    AppointmentSearchRequest.builder()
                            .patientUuid(patient.getUuid())
                            .startDate(appointmentDate.minusDays(1).toString())
                            .endDate(appointmentDate.plusDays(1).toString())
                            .build();

            List<AppointmentResponse> foundAppointments =
                    appointmentSteps.searchAppointments(searchRequest);

            softly.assertThat(foundAppointments)
                    .as("Search results contain created appointment UUID")
                    .extracting(AppointmentResponse::getUuid)
                    .contains(appointmentUuid);

        } finally {
            try {
                // Отмена созданной встречи
                if (appointmentUuid != null && !appointmentUuid.isBlank()) {

                    AppointmentResponse cancelled =
                            appointmentSteps.cancelAppointment(appointmentUuid);

                    assertThat(cancelled.getUuid())
                            .as("Cancelled appointment UUID")
                            .isEqualTo(appointmentUuid);

                    assertThat(cancelled.getStatus())
                            .as("Appointment status after cancellation")
                            .isEqualTo("Cancelled");

                    assertThat(cancelled.isVoided())
                            .as("Cancelled appointment is not voided")
                            .isFalse();
                }
            } finally {
                // Архивация тестового пациента
                patientSteps.deletePatient(
                        patient.getUuid(),
                        "C-01 API test cleanup"
                );
            }
        }
    }
}
