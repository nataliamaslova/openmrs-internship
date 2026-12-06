
package org.openmrs.testing.api.appointment;

import io.restassured.response.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.AppointmentSearchRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentProviderResponse;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.comparison.ModelAssertions;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentServiceSteps;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.RequestsSpecs;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.CONFLICT_PATIENT_DOUBLE_BOOKING;
import static org.openmrs.testing.api.constants.AppointmentConstants.CONFLICT_SERVICE_UNAVAILABLE;
import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;

public class AppointmentCreationTest extends BaseApiTest {

    // Поля тестового класса для очистки C-03.
    // Множество UUID можно безопасно пополнять из двух потоков.
    private final Set<String> c03AppointmentUuids = ConcurrentHashMap.newKeySet();
    private final Set<String> c03PatientUuids = new HashSet<>();
    private LocalDate c03AppointmentDate;

    // UUID используются методом очистки C-05.
    private String c05PatientUuid;
    private String c05ServiceUuid;
    private String c05AppointmentUuid;

    @AfterEach
    void cleanupConcurrentAppointments() {
        // Собрать UUID, полученные непосредственно из ответов POST.
        Set<String> appointmentUuidsToCancel =
                new HashSet<>(c03AppointmentUuids);

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // Поиск также помогает найти встречу, если сервер её создал,
        // но клиент не получил UUID в ответе.
        if (c03AppointmentDate != null) {
            String startDate = c03AppointmentDate.minusDays(1).toString();
            String endDate = c03AppointmentDate.plusDays(1).toString();

            for (String patientUuid : c03PatientUuids) {
                AppointmentSearchRequest searchRequest =
                        AppointmentSearchRequest.builder()
                                .patientUuid(patientUuid)
                                .startDate(startDate)
                                .endDate(endDate)
                                .build();

                appointmentSteps.searchAppointments(searchRequest).stream()
                        .filter(appointment ->
                                STATUS_SCHEDULED.equals(appointment.getStatus()))
                        .map(AppointmentResponse::getUuid)
                        .filter(uuid -> uuid != null && !uuid.isBlank())
                        .forEach(appointmentUuidsToCancel::add);
            }
        }

        appointmentUuidsToCancel.forEach(appointmentSteps::cancelAppointment);
    }

    @AfterEach
    void cleanupC05() {
        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

        assertAll(
                "C-05 cleanup",
                () -> {
                    if (c05AppointmentUuid != null
                            && !c05AppointmentUuid.isBlank()) {
                        appointmentSteps.cancelAppointment(c05AppointmentUuid);
                    }
                },
                () -> {
                    if (c05ServiceUuid != null
                            && !c05ServiceUuid.isBlank()) {
                        serviceSteps.deleteService(c05ServiceUuid);
                    }
                }
        );
    }

