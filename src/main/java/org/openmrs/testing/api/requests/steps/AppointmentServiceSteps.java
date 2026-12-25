package org.openmrs.testing.api.requests.steps;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;

import org.openmrs.testing.api.models.appointment_request.CreateAppointmentServiceRequest;
import org.openmrs.testing.api.models.appointment_request.ServiceWeeklyAvailabilityRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentServiceResponse;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.helpers.StepLogger;

import static org.openmrs.testing.api.constants.AppointmentConstants.UNAVAILABLE_SERVICE_DAY;
import static org.openmrs.testing.api.constants.AppointmentConstants.UNAVAILABLE_SERVICE_END_TIME;
import static org.openmrs.testing.api.constants.AppointmentConstants.UNAVAILABLE_SERVICE_MAX_APPOINTMENTS_LIMIT;
import static org.openmrs.testing.api.constants.AppointmentConstants.UNAVAILABLE_SERVICE_START_TIME;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentServiceSteps {

    private final RequestSpecification requestSpecification;

    private static final DateTimeFormatter SERVICE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    private static String formatServiceTime(LocalTime time) {
        return time.format(SERVICE_TIME_FORMAT);
    }

    public AppointmentServiceSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    // Создание тестовой услуги с ограниченным расписанием

    public String createUnavailableService(String specialityUuid, String locationUuid) {
        return StepLogger.log("Create an unavailable appointment service", () -> {
            // Услуга доступна только по понедельникам с 09:00 до 12:00
            ServiceWeeklyAvailabilityRequest availability =
                    ServiceWeeklyAvailabilityRequest.builder()
                            .dayOfWeek(UNAVAILABLE_SERVICE_DAY.name())
                            .startTime(formatServiceTime(UNAVAILABLE_SERVICE_START_TIME))
                            .endTime(formatServiceTime(UNAVAILABLE_SERVICE_END_TIME))
                            .maxAppointmentsLimit(UNAVAILABLE_SERVICE_MAX_APPOINTMENTS_LIMIT)
                            .voided(false)
                            .build();

            // Подготовка уникальной тестовой услуги
            CreateAppointmentServiceRequest request =
                    CreateAppointmentServiceRequest.builder()
                            .name("API Test C-05 " + UUID.randomUUID())
                            .description("Temporary service for C-05 API test")
                            .specialityUuid(specialityUuid)
                            .locationUuid(locationUuid)
                            .durationMins(20)
                            .color("#A8DADC")
                            .weeklyAvailability(List.of(availability))
                            .build();

            // Создание услуги
            ValidatableResponse response = new CrudRequester(
                    requestSpecification,
                    AppointmentEndpoint.CREATE_SERVICE,
                    ResponseSpecs.ok()
            ).create(request);

            return response.extract().jsonPath().getString("uuid");
        });
    }

    public String getFirstExistingSpecialityUuid() {
        List<String> specialityUuids = new SearchRequester(
                requestSpecification,
                AppointmentEndpoint.GET_ALL_SERVICES_FULL,
                ResponseSpecs.ok()
        )
                .search(Map.of())
                .extract()
                .jsonPath()
                .getList("speciality.uuid", String.class);

        if (specialityUuids == null) {
            throw new IllegalStateException(
                    "Сервер не вернул специальности услуг"
            );
        }

        return specialityUuids.stream()
                .filter(uuid -> uuid != null && !uuid.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Не найдена услуга с заполненным UUID специальности"
                ));
    }

    public AppointmentServiceResponse getFirstExistingService() {
        List<AppointmentServiceResponse> services = new SearchRequester(
                requestSpecification,
                AppointmentEndpoint.GET_ALL_SERVICES_FULL,
                ResponseSpecs.ok()
        )
                .search(Map.of())
                .extract()
                .jsonPath()
                .getList("", AppointmentServiceResponse.class);

        if (services == null) {
            throw new IllegalStateException("Сервер не вернул список услуг");
        }

        return services.stream()
                .filter(service -> service.getUuid() != null
                        && !service.getUuid().isBlank())
                .filter(service -> service.getName() != null
                        && !service.getName().isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Не найдена услуга с UUID и названием"
                ));
    }

    public void verifyServiceAvailability(String serviceUuid) {
        StepLogger.log("Verify appointment service availability: " + serviceUuid, () -> {
            // Получаем актуальный список активных услуг
            List<Map<String, Object>> services = new SearchRequester(
                    requestSpecification,
                    AppointmentEndpoint.GET_ALL_SERVICES_FULL,
                    ResponseSpecs.ok()
            )
                    .search(Map.of())
                    .extract()
                    .jsonPath()
                    .getList("");

            // Находим созданную тестовую услугу по UUID
            Map<String, Object> service = services.stream()
                    .filter(item -> serviceUuid.equals(item.get("uuid")))
                    .findFirst()
                    .orElse(null);

            assertThat(service)
                    .as("Created appointment service exists")
                    .isNotNull();

            // Проверяем сохранённое расписание
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> availability =
                    (List<Map<String, Object>>) service.get("weeklyAvailability");

            assertThat(availability)
                    .as("Created service weekly availability")
                    .hasSize(1);

            Map<String, Object> schedule = availability.get(0);

            assertThat(schedule.get("dayOfWeek"))
                    .as("Service availability day")
                    .isEqualTo(UNAVAILABLE_SERVICE_DAY.name());

            assertThat(schedule.get("startTime"))
                    .as("Service availability start time")
                    .isEqualTo(formatServiceTime(UNAVAILABLE_SERVICE_START_TIME));

            assertThat(schedule.get("endTime"))
                    .as("Service availability end time")
                    .isEqualTo(formatServiceTime(UNAVAILABLE_SERVICE_END_TIME));

            assertThat(schedule.get("maxAppointmentsLimit"))
                    .as("Service maximum appointments limit")
                    .isEqualTo(UNAVAILABLE_SERVICE_MAX_APPOINTMENTS_LIMIT);
        });
    }

    // Аннулирование тестовой услуги
    public void deleteService(String serviceUuid) {
        StepLogger.log("Delete appointment service: " + serviceUuid, () -> {
            // UUID передаётся query-параметром, а не частью URL
            new CrudRequester(
                    requestSpecification,
                    AppointmentEndpoint.DELETE_SERVICE,
                    ResponseSpecs.ok()
            )
                    .delete(Map.of(
                            "uuid", serviceUuid,
                            "void_reason", "C-05 API test cleanup"
                    ));

            // Получение списка активных услуг
            List<String> activeServiceUuids = new SearchRequester(
                    requestSpecification,
                    AppointmentEndpoint.GET_ALL_SERVICES_FULL,
                    ResponseSpecs.ok()
            )
                    .search(Map.of())
                    .extract()
                    .jsonPath()
                    .getList("uuid", String.class);

            // Проверка, что аннулированная услуга отсутствует
            assertThat(activeServiceUuids)
                    .as("Voided service is absent from active services")
                    .doesNotContain(serviceUuid);
        });
    }
}
