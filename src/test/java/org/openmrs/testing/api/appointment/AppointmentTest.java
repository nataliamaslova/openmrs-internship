
package org.openmrs.testing.api.appointment;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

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

    @Test
    @DisplayName("C-02 Patient double booking warning")
    public void patientDoubleBookingTest() {

        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        String firstAppointmentUuid = null;
        String secondAppointmentUuid = null;

        // 1. Создание тестового пациента
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // 2. Подготовка и создание первой записи на приём
            CreateAppointmentRequest firstRequest =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            appointmentSteps.checkNoConflicts(firstRequest);

            AppointmentResponse firstAppointment =
                    appointmentSteps.createAppointment(firstRequest);

            firstAppointmentUuid = firstAppointment.getUuid();

            assertThat(firstAppointmentUuid)
                    .as("First appointment UUID")
                    .isNotBlank();

            assertThat(firstAppointment.getStatus())
                    .as("First appointment status")
                    .isEqualTo("Scheduled");

            // 3. Подготовка второй записи на то же время
            CreateAppointmentRequest secondRequest =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            secondRequest.setStartDateTime(firstRequest.getStartDateTime());
            secondRequest.setEndDateTime(firstRequest.getEndDateTime());

            // 4. Проверка предупреждения о двойном бронировании
            Response conflictsResponse =
                    appointmentSteps.getAppointmentConflicts(secondRequest);

            List<String> conflictingAppointmentUuids = conflictsResponse
                    .jsonPath()
                    .getList("PATIENT_DOUBLE_BOOKING.uuid", String.class);

            assertThat(conflictingAppointmentUuids)
                    .as("Double booking warning contains first appointment UUID")
                    .contains(firstAppointmentUuid);

            // 5. Создание второй записи, несмотря на предупреждение
            AppointmentResponse secondAppointment =
                    appointmentSteps.createAppointment(secondRequest);

            secondAppointmentUuid = secondAppointment.getUuid();

            assertThat(secondAppointmentUuid)
                    .as("Second appointment UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstAppointmentUuid);

            softly.assertThat(secondAppointment.getStatus())
                    .as("Second appointment status")
                    .isEqualTo("Scheduled");

            // 6. Проверка сохранения второй записи через GET
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(secondAppointmentUuid);

            assertThat(actual)
                    .as("Retrieved second appointment")
                    .isNotNull();

            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(secondAppointmentUuid);

            softly.assertThat(actual.getPatient().getUuid())
                    .as("Second appointment patient UUID")
                    .isEqualTo(patient.getUuid());

            softly.assertThat(actual.getStatus())
                    .as("Saved second appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(actual.getStartDateTime())
                    .as("Second appointment start time")
                    .isEqualTo(firstAppointment.getStartDateTime());

            softly.assertThat(actual.getEndDateTime())
                    .as("Second appointment end time")
                    .isEqualTo(firstAppointment.getEndDateTime());

        } finally {
            try {
                // Отмена второй записи, если она была создана
                if (secondAppointmentUuid != null && !secondAppointmentUuid.isBlank()) {
                    appointmentSteps.cancelAppointment(secondAppointmentUuid);
                }
            } finally {
                try {
                    // Отмена первой записи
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
            // 1. Создание второго пациента
            secondPatient = patientSteps.createPatient(
                    patientSteps.prepareNewPatient()
            );

            assertThat(secondPatient.getUuid())
                    .as("Second patient UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstPatient.getUuid());

            // 2. Подготовка первой записи
            firstRequest = appointmentSteps.prepareScheduledAppointment(
                    firstPatient.getUuid()
            );

            // 3. Подготовка второй записи на то же время
            CreateAppointmentRequest secondRequest =
                    appointmentSteps.prepareScheduledAppointment(
                            secondPatient.getUuid()
                    );

            secondRequest.setStartDateTime(firstRequest.getStartDateTime());
            secondRequest.setEndDateTime(firstRequest.getEndDateTime());
            secondRequest.setServiceUuid(firstRequest.getServiceUuid());
            secondRequest.setLocationUuid(firstRequest.getLocationUuid());
            secondRequest.setProviders(firstRequest.getProviders());

            // 4. Проверка отсутствия исходных конфликтов
            appointmentSteps.checkNoConflicts(firstRequest);
            appointmentSteps.checkNoConflicts(secondRequest);

            // 5. Подготовка одновременного старта запросов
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

            // 6. Параллельное создание записей
            Future<AppointmentResponse> firstFuture =
                    executor.submit(firstTask);

            Future<AppointmentResponse> secondFuture =
                    executor.submit(secondTask);

            AppointmentResponse firstAppointment =
                    firstFuture.get(60, TimeUnit.SECONDS);

            AppointmentResponse secondAppointment =
                    secondFuture.get(60, TimeUnit.SECONDS);

            // 7. Проверка UUID созданных записей
            assertThat(firstAppointmentUuid.get())
                    .as("First appointment UUID")
                    .isNotBlank();

            assertThat(secondAppointmentUuid.get())
                    .as("Second appointment UUID")
                    .isNotBlank()
                    .isNotEqualTo(firstAppointmentUuid.get());

            softly.assertThat(firstAppointment.getStatus())
                    .as("First appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(secondAppointment.getStatus())
                    .as("Second appointment status")
                    .isEqualTo("Scheduled");

            // 8. Проверка сохранения через GET
            AppointmentResponse actualFirst =
                    appointmentSteps.getAppointment(firstAppointmentUuid.get());

            AppointmentResponse actualSecond =
                    appointmentSteps.getAppointment(secondAppointmentUuid.get());

            assertThat(actualFirst)
                    .as("Retrieved first appointment")
                    .isNotNull();

            assertThat(actualSecond)
                    .as("Retrieved second appointment")
                    .isNotNull();

            softly.assertThat(actualFirst.getUuid())
                    .as("Retrieved first appointment UUID")
                    .isEqualTo(firstAppointmentUuid.get());

            softly.assertThat(actualSecond.getUuid())
                    .as("Retrieved second appointment UUID")
                    .isEqualTo(secondAppointmentUuid.get());

            softly.assertThat(actualFirst.getPatient().getUuid())
                    .as("First appointment patient UUID")
                    .isEqualTo(firstPatient.getUuid());

            softly.assertThat(actualSecond.getPatient().getUuid())
                    .as("Second appointment patient UUID")
                    .isEqualTo(secondPatient.getUuid());

            softly.assertThat(actualFirst.getStatus())
                    .as("Saved first appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(actualSecond.getStatus())
                    .as("Saved second appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(actualFirst.getStartDateTime())
                    .as("Appointments start at the same time")
                    .isEqualTo(actualSecond.getStartDateTime());

            softly.assertThat(actualFirst.getEndDateTime())
                    .as("Appointments end at the same time")
                    .isEqualTo(actualSecond.getEndDateTime());

            // 9. Поиск записей в расписании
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

            // 10. Проверка присутствия обеих записей в поиске
            softly.assertThat(firstPatientAppointments)
                    .as("First patient search contains created appointment")
                    .extracting(AppointmentResponse::getUuid)
                    .contains(firstAppointmentUuid.get());

            softly.assertThat(secondPatientAppointments)
                    .as("Second patient search contains created appointment")
                    .extracting(AppointmentResponse::getUuid)
                    .contains(secondAppointmentUuid.get());

        } finally {
            // 11. Ожидаем завершения параллельных запросов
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
                // 12. Повторно ищем записи на случай потери ответа POST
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
                            if ("Scheduled".equals(appointment.getStatus())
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
                    // 13. Отмена найденных и созданных записей
                    for (String appointmentUuid : appointmentUuidsToCleanup) {
                        appointmentSteps.cancelAppointment(appointmentUuid);
                    }

                } finally {
                    try {
                        // 14. Архивация второго пациента
                        if (secondPatient != null
                                && secondPatient.getUuid() != null) {
                            patientSteps.deletePatient(
                                    secondPatient.getUuid(),
                                    "C-03 API test cleanup"
                            );
                        }

                    } finally {
                        // 15. Архивация первого пациента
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

        // 1. Создание тестового пациента
        PatientResponse patient = patientSteps.createPatient(
                patientSteps.prepareNewPatient()
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        try {
            // 2. Подготовка записи на приём
            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patient.getUuid());

            // Устанавливаем дату на семь дней раньше текущей
            OffsetDateTime pastStart = OffsetDateTime.now(ZoneOffset.UTC)
                    .minusDays(7)
                    .withHour(10)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            OffsetDateTime pastEnd = pastStart.plusMinutes(20);

            request.setStartDateTime(pastStart.toString());
            request.setEndDateTime(pastEnd.toString());

            // 3. Проверка, что время приёма находится в прошлом
            assertThat(pastStart)
                    .as("Appointment start time is in the past")
                    .isBefore(OffsetDateTime.now(ZoneOffset.UTC));

            // 4. Создание Appointment на прошедшую дату
            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            softly.assertThat(created.getStatus())
                    .as("Created appointment status")
                    .isEqualTo("Scheduled");

            // 5. Получение сохранённой записи через GET
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            assertThat(actual)
                    .as("Retrieved appointment")
                    .isNotNull();

            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(appointmentUuid);

            softly.assertThat(actual.getPatient().getUuid())
                    .as("Appointment patient UUID")
                    .isEqualTo(patient.getUuid());

            softly.assertThat(actual.getStatus())
                    .as("Saved appointment status")
                    .isEqualTo("Scheduled");

            // 6. Проверка сохранённых даты и времени
            softly.assertThat(actual.getStartDateTime())
                    .as("Saved appointment start time")
                    .isEqualTo(pastStart.toInstant().toEpochMilli());

            softly.assertThat(actual.getEndDateTime())
                    .as("Saved appointment end time")
                    .isEqualTo(pastEnd.toInstant().toEpochMilli());

        } finally {
            try {
                // 7. Отмена созданной записи
                if (appointmentUuid != null && !appointmentUuid.isBlank()) {
                    appointmentSteps.cancelAppointment(appointmentUuid);
                }
            } finally {
                // 8. Архивация тестового пациента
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
            // 1. Создаём пациента
            PatientResponse patient = patientSteps.createPatient(
                    patientSteps.prepareNewPatient()
            );

            patientUuid = patient.getUuid();

            assertThat(patientUuid)
                    .as("Created patient UUID")
                    .isNotBlank();

            // 2. Создаём услугу и сохраняем UUID для очистки
            serviceUuid = serviceSteps.createUnavailableService();

            assertThat(serviceUuid)
                    .as("Created appointment service UUID")
                    .isNotBlank();

            // 3. Проверяем сохранённое расписание
            serviceSteps.verifyServiceAvailability(serviceUuid);

            // 4. Подготавливаем Appointment
            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(patientUuid);

            request.setServiceUuid(serviceUuid);
            request.setComments("C-05 API autotest");

            // Выбираем следующий понедельник в 15:00 UTC
            // Услуга доступна только с 09:00 до 12:00
            OffsetDateTime startDateTime = OffsetDateTime
                    .now(ZoneOffset.UTC)
                    .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                    .withHour(15)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            OffsetDateTime endDateTime = startDateTime.plusMinutes(20);

            request.setStartDateTime(startDateTime.toString());
            request.setEndDateTime(endDateTime.toString());

            // 5. Проверяем предупреждение о недоступности услуги
            Response conflictsResponse =
                    appointmentSteps.getAppointmentConflicts(request);

            assertThat(conflictsResponse.statusCode())
                    .as("Service conflict check HTTP status")
                    .isEqualTo(200);

            List<String> conflictingServiceUuids = conflictsResponse
                    .jsonPath()
                    .getList("SERVICE_UNAVAILABLE.service.uuid", String.class);

            assertThat(conflictingServiceUuids)
                    .as("SERVICE_UNAVAILABLE contains test service UUID")
                    .contains(serviceUuid);

            // 6. Создаём Appointment несмотря на предупреждение
            AppointmentResponse created =
                    appointmentSteps.createAppointment(request);

            appointmentUuid = created.getUuid();

            assertThat(appointmentUuid)
                    .as("Created appointment UUID")
                    .isNotBlank();

            softly.assertThat(created.getStatus())
                    .as("Created appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(created.getService().getUuid())
                    .as("Created appointment service UUID")
                    .isEqualTo(serviceUuid);

            // 7. Получаем Appointment через GET
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(appointmentUuid);

            assertThat(actual)
                    .as("Retrieved appointment")
                    .isNotNull();

            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(appointmentUuid);

            softly.assertThat(actual.getPatient().getUuid())
                    .as("Appointment patient UUID")
                    .isEqualTo(patientUuid);

            softly.assertThat(actual.getService().getUuid())
                    .as("Appointment service UUID")
                    .isEqualTo(serviceUuid);

            softly.assertThat(actual.getStatus())
                    .as("Saved appointment status")
                    .isEqualTo("Scheduled");

            softly.assertThat(actual.getStartDateTime())
                    .as("Saved appointment start time")
                    .isEqualTo(startDateTime.toInstant().toEpochMilli());

            softly.assertThat(actual.getEndDateTime())
                    .as("Saved appointment end time")
                    .isEqualTo(endDateTime.toInstant().toEpochMilli());

        } finally {

            // 8. Очищаем тестовые данные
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