    @Test
    @DisplayName("C-01 Creating an appointment for an existing patient")
    public void createScheduledAppointmentForExistingPatientTest() {
        // ПРЕДШАГ 1: создание тестового пациента
        PatientResponse patient = entities.createPatient();

        // ПРЕДШАГ 2: получение существующих услуги и локации
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        // ПРЕДШАГ 3: поиск активного UUID провайдера
        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        AppointmentSteps appointmentSteps = new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ 4: подготовка запроса с будущим временем встречи
        CreateAppointmentRequest expected = appointmentSteps.prepareScheduledAppointment(
                patient.getUuid(),
                serviceUuid,
                locationUuid,
                providerUuid,
                "C-01 API autotest"
        );

        assertThat(patient.getUuid())
                .as("Created patient UUID")
                .isNotBlank();

        // ШАГ 1: проверка конфликтов встречи
        appointmentSteps.checkNoConflicts(expected);

        // ШАГ 2: создание встречи
        AppointmentResponse created = entities.createAppointment(expected);

        //ШАГ 3: проверка, что сервер вернул UUID и статус Scheduled
        softly.assertThat(created.getUuid())
                .as("Appointment UUID")
                .isNotBlank();

        softly.assertThat(created.getStatus())
                .as("Appointment status after creation")
                .isEqualTo(STATUS_SCHEDULED);

        expected.setStatus(STATUS_SCHEDULED);

        // ШАГ 4: поиск созданной встречи по UUID
        AppointmentResponse actual = appointmentSteps
                .getAppointment(created.getUuid());

        // ШАГ 5: сравнение сохраненных полей встречи с исходным запросом
        ModelAssertions.assertThatModels(expected, actual)
                .match(softly);

        // дополнительные проверки:
        softly.assertThat(actual.getUuid())
                .as("Appointment UUID")
                .isEqualTo(created.getUuid());

        softly.assertThat(actual.isVoided())
                .as("Appointment is not voided")
                .isFalse();

        softly.assertThat(actual.getProviders())
                .as("Assigned provider")
                .extracting(AppointmentProviderResponse::getUuid)
                .contains(providerUuid);

        // ШАГ 6: поиск встречи по пациенту и диапазону дат
        LocalDate appointmentDate = OffsetDateTime
                .parse(expected.getStartDateTime()).toLocalDate();

        AppointmentSearchRequest searchRequest = AppointmentSearchRequest.builder()
                .patientUuid(patient.getUuid())
                .startDate(appointmentDate.minusDays(1).toString())
                .endDate(appointmentDate.plusDays(1).toString())
                .build();

        softly.assertThat(appointmentSteps.searchAppointments(searchRequest))
                .as("Search results contain the created appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(created.getUuid());

        // ПОСТШАГИ выполняются автоматически после теста, вызывается entities.cleanup()
    }


    @Test
    @DisplayName("C-02 Patient double booking warning")
    public void patientDoubleBookingTest() {

        // ПРЕДШАГ 1: создать тестового пациента.
        PatientResponse patient = entities.createPatient();

        // ПРЕДШАГ 2: получить справочные данные для встречи.
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        // ПРЕДШАГ 3: получить UUID активного провайдера.
        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ 4: подготовить первую встречу.
        CreateAppointmentRequest firstRequest =
                appointmentSteps.prepareScheduledAppointment(
                        patient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-02 first appointment"
                );

        // Убедиться, что первая встреча не конфликтует с существующими.
        appointmentSteps.checkNoConflicts(firstRequest);

        // ШАГ 1: создать первую встречу.
        AppointmentResponse firstAppointment =
                entities.createAppointment(firstRequest);

        softly.assertThat(firstAppointment.getUuid())
                .as("First appointment UUID")
                .isNotBlank();

        softly.assertThat(firstAppointment.getStatus())
                .as("First appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 2: подготовить вторую встречу для того же пациента
        // на тот же временной интервал и с теми же справочными данными.
        CreateAppointmentRequest secondRequest =
                appointmentSteps.prepareScheduledAppointment(
                        patient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-02 second appointment"
                );

        secondRequest.setStartDateTime(firstRequest.getStartDateTime());
        secondRequest.setEndDateTime(firstRequest.getEndDateTime());

        // ШАГ 3: запросить конфликты для второй встречи.
        // В отличие от checkNoConflicts, этот метод ожидает HTTP 200
        // и возвращает тело ответа с найденными конфликтами.
        Response conflictsResponse =
                appointmentSteps.getAppointmentConflicts(secondRequest);

        List<String> conflictingAppointmentUuids =
                conflictsResponse.jsonPath().getList(
                        CONFLICT_PATIENT_DOUBLE_BOOKING + ".uuid",
                        String.class
                );

        softly.assertThat(conflictingAppointmentUuids)
                .as("Patient double booking warning references first appointment")
                .contains(firstAppointment.getUuid());

        // ШАГ 4: создать вторую встречу, несмотря на предупреждение.
        AppointmentResponse secondAppointment =
                entities.createAppointment(secondRequest);

        softly.assertThat(secondAppointment.getUuid())
                .as("Second appointment UUID")
                .isNotBlank()
                .isNotEqualTo(firstAppointment.getUuid());

        softly.assertThat(secondAppointment.getStatus())
                .as("Second appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 5: получить вторую встречу и проверить сохранённые данные.
        secondRequest.setStatus(STATUS_SCHEDULED);

        AppointmentResponse actualSecondAppointment =
                appointmentSteps.getAppointment(secondAppointment.getUuid());

        ModelAssertions.assertThatModels(
                        secondRequest,
                        actualSecondAppointment
                )
                .match(softly);

        softly.assertThat(actualSecondAppointment.getUuid())
                .isEqualTo(secondAppointment.getUuid());

        softly.assertThat(actualSecondAppointment.getStartDateTime())
                .as("Second appointment starts at the same time as the first")
                .isEqualTo(firstAppointment.getStartDateTime());

        softly.assertThat(actualSecondAppointment.getEndDateTime())
                .as("Second appointment ends at the same time as the first")
                .isEqualTo(firstAppointment.getEndDateTime());

        // ПОСТШАГИ выполняются автоматически:
        // entities.cleanup() отменит обе встречи и архивирует пациента.
    }



    @Test
    @DisplayName("C-03 Concurrent appointment booking")
    public void concurrentAppointmentBookingTest() throws Exception {

        // ПРЕДШАГ 1: создать пациентов.
        // TestEntityManager сохранит их UUID для архивации в BaseApiTest.
        PatientResponse firstPatient = entities.createPatient();
        PatientResponse secondPatient = entities.createPatient();

        c03PatientUuids.add(firstPatient.getUuid());
        c03PatientUuids.add(secondPatient.getUuid());

        softly.assertThat(secondPatient.getUuid())
                .as("Second patient has a different UUID")
                .isNotEqualTo(firstPatient.getUuid());

        // ПРЕДШАГ 2: получить справочные данные и активного провайдера.
        String serviceUuid = entities.getFirstAppointmentServiceUuid();
        String locationUuid = entities.getFirstLocationUuid();

        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        // ПРЕДШАГ 3: подготовить первую встречу.
        CreateAppointmentRequest firstRequest =
                appointmentSteps.prepareScheduledAppointment(
                        firstPatient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-03 first appointment"
                );

        // Запомнить дату для поиска возможной встречи при очистке.
        c03AppointmentDate = OffsetDateTime
                .parse(firstRequest.getStartDateTime())
                .toLocalDate();

        // ПРЕДШАГ 4: подготовить вторую встречу на тот же слот.
        CreateAppointmentRequest secondRequest =
                appointmentSteps.prepareScheduledAppointment(
                        secondPatient.getUuid(),
                        serviceUuid,
                        locationUuid,
                        providerUuid,
                        "C-03 second appointment"
                );

        secondRequest.setStartDateTime(firstRequest.getStartDateTime());
        secondRequest.setEndDateTime(firstRequest.getEndDateTime());

        // До параллельных запросов обе встречи должны быть без конфликтов.
        appointmentSteps.checkNoConflicts(firstRequest);
        appointmentSteps.checkNoConflicts(secondRequest);

        // ШАГ 1: синхронизировать начало двух POST-запросов.
        CyclicBarrier barrier = new CyclicBarrier(2);

        // Java 21 позволяет закрывать ExecutorService через try-with-resources.
        // Перед выходом из блока оба Future ожидаются, поэтому запросы завершатся.
        AppointmentResponse firstCreated;
        AppointmentResponse secondCreated;

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<AppointmentResponse> firstFuture = executor.submit(
                    () -> createAppointmentAtBarrier(
                            firstRequest,
                            barrier,
                            c03AppointmentUuids
                    )
            );

            Future<AppointmentResponse> secondFuture = executor.submit(
                    () -> createAppointmentAtBarrier(
                            secondRequest,
                            barrier,
                            c03AppointmentUuids
                    )
            );

            firstCreated = firstFuture.get(60, TimeUnit.SECONDS);
            secondCreated = secondFuture.get(60, TimeUnit.SECONDS);
        }

        // ШАГ 2: проверить успешное создание обеих встреч.
        softly.assertThat(firstCreated.getUuid())
                .as("First appointment UUID")
                .isNotBlank();

        softly.assertThat(secondCreated.getUuid())
                .as("Second appointment UUID")
                .isNotBlank()
                .isNotEqualTo(firstCreated.getUuid());

        softly.assertThat(firstCreated.getStatus())
                .as("First appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        softly.assertThat(secondCreated.getStatus())
                .as("Second appointment status")
                .isEqualTo(STATUS_SCHEDULED);

        // ШАГ 3: получить встречи по UUID и сверить сохранённые данные.
        AppointmentResponse actualFirst =
                appointmentSteps.getAppointment(firstCreated.getUuid());

        AppointmentResponse actualSecond =
                appointmentSteps.getAppointment(secondCreated.getUuid());

        // Статус задаёт сервер, поэтому указываем его в ожидаемых моделях
        // перед ModelAssertions.
        firstRequest.setStatus(STATUS_SCHEDULED);
        secondRequest.setStatus(STATUS_SCHEDULED);

        ModelAssertions.assertThatModels(firstRequest, actualFirst)
                .match(softly);

        ModelAssertions.assertThatModels(secondRequest, actualSecond)
                .match(softly);

        softly.assertThat(actualFirst.getUuid())
                .isEqualTo(firstCreated.getUuid());

        softly.assertThat(actualSecond.getUuid())
                .isEqualTo(secondCreated.getUuid());

        softly.assertThat(actualFirst.getStartDateTime())
                .as("Both appointments have the same start time")
                .isEqualTo(actualSecond.getStartDateTime());

        softly.assertThat(actualFirst.getEndDateTime())
                .as("Both appointments have the same end time")
                .isEqualTo(actualSecond.getEndDateTime());

        // ШАГ 4: найти каждую встречу по соответствующему пациенту.
        String startDate = c03AppointmentDate.minusDays(1).toString();
        String endDate = c03AppointmentDate.plusDays(1).toString();

        AppointmentSearchRequest firstSearchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(firstPatient.getUuid())
                        .startDate(startDate)
                        .endDate(endDate)
                        .build();

        AppointmentSearchRequest secondSearchRequest =
                AppointmentSearchRequest.builder()
                        .patientUuid(secondPatient.getUuid())
                        .startDate(startDate)
                        .endDate(endDate)
                        .build();

        softly.assertThat(appointmentSteps.searchAppointments(firstSearchRequest))
                .as("First patient's search contains the first appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(firstCreated.getUuid());

        softly.assertThat(appointmentSteps.searchAppointments(secondSearchRequest))
                .as("Second patient's search contains the second appointment")
                .extracting(AppointmentResponse::getUuid)
                .contains(secondCreated.getUuid());

        // ПОСТШАГИ:
        // @AfterEach отменит встречи; BaseApiTest архивирует пациентов.
    }

    @Test
    @DisplayName("C-04 Create appointment with past date")
    public void createAppointmentWithPastDateTest() {

            // ПРЕДШАГ 1: создать тестового пациента.
            PatientResponse patient = entities.createPatient();

            // ПРЕДШАГ 2: получить справочные данные встречи.
            String serviceUuid = entities.getFirstAppointmentServiceUuid();
            String locationUuid = entities.getFirstLocationUuid();

            String providerUuid = new EncounterSteps(requestSpecification)
                    .getAnyActiveProviderUuid();

            AppointmentSteps appointmentSteps =
                    new AppointmentSteps(requestSpecification);

            // ПРЕДШАГ 3: подготовить запрос встречи.
            CreateAppointmentRequest request =
                    appointmentSteps.prepareScheduledAppointment(
                            patient.getUuid(),
                            serviceUuid,
                            locationUuid,
                            providerUuid,
                            "C-04 API autotest"
                    );

            // Заменить будущее время из prepareScheduledAppointment
            // на временной интервал, который уже прошёл.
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

            // ШАГ 1: убедиться, что время начала действительно в прошлом.
            softly.assertThat(pastStart)
                    .as("Appointment start time is in the past")
                    .isBefore(OffsetDateTime.now(ZoneOffset.UTC));

            // ШАГ 2: создать встречу.
            // TestEntityManager сохранит её UUID для автоматической отмены.
            AppointmentResponse created =
                    entities.createAppointment(request);

            softly.assertThat(created.getUuid())
                    .as("Created appointment UUID")
                    .isNotBlank();

            softly.assertThat(created.getStatus())
                    .as("Created appointment status")
                    .isEqualTo(STATUS_SCHEDULED);

            // Статус задаётся сервером — указываем его в ожидаемой модели.
            request.setStatus(STATUS_SCHEDULED);

            // ШАГ 3: получить встречу по UUID.
            AppointmentResponse actual =
                    appointmentSteps.getAppointment(created.getUuid());

            // ШАГ 4: проверить сохранённые данные, включая дату в прошлом.
            ModelAssertions.assertThatModels(request, actual)
                    .match(softly);

            softly.assertThat(actual.getUuid())
                    .as("Retrieved appointment UUID")
                    .isEqualTo(created.getUuid());

            softly.assertThat(actual.isVoided())
                    .as("Appointment is not voided")
                    .isFalse();

            // ПОСТШАГИ выполняются автоматически после теста:
            // entities.cleanup() отменяет встречу и архивирует пациента.
    }

    @Test
    @DisplayName("C-05 Appointment service unavailable warning")
    public void appointmentServiceUnavailableTest() {

        PatientSteps patientSteps =
                new PatientSteps(requestSpecification);

        AppointmentSteps appointmentSteps =
                new AppointmentSteps(requestSpecification);

        AppointmentServiceSteps serviceSteps =
                new AppointmentServiceSteps(requestSpecification);

        // ПРЕДШАГ 1: создать тестового пациента (данные из фабрики, архивирует общая очистка BaseApiTest).
        PatientResponse patient = entities.createPatient();
        c05PatientUuid = patient.getUuid();

        softly.assertThat(c05PatientUuid)
                .as("Created patient UUID")
                .isNotBlank();

        // ПРЕДШАГ 2: получить справочные данные и создать услугу.
        // Эта локация используется и для услуги, и для встречи.
        String locationUuid = entities.getFirstLocationUuid();
        String specialityUuid = serviceSteps.getFirstExistingSpecialityUuid();

        c05ServiceUuid = serviceSteps.createUnavailableService(
                specialityUuid,
                locationUuid
        );

        softly.assertThat(c05ServiceUuid)
                .as("Created appointment service UUID")
                .isNotBlank();

        // Проверить сохранённое расписание созданной услуги.
        serviceSteps.verifyServiceAvailability(c05ServiceUuid);

        // ПРЕДШАГ 3: получить активного провайдера.
        String providerUuid = new EncounterSteps(requestSpecification)
                .getAnyActiveProviderUuid();

        // Подготовить встречу с созданной услугой.
        CreateAppointmentRequest request =
                appointmentSteps.prepareScheduledAppointment(
                        c05PatientUuid,
                        c05ServiceUuid,
                        locationUuid,
                        providerUuid,
                        "C-05 API autotest"
                );

        // Услуга доступна по понедельникам с 09:00 до 12:00.
        // Встреча назначается на следующий понедельник в 15:00.
        OffsetDateTime startDateTime = OffsetDateTime.now(ZoneOffset.UTC)
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .withHour(15)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        OffsetDateTime endDateTime =
                startDateTime.plusMinutes(DEFAULT_DURATION_MINUTES);

        request.setStartDateTime(startDateTime.toString());
        request.setEndDateTime(endDateTime.toString());

        // ШАГ 1: убедиться, что API сообщает о недоступности услуги.
        Response conflictsResponse =
                appointmentSteps.getAppointmentConflicts(request);

        List<String> conflictingServiceUuids =
                conflictsResponse.jsonPath().getList(
                        CONFLICT_SERVICE_UNAVAILABLE + ".service.uuid",
                        String.class
                );

        softly.assertThat(conflictingServiceUuids)
                .as("SERVICE_UNAVAILABLE contains the test service UUID")
                .contains(c05ServiceUuid);

        // ШАГ 2: создать встречу, несмотря на предупреждение.
        AppointmentResponse created =
                appointmentSteps.createAppointment(request);

        c05AppointmentUuid = created.getUuid();

        softly.assertThat(c05AppointmentUuid)
                .as("Created appointment UUID")
                .isNotBlank();

        // Сервер назначает статус Scheduled после создания.
        request.setStatus(STATUS_SCHEDULED);

        // ШАГ 3: получить встречу по UUID и сверить сохранённые данные.
        AppointmentResponse actual =
                appointmentSteps.getAppointment(c05AppointmentUuid);

        ModelAssertions.assertThatModels(request, actual)
                .match(softly);

        softly.assertThat(actual.getUuid())
                .as("Retrieved appointment UUID")
                .isEqualTo(c05AppointmentUuid);

        // ПОСТШАГИ выполняются в cleanupC05().
    }

    // приватные хелперы
    private AppointmentResponse createAppointmentAtBarrier(
            CreateAppointmentRequest request,
            CyclicBarrier barrier,
            Set<String> appointmentUuids
    ) throws Exception {
        // Для параллельного запроса создаём отдельный экземпляр steps
        // с авторизованной спецификацией, как в текущем C-03.
        AppointmentSteps parallelSteps =
                new AppointmentSteps(RequestsSpecs.authAdminSpec());

        barrier.await(15, TimeUnit.SECONDS);

        AppointmentResponse created =
                parallelSteps.createAppointment(request);

        if (created.getUuid() != null && !created.getUuid().isBlank()) {
            appointmentUuids.add(created.getUuid());
        }

        return created;
    }
}
