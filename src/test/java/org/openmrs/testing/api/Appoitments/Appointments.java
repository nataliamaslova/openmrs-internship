package org.openmrs.testing.api.Appoitments;

import io.restassured.common.mapper.TypeRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.PatientTest;
import org.openmrs.testing.api.generation.RandomData;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.responseSpecification;
import static org.junit.jupiter.api.Assertions.*;

public class Appointments extends BaseApiTest {

	private static final DateTimeFormatter OPENMRS_DATE_TIME =
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

	@Test
	@DisplayName("C-09. Встреча без указания врача (только услуга)")
	@Tag("positive")
	public void createAppointmentWithoutDoctor(){
		// 1. Создание пациента
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
		PatientResponse patientResponse = testDataFactory.createPatient();

		// 2. Получение обязательных справочных данных
		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();

		assertNotNull(serviceUuid, "На стенде не найдена ни одна услуга");
		assertNotNull(locationUuid, "На стенде не найдена ни одна локация");

		// 3. Подготовка дат встречи
		ZonedDateTime start = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(1)
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		ZonedDateTime end = start.plusMinutes(30);

		// 4. Тело запроса: providers пуст, врач не передаётся
		CreateAppointmentRequest createAppointmentRequest =
				CreateAppointmentRequest.builder()
						.patientUuid(patientResponse.getUuid())
						.serviceUuid(serviceUuid)
						.locationUuid(locationUuid)
						.providers(List.of())
						.appointmentKind("Scheduled")
						.comments("C-09: appointment without provider")
						.startDateTime(formatDateTime(start))
						.endDateTime(formatDateTime(end))
						.build();

		// 5. Создание встречи: POST /appointment
		AppointmentResponse createdAppointment = new CrudRequester(
				requestSpecification,
				AppointmentEndpoint.CREATE_OR_UPDATE,
				ResponseSpecs.ok()
		)
				.create(createAppointmentRequest)
				.extract()
				.as(AppointmentResponse.class);

		assertNotNull(createdAppointment, "Ответ на создание встречи пустой");
		assertNotNull(createdAppointment.getUuid(), "Сервер не вернул UUID встречи");

		// 6. Повторное чтение: проверяем именно сохранённую встречу
		AppointmentResponse actualAppointment = given()
				.spec(requestSpecification)
				.pathParam("uuid", createdAppointment.getUuid())
				.when()
				.get(AppointmentEndpoint.GET_BY_UUID.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.as(AppointmentResponse.class);

		assertNotNull(actualAppointment.getPatient(), "В ответе отсутствует пациент");
		assertNotNull(actualAppointment.getService(), "В ответе отсутствует услуга");
		assertNotNull(actualAppointment.getLocation(), "В ответе отсутствует локация");

		// 7. Проверка сохранённых данных
		assertAll(
				() -> assertEquals(
						createdAppointment.getUuid(),
						actualAppointment.getUuid(),
						"UUID встречи не совпадает"
				),
				() -> assertEquals(
						patientResponse.getUuid(),
						actualAppointment.getPatient().getUuid(),
						"Встреча привязана к другому пациенту"
				),
				() -> assertEquals(
						serviceUuid,
						actualAppointment.getService().getUuid(),
						"Сохранилась другая услуга"
				),
				() -> assertEquals(
						locationUuid,
						actualAppointment.getLocation().getUuid(),
						"Сохранилась другая локация"
				),
				() -> assertEquals(
						"Scheduled",
						actualAppointment.getAppointmentKind(),
						"Некорректный appointmentKind"
				),
				() -> assertEquals(
						"Scheduled",
						actualAppointment.getStatus(),
						"Новая встреча должна иметь статус Scheduled"
				),
				() -> assertEquals(
						start.toInstant().toEpochMilli(),
						actualAppointment.getStartDateTime(),
						"Дата и время начала не совпадают"
				),
				() -> assertEquals(
						end.toInstant().toEpochMilli(),
						actualAppointment.getEndDateTime(),
						"Дата и время окончания не совпадают"
				),
				() -> assertTrue(
						actualAppointment.getProviders() == null
								|| actualAppointment.getProviders().isEmpty(),
						"Во встрече не должно быть назначенного врача"
				)
		);
		//удаляем пациента
		PatientSteps patientSteps = new PatientSteps(requestSpecification);
		patientSteps.deletePatient(patientResponse.getUuid(), "Тестовый пациент");
		// удаляем встречу

	}

	@Test
	@DisplayName("C-10. Список встреч на день")
	@Tag("positive")
	public void getAllAppointmentOfDay(){
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);

		// Одна фиксированная дата на весь тест — случайная, далеко в будущем
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10).withMinute(0).withSecond(0).withNano(0);

