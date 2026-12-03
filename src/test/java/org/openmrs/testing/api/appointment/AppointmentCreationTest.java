
package org.openmrs.testing.api.appointment;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.*;
import org.openmrs.testing.api.models.appointment_response.AppointmentProviderResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.RequestsSpecs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.constants.AppointmentConstants.*;

public class AppointmentCreationTest extends BaseApiTest {


    @Test
    @DisplayName("C-01 Creating an appointment for an existing patient")
    public void createScheduledAppointmentForExistingPatientTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        String appointmentUuid = null;

        // Создание тестового пациента
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );


        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // Подготовка встречи и проверка отсутствия конфликтов
            CreateAppointmentRequest expected =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            expected.setStatus(STATUS_SCHEDULED);

            appointmentSteps.checkNoConflicts(expected);

            // Создание и получение сохранённой встречи
            AppointmentResponse created =
                    appointmentSteps.createAppointment(expected);

            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Проверка соответствия сохранённых данных запросу
            ModelAssertions.assertThatModels(expected, actual)
                    .match(softly);

            // Проверки, не покрываемые компаратором
            softly.assertThat(actual.getUuid())
                    .as("Appointment UUID")
                    .isEqualTo(appointmentUuid);

            softly.assertThat(actual.isVoided())
                    .as("Appointment must not be voided")
                    .isFalse();

            softly.assertThat(actual.getProviders())
                    .extracting(AppointmentProviderResponse::getUuid)
                    .as("Assigned provider UUID")
                    .contains(expected.getProviders().get(0).getUuid());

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
                    .extracting(AppointmentResponse::getUuid)
                    .as("Search results contain created appointment UUID")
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
                            .isEqualTo(STATUS_CANCELLED);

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


    @Test
    @DisplayName("C-02 Patient double booking warning")
    public void patientDoubleBookingTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        String firstAppointmentUuid = null;
        String secondAppointmentUuid = null;

        // Создание тестового пациента
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // Создание первой встречи
            CreateAppointmentRequest firstRequest =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            appointmentSteps.checkNoConflicts(firstRequest);

            AppointmentResponse firstAppointment =
                    appointmentSteps.createAppointment(firstRequest);

            firstAppointmentUuid = firstAppointment.getUuid();

            assertThat(firstAppointmentUuid)
                    .as("First appointment UUID")
                    .isNotBlank();

            // Подготовка второй встречи на то же время
            CreateAppointmentRequest secondRequest =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            secondRequest.setStartDateTime(firstRequest.getStartDateTime());
            secondRequest.setEndDateTime(firstRequest.getEndDateTime());

            // Проверка предупреждения о двойном бронировании
            Response conflictsResponse =
                    appointmentSteps.getAppointmentConflicts(secondRequest);

            List<String> conflictingAppointmentUuids = conflictsResponse
                    .jsonPath()
                    .getList(
                            CONFLICT_PATIENT_DOUBLE_BOOKING + ".uuid",
                            String.class
                    );

            assertThat(conflictingAppointmentUuids)
                    .as("Double booking warning contains first appointment UUID")
                    .contains(firstAppointmentUuid);

            // Создание второй встречи несмотря на предупреждение
            AppointmentResponse secondAppointment =
                    appointmentSteps.createAppointment(secondRequest);

            secondAppointmentUuid = secondAppointment.getUuid();

            assertThat(secondAppointmentUuid)
                    .as("Second appointment UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstAppointmentUuid);

            // Проверка сохранённой второй встречи
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(secondAppointmentUuid);

            secondRequest.setStatus(STATUS_SCHEDULED);

            ModelAssertions.assertThatModels(secondRequest, actual)
                    .match(softly);

            // Проверка идентичности сохранённой встречи
            softly.assertThat(actual.getUuid())
                    .as("Retrieved second appointment UUID")
                    .isEqualTo(secondAppointmentUuid);

            // Проверка, что обе встречи назначены на одно время
            softly.assertThat(actual.getStartDateTime())
                    .as("Second appointment start time")
                    .isEqualTo(firstAppointment.getStartDateTime());

            softly.assertThat(actual.getEndDateTime())
                    .as("Second appointment end time")
                    .isEqualTo(firstAppointment.getEndDateTime());

        } finally {
            try {
                // Отмена второй встречи
                if (secondAppointmentUuid != null && !secondAppointmentUuid.isBlank()) {
                    appointmentSteps.cancelAppointment(secondAppointmentUuid);
                }
            } finally {
                try {
                    // Отмена первой встречи
                    if (firstAppointmentUuid != null && !firstAppointmentUuid.isBlank()) {
                        appointmentSteps.cancelAppointment(firstAppointmentUuid);
                    }
                } finally {
                    // Архивация тестового пациента
                    patientSteps.deletePatient(
                            patient.getUuid(),
                            "C-02 API test cleanup"
                    );
                }
            }
        }
    }



    @Test
    @DisplayName("C-03 Concurrent appointment booking")
    public void concurrentAppointmentBookingTest() throws Exception {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        AtomicReference<String> firstAppointmentUuid = new AtomicReference<>();
        AtomicReference<String> secondAppointmentUuid = new AtomicReference<>();

        Set<String> appointmentUuidsToCleanup = ConcurrentHashMap.newKeySet();

        PatientResponse firstPatient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(firstPatient.getUuid())
                .as("First patient UUID")
                .isNotBlank();

        PatientResponse secondPatient = null;
        CreateAppointmentRequest firstRequest = null;

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // Создание второго пациента
            secondPatient = patientSteps.createPatient(
                    patientSteps.prepareNewPatient()
            );

            assertThat(secondPatient.getUuid())
                    .as("Second patient UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstPatient.getUuid());

            // Подготовка двух встреч на одно время
            firstRequest = appointmentSteps.prepareScheduledAppointment(
                    firstPatient.getUuid()
            );

            CreateAppointmentRequest secondRequest =
                    appointmentSteps.prepareScheduledAppointment(
                            secondPatient.getUuid()
                    );

            secondRequest.setStartDateTime(firstRequest.getStartDateTime());
            secondRequest.setEndDateTime(firstRequest.getEndDateTime());
            secondRequest.setServiceUuid(firstRequest.getServiceUuid());
            secondRequest.setLocationUuid(firstRequest.getLocationUuid());
            secondRequest.setProviders(firstRequest.getProviders());

            // Проверка отсутствия исходных конфликтов
            appointmentSteps.checkNoConflicts(firstRequest);
            appointmentSteps.checkNoConflicts(secondRequest);

            // Синхронизация начала двух запросов
            CyclicBarrier barrier = new CyclicBarrier(2);

            CreateAppointmentRequest finalFirstRequest = firstRequest;

            Callable<AppointmentResponse> firstTask = () -> {
                AppointmentSteps parallelSteps =
                        new AppointmentSteps(RequestsSpecs.authAdminSpec());

                barrier.await(15, TimeUnit.SECONDS);

                AppointmentResponse response =
                        parallelSteps.createAppointment(finalFirstRequest);

                firstAppointmentUuid.set(response.getUuid());
                appointmentUuidsToCleanup.add(response.getUuid());

                return response;
            };

            Callable<AppointmentResponse> secondTask = () -> {
                AppointmentSteps parallelSteps =
                        new AppointmentSteps(RequestsSpecs.authAdminSpec());

                barrier.await(15, TimeUnit.SECONDS);

                AppointmentResponse response =
                        parallelSteps.createAppointment(secondRequest);

                secondAppointmentUuid.set(response.getUuid());
                appointmentUuidsToCleanup.add(response.getUuid());

                return response;
            };

            // Параллельное создание встреч
            Future<AppointmentResponse> firstFuture =
                    executor.submit(firstTask);

            Future<AppointmentResponse> secondFuture =
                    executor.submit(secondTask);

            AppointmentResponse firstAppointment =
                    firstFuture.get(60, TimeUnit.SECONDS);

            AppointmentResponse secondAppointment =
                    secondFuture.get(60, TimeUnit.SECONDS);

            // Проверка уникальности созданных встреч
            assertThat(firstAppointmentUuid.get())
                    .as("First appointment UUID")
                    .isNotBlank();

            assertThat(secondAppointmentUuid.get())
                    .as("Second appointment UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstAppointmentUuid.get());

            // Получение обеих встреч через GET
            AppointmentResponse actualFirst =
                    appointmentSteps.getAppointment(firstAppointmentUuid.get());

            AppointmentResponse actualSecond =
                    appointmentSteps.getAppointment(secondAppointmentUuid.get());

            // Статус назначается сервером при создании
            firstRequest.setStatus(STATUS_SCHEDULED);
            secondRequest.setStatus(STATUS_SCHEDULED);

            // Проверка сохранённых данных обеих встреч
            ModelAssertions.assertThatModels(firstRequest, actualFirst)
                    .match(softly);

            ModelAssertions.assertThatModels(secondRequest, actualSecond)
                    .match(softly);

            // Проверка идентичности каждой созданной встречи
            softly.assertThat(actualFirst.getUuid())
                    .as("Retrieved first appointment UUID")
                    .isEqualTo(firstAppointmentUuid.get());

            softly.assertThat(actualSecond.getUuid())
                    .as("Retrieved second appointment UUID")
                    .isEqualTo(secondAppointmentUuid.get());

            // Проверка одинакового времени встреч
            softly.assertThat(actualFirst.getStartDateTime())
                    .as("Appointments start at the same time")
                    .isEqualTo(actualSecond.getStartDateTime());

            softly.assertThat(actualFirst.getEndDateTime())
                    .as("Appointments end at the same time")
                    .isEqualTo(actualSecond.getEndDateTime());

            // Поиск обеих встреч по пациентам
            LocalDate appointmentDate = OffsetDateTime
                    .parse(firstRequest.getStartDateTime())
                    .toLocalDate();

            String searchStartDate = appointmentDate.minusDays(1).toString();
            String searchEndDate = appointmentDate.plusDays(1).toString();

            AppointmentSearchRequest firstSearchRequest =
                    AppointmentSearchRequest.builder()
                            .patientUuid(firstPatient.getUuid())
                            .startDate(searchStartDate)
                            .endDate(searchEndDate)
                            .build();

            AppointmentSearchRequest secondSearchRequest =
                    AppointmentSearchRequest.builder()
                            .patientUuid(secondPatient.getUuid())
                            .startDate(searchStartDate)
                            .endDate(searchEndDate)
                            .build();

            List<AppointmentResponse> firstPatientAppointments =
                    appointmentSteps.searchAppointments(firstSearchRequest);

            List<AppointmentResponse> secondPatientAppointments =
                    appointmentSteps.searchAppointments(secondSearchRequest);

            // Проверка присутствия обеих встреч в поиске
            softly.assertThat(firstPatientAppointments)
                    .as("First patient search contains created appointment")
                    .extracting(AppointmentResponse::getUuid)
                    .contains(firstAppointmentUuid.get());

            softly.assertThat(secondPatientAppointments)
                    .as("Second patient search contains created appointment")
                    .extracting(AppointmentResponse::getUuid)
                    .contains(secondAppointmentUuid.get());

        } finally {
            // Ожидание завершения параллельных запросов
            executor.shutdown();

            boolean terminated = false;

            try {
                terminated = executor.awaitTermination(60, TimeUnit.SECONDS);

                if (!terminated) {
                    executor.shutdownNow();
                    terminated = executor.awaitTermination(15, TimeUnit.SECONDS);
                }

            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }

            try {
                // Повторный поиск встреч на случай потери ответа POST
                if (terminated && firstRequest != null) {

                    LocalDate appointmentDate = OffsetDateTime
                            .parse(firstRequest.getStartDateTime())
                            .toLocalDate();

                    String searchStartDate =
                            appointmentDate.minusDays(1).toString();

                    String searchEndDate =
                            appointmentDate.plusDays(1).toString();

                    List<String> patientUuids = new ArrayList<>();
                    patientUuids.add(firstPatient.getUuid());

                    if (secondPatient != null && secondPatient.getUuid() != null) {
                        patientUuids.add(secondPatient.getUuid());
                    }

                    for (String patientUuid : patientUuids) {
                        AppointmentSearchRequest searchRequest =
                                AppointmentSearchRequest.builder()
                                        .patientUuid(patientUuid)
                                        .startDate(searchStartDate)
                                        .endDate(searchEndDate)
                                        .build();

                        List<AppointmentResponse> foundAppointments =
                                appointmentSteps.searchAppointments(searchRequest);

                        for (AppointmentResponse appointment : foundAppointments) {
                            if (STATUS_SCHEDULED.equals(appointment.getStatus())
                                    && appointment.getUuid() != null) {
                                appointmentUuidsToCleanup.add(
                                        appointment.getUuid()
                                );
                            }
                        }
                    }
                }

            } finally {
                try {
                    // Отмена найденных и созданных встреч
                    for (String appointmentUuid : appointmentUuidsToCleanup) {
                        appointmentSteps.cancelAppointment(appointmentUuid);
                    }

                } finally {
                    try {
                        // Архивация второго пациента
                        if (secondPatient != null
                                && secondPatient.getUuid() != null) {
                            patientSteps.deletePatient(
                                    secondPatient.getUuid(),
                                    "C-03 API test cleanup"
                            );
                        }

                    } finally {
                        // Архивация первого пациента
                        patientSteps.deletePatient(
                                firstPatient.getUuid(),
                                "C-03 API test cleanup"
                        );
                    }
                }
            }
        }
    }



    @Test
    @DisplayName("C-04 Create appointment with past date")
    public void createAppointmentWithPastDateTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        String appointmentUuid = null;

        // Создание тестового пациента
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // Подготовка встречи на прошедшую дату
            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            OffsetDateTime pastStart = OffsetDateTime.now(ZoneOffset.UTC)
                    .minusDays(7)
                    .withHour(10)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            OffsetDateTime pastEnd =
                    pastStart.plusMinutes(DEFAULT_DURATION_MINUTES);

            request.setStartDateTime(pastStart.toString());
            request.setEndDateTime(pastEnd.toString());

            // Проверка, что дата встречи находится в прошлом
            assertThat(pastStart)
                    .as("Appointment start time must be in the past")
                    .isBefore(OffsetDateTime.now(ZoneOffset.UTC));

            // Создание встречи
            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            // Получение сохранённой встречи
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Статус назначается сервером при создании
            request.setStatus(STATUS_SCHEDULED);

            // Проверка сохранённых данных, включая прошедшую дату
            ModelAssertions.assertThatModels(request, actual)
                    .match(softly);

            // Проверка идентичности сохранённой встречи
            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(appointmentUuid);

        } finally {
            try {
                // Отмена созданной встречи
                if (appointmentUuid != null && !appointmentUuid.isBlank()) {
                    appointmentSteps.cancelAppointment(appointmentUuid);
                }
            } finally {
                // Архивация тестового пациента
                patientSteps.deletePatient(
                        patient.getUuid(),
                        "C-04 API test cleanup"
                );
            }
        }
    }



    @Test
    @DisplayName("C-05 Appointment service unavailable warning")
    public void appointmentServiceUnavailableTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);
        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

        String patientUuid = null;
        String serviceUuid = null;
        String appointmentUuid = null;

        try {
            // Создание тестового пациента
            PatientResponse patient = patientSteps.createPatient(
                    patientSteps.prepareNewPatient()
            );

            patientUuid = patient.getUuid();

            assertThat(patientUuid)
                    .as("Created patient UUID")
                    .isNotBlank();

            // Создание услуги с ограниченным расписанием
            serviceUuid = serviceSteps.createUnavailableService();

            assertThat(serviceUuid)
                    .as("Created appointment service UUID")
                    .isNotBlank();

            serviceSteps.verifyServiceAvailability(serviceUuid);

            // Подготовка встречи вне часов доступности услуги
            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patientUuid);

            request.setServiceUuid(serviceUuid);
            request.setComments("C-05 API autotest");

            // Услуга доступна по понедельникам с 09:00 до 12:00
            OffsetDateTime startDateTime = OffsetDateTime
                    .now(ZoneOffset.UTC)
                    .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                    .withHour(15)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            OffsetDateTime endDateTime =
                    startDateTime.plusMinutes(DEFAULT_DURATION_MINUTES);

            request.setStartDateTime(startDateTime.toString());
            request.setEndDateTime(endDateTime.toString());

            // Проверка предупреждения о недоступности услуги
            Response conflictsResponse =
                    appointmentSteps.getAppointmentConflicts(request);

            assertThat(conflictsResponse.statusCode())
                    .as("Service conflict check HTTP status")
                    .isEqualTo(200);

            List<String> conflictingServiceUuids = conflictsResponse
                    .jsonPath()
                    .getList(
                            CONFLICT_SERVICE_UNAVAILABLE + ".service.uuid",
                            String.class
                    );

            assertThat(conflictingServiceUuids)
                    .as("SERVICE_UNAVAILABLE contains test service UUID")
                    .contains(serviceUuid);

            // Создание встречи несмотря на предупреждение
            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            // Получение сохранённой встречи
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            // Статус назначается сервером при создании
            request.setStatus(STATUS_SCHEDULED);

            // Проверка сохранённых данных встречи
            ModelAssertions.assertThatModels(request, actual)
                    .match(softly);

            // Проверка идентичности сохранённой встречи
            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(appointmentUuid);

        } finally {
            // Очистка тестовых данных
            try {
                if (appointmentUuid != null && !appointmentUuid.isBlank()) {
                    appointmentSteps.cancelAppointment(appointmentUuid);
                }
            } finally {
                try {
                    if (patientUuid != null && !patientUuid.isBlank()) {
                        patientSteps.deletePatient(
                                patientUuid,
                                "C-05 API test cleanup"
                        );
                    }
                } finally {
                    if (serviceUuid != null && !serviceUuid.isBlank()) {
                        serviceSteps.deleteService(serviceUuid);
                    }
                }
            }
        }
    }


}
