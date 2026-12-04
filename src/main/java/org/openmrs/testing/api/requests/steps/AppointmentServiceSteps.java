package org.openmrs.testing.api.requests.steps;

import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;

import org.openmrs.testing.api.models.appointment_request.CreateAppointmentServiceRequest;
import org.openmrs.testing.api.models.appointment_request.ServiceWeeklyAvailabilityRequest;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class AppointmentServiceSteps {

    private final RequestSpecification requestSpecification;

    public AppointmentServiceSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    // Создание тестовой услуги с ограниченным расписанием

    public String createUnavailableService(String specialityUuid, String locationUuid) {

        // Услуга доступна только по понедельникам с 09:00 до 12:00
        ServiceWeeklyAvailabilityRequest availability =
                ServiceWeeklyAvailabilityRequest.builder()
                        .dayOfWeek("MONDAY")
                        .startTime("09:00:00")
                        .endTime("12:00:00")
                        .maxAppointmentsLimit(5)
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

        // Сразу возвращаем UUID, без дополнительных проверок
        return response.extract().jsonPath().getString("uuid");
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

    public void verifyServiceAvailability(String serviceUuid) {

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
                .isEqualTo("MONDAY");

        assertThat(schedule.get("startTime"))
                .as("Service availability start time")
                .isEqualTo("09:00:00");

        assertThat(schedule.get("endTime"))
                .as("Service availability end time")
                .isEqualTo("12:00:00");

        assertThat(schedule.get("maxAppointmentsLimit"))
                .as("Service maximum appointments limit")
                .isEqualTo(5);
    }

    // Аннулирование тестовой услуги
    public void deleteService(String serviceUuid) {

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
    }
}