		PatientResponse p1 = testDataFactory.createPatient();
		PatientResponse p2 = testDataFactory.createPatient();
		PatientResponse p3 = testDataFactory.createPatient();

		AppointmentResponse a1 = createAppointment(p1, sharedStart);
		AppointmentResponse a2 = createAppointment(p2, sharedStart);
		AppointmentResponse a3 = createAppointment(p3, sharedStart);

		String forDate = formatDateTime(sharedStart);

		List<AppointmentResponse> list = new SearchRequester(
				requestSpecification,
				AppointmentEndpoint.GET_ALL_FOR_DATE,
				ResponseSpecs.ok())
				.search(Map.of("forDate", forDate))
				.extract()
				.as(new TypeRef<List<AppointmentResponse>>() {});

		List<String> actualPatientUuids = list.stream()
				.map(a -> a.getPatient().getUuid())
				.collect(Collectors.toList());

		assertAll(
				() -> assertEquals(3, list.size(),
						"Размер списка не совпадает с ожидаемым"),
				() -> assertTrue(actualPatientUuids.contains(p1.getUuid()),
						"Пациент 1 не найден"),
				() -> assertTrue(actualPatientUuids.contains(p2.getUuid()),
						"Пациент 2 не найден"),
				() -> assertTrue(actualPatientUuids.contains(p3.getUuid()),
						"Пациент 3 не найден")
		);
	}

	@Test
	@DisplayName("C-11. Назначение встречи архивному/несуществующему пациенту — отказ")
	@Tag("positive")
	public void createAppointmentForArchivePatient(){

		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
		//создаем пользователя
		// архивируем(мягкое удаление)
		// назначаем встречу
		// проверяем в отказе
	}

	private String getFirstAppointmentServiceUuid() {
		return given()
				.spec(requestSpecification)
				.when()
				.get(ReferenceEndpoint.APPOINTMENT_SERVICES.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.jsonPath()
				.getString("[0].uuid");
	}

	private String getFirstLocationUuid() {
		return given()
				.spec(requestSpecification)
				.when()
				.get(ReferenceEndpoint.LOCATIONS.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.jsonPath()
				.getString("results[0].uuid");
	}

	private static String formatDateTime(ZonedDateTime dateTime) {
		return OPENMRS_DATE_TIME.format(dateTime);
	}

	private AppointmentResponse createAppointment(PatientResponse patient, ZonedDateTime sharedStart) {
		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();

		ZonedDateTime end = sharedStart.plusMinutes(30);
		ZonedDateTime dateAppointmentScheduled = sharedStart;

		CreateAppointmentRequest req = CreateAppointmentRequest.builder()
				.patientUuid(patient.getUuid())
				.serviceUuid(serviceUuid)
				.locationUuid(locationUuid)
				.providers(List.of())
				.dateAppointmentScheduled(formatDateTime(dateAppointmentScheduled))
				.appointmentKind("Scheduled")
				.comments("C-10. Список встреч на день")
				.startDateTime(formatDateTime(sharedStart))
				.endDateTime(formatDateTime(end))
				.build();

		return new CrudRequester(requestSpecification,
				AppointmentEndpoint.CREATE_OR_UPDATE,
				ResponseSpecs.ok())
				.create(req)
				.extract()
				.as(AppointmentResponse.class);
	}
}
