package org.openmrs.testing.api.appointments;

import io.restassured.common.mapper.TypeRef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generation.RandomData;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

public class AppointmentsCreationTest extends BaseApiTest {

	private static final DateTimeFormatter OPENMRS_DATE_TIME =
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

	private final List<String> createdAppointmentUuids = new ArrayList<>();
	private final List<String> createdPatientUuids = new ArrayList<>();

	@AfterEach
	void cleanup() {
		createdAppointmentUuids.forEach(this::safeCancelAppointment);
		createdPatientUuids.forEach(this::safeDeletePatient);

		createdAppointmentUuids.clear();
		createdPatientUuids.clear();
	}

	private void safeCancelAppointment(String uuid) {
		try {
			new AppointmentSteps(requestSpecification).cancelAppointment(uuid);
		} catch (Exception e) {
			System.err.println("Failed to cancel appointment " + uuid + ": " + e.getMessage());
		}
	}

	private void safeDeletePatient(String uuid) {
		try {
			new PatientSteps(requestSpecification).deletePatient(uuid, "Cleanup");
		} catch (Exception e) {
			System.err.println("Failed to delete patient " + uuid + ": " + e.getMessage());
		}
	}

	@Test
	@DisplayName("C-09. Встреча без указания врача (только услуга)")
	@Tag("positive")
	@Tag("middle")
	public void createAppointmentWithoutDoctor() {
		// 1. Создание пациента
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
		PatientResponse patientResponse = createPatient(testDataFactory);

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
		CreateAppointmentRequest createAppointmentRequest = buildAppointmentRequest(
				patientResponse.getUuid(),
				serviceUuid,
				locationUuid,
				start,
				"C-09: appointment without provider"
		);

		// 5. Создание встречи: POST /appointment
		AppointmentResponse createdAppointment = createAppointment(createAppointmentRequest);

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
	}

	@Test
	@DisplayName("C-10. Список встреч на день")
	@Tag("positive")
	@Tag("critical")
	public void getAllAppointmentOfDay() {
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);

		// Одна фиксированная дата на весь тест — случайная, далеко в будущем
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		PatientResponse p1 = createPatient(testDataFactory);
		PatientResponse p2 = createPatient(testDataFactory);
		PatientResponse p3 = createPatient(testDataFactory);

		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();

		AppointmentResponse a1 = createAppointment(
				p1, sharedStart, serviceUuid, locationUuid
		);
		AppointmentResponse a2 = createAppointment(
				p2, sharedStart.plusHours(1), serviceUuid, locationUuid
		);
		AppointmentResponse a3 = createAppointment(
				p3, sharedStart.plusHours(2), serviceUuid, locationUuid
		);

		// Контрольная встреча на завтра: она не должна попасть в список за выбранный день
		AppointmentResponse nextDayAppointment = createAppointment(
				p1, sharedStart.plusDays(1), serviceUuid, locationUuid
		);

		String forDate = formatDateTime(sharedStart);
		List<AppointmentResponse> list = getAllAppointments(forDate);

		assertAll(
				() -> assertAppointmentInList(list, a1, sharedStart),
				() -> assertAppointmentInList(list, a2, sharedStart.plusHours(1)),
				() -> assertAppointmentInList(list, a3, sharedStart.plusHours(2)),
				() -> assertFalse(
						containsAppointment(list, nextDayAppointment.getUuid()),
						"Встреча на завтра не должна присутствовать в списке за выбранный день"
				)
		);
	}

	@Test
	@DisplayName("C-11. Назначение встречи архивному пациенту — отказ")
	@Tag("negative")
	@Tag("hight")
	public void createAppointmentForArchivePatient() {
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);

		// создаем пользователя
		PatientResponse patientResponse = createPatient(testDataFactory);

		// архивируем(мягкое удаление)
		new PatientSteps(requestSpecification)
				.deletePatient(patientResponse.getUuid(), "From testing");

		// Пациент уже архивирован, повторная очистка в @AfterEach не нужна
		createdPatientUuids.remove(patientResponse.getUuid());

		// назначаем встречу
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();

		CreateAppointmentRequest req = buildAppointmentRequest(
				patientResponse.getUuid(),
				serviceUuid,
				locationUuid,
				sharedStart,
				"C-11. Назначение встречи архивному/несуществующему пациенту — отказ"
		);

		String forDate = formatDateTime(sharedStart);
		List<String> actualAppointmentUuidsBefore = getAppointmentUuidsForDate(forDate);

		String errorBody = new CrudRequester(
				requestSpecification,
				AppointmentEndpoint.CREATE_OR_UPDATE,
				ResponseSpecs.badRequest()
		)
				.create(req)
				.extract()
				.asString();

		assertTrue(
				errorBody != null && !errorBody.isBlank(),
				"Ответ об ошибке не должен быть пустым"
		);

		List<String> actualAppointmentUuidsAfter = getAppointmentUuidsForDate(forDate);

		assertEquals(
				Set.copyOf(actualAppointmentUuidsBefore),
				Set.copyOf(actualAppointmentUuidsAfter),
				"После отклонённого POST список встреч изменился"
		);

		// удаляем пациента — пациент уже архивирован выше,
		// дополнительный вызов deletePatient не требуется
	}

	@Test
	@DisplayName("C-11. Назначение встречи несуществующему пациенту — отказ")
	@Tag("negative")
	@Tag("hight")
	public void createAppointmentForNotBePatient() {
		// создаем пользователя
		String patientUUID = RandomData.randomUUID();

		// назначаем встречу
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();

		CreateAppointmentRequest req = buildAppointmentRequest(
				patientUUID,
				serviceUuid,
				locationUuid,
				sharedStart,
				"C-11. Назначение встречи архивному/несуществующему пациенту — отказ"
		);

		String forDate = formatDateTime(sharedStart);
		List<String> actualAppointmentUuidsBefore = getAppointmentUuidsForDate(forDate);

		String errorBody = new CrudRequester(
				requestSpecification,
				AppointmentEndpoint.CREATE_OR_UPDATE,
				ResponseSpecs.badRequest()
		)
				.create(req)
				.extract()
				.asString();

		assertTrue(
				errorBody != null && !errorBody.isBlank(),
				"Ответ об ошибке не должен быть пустым"
		);

		List<String> actualAppointmentUuidsAfter = getAppointmentUuidsForDate(forDate);

		assertEquals(
				Set.copyOf(actualAppointmentUuidsBefore),
				Set.copyOf(actualAppointmentUuidsAfter),
				"После отклонённого POST список встреч изменился"
		);
	}

	// Создание пациента
	private PatientResponse createPatient(TestDataFactory testDataFactory) {
		PatientResponse patient = testDataFactory.createPatient();

		assertNotNull(patient, "Ответ на создание пациента пустой");
		assertNotNull(patient.getUuid(), "Сервер не вернул UUID пациента");

		// Регистрируем пациента сразу, чтобы он попал в очистку даже при падении следующего шага
		createdPatientUuids.add(patient.getUuid());
		return patient;
	}

	//Подготовка тела к созданию CreateAppointment
	private CreateAppointmentRequest buildAppointmentRequest(
			String patientUuid,
			String serviceUuid,
			String locationUuid,
			ZonedDateTime start,
			String comments
	) {
		return CreateAppointmentRequest.builder()
				.patientUuid(patientUuid)
				.serviceUuid(serviceUuid)
				.locationUuid(locationUuid)
				.providers(List.of())
				.dateAppointmentScheduled(formatDateTime(ZonedDateTime.now(ZoneOffset.UTC)))

				.appointmentKind("Scheduled")
				.comments(comments)
				.startDateTime(formatDateTime(start))
				.endDateTime(formatDateTime(start.plusMinutes(30)))
				.build();
	}

	// Создание Appointment
	private AppointmentResponse createAppointment(CreateAppointmentRequest request) {
		AppointmentResponse response = new CrudRequester(
				requestSpecification,
				AppointmentEndpoint.CREATE_OR_UPDATE,
				ResponseSpecs.ok()
		)
				.create(request)
				.extract()
				.as(AppointmentResponse.class);

		assertNotNull(response, "Ответ на создание встречи пустой");
		assertNotNull(response.getUuid(), "Сервер не вернул UUID встречи");

		// Регистрируем встречу сразу после успешного создания
		createdAppointmentUuids.add(response.getUuid());
		return response;
	}

	// Создание Appointment
	private AppointmentResponse createAppointment(
			PatientResponse patient,
			ZonedDateTime sharedStart,
			String serviceUuid,
			String locationUuid
	) {
		CreateAppointmentRequest req = buildAppointmentRequest(
				patient.getUuid(),
				serviceUuid,
				locationUuid,
				sharedStart,
				"C-10. Список встреч на день"
		);

		return createAppointment(req);
	}

	// Метод для извлечения ServiceUuid
	private String getFirstAppointmentServiceUuid() {
		List<String> serviceUuids = given()
				.spec(requestSpecification)
				.when()
				.get(ReferenceEndpoint.APPOINTMENT_SERVICES.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.jsonPath()
				.getList("uuid", String.class);

		assertNotNull(serviceUuids, "Сервер не вернул список услуг");
		assertFalse(serviceUuids.isEmpty(), "На стенде не найдена ни одна услуга");

		return serviceUuids.get(0);
	}

	// Метод для извлечения LocationUuid
	private String getFirstLocationUuid() {
		List<String> locationUuids = given()
				.spec(requestSpecification)
				.when()
				.get(ReferenceEndpoint.LOCATIONS.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.jsonPath()
				.getList("results.uuid", String.class);

		assertNotNull(locationUuids, "Сервер не вернул список локаций");
		assertFalse(locationUuids.isEmpty(), "На стенде не найдена ни одна локация");

		return locationUuids.get(0);
	}

	// Форматирование даты
	private static String formatDateTime(ZonedDateTime dateTime) {
		return OPENMRS_DATE_TIME.format(dateTime);
	}

	// Получение списка Appointments
	private List<AppointmentResponse> getAllAppointments(String forDate) {
		return new SearchRequester(
				requestSpecification,
				AppointmentEndpoint.GET_ALL_FOR_DATE,
				ResponseSpecs.ok()
		)
				.search(Map.of("forDate", forDate))
				.extract()
				.as(new TypeRef<List<AppointmentResponse>>() {
				});
	}

	// Поучение Appointments на определенную дату
	private List<String> getAppointmentUuidsForDate(String forDate) {
		return getAllAppointments(forDate).stream()
				.map(AppointmentResponse::getUuid)
				.toList();
	}

	// Метод для проверки наличия встречи среди списка остальных встреч
	private boolean containsAppointment(
			List<AppointmentResponse> appointments,
			String appointmentUuid
	) {
		return appointments.stream()
				.anyMatch(appointment -> appointmentUuid.equals(appointment.getUuid()));
	}

	//Ищет встречу в ответе GET по UUID.
	private void assertAppointmentInList(
			List<AppointmentResponse> appointments,
			AppointmentResponse expected,
			ZonedDateTime expectedStart
	) {
		AppointmentResponse actual = appointments.stream()
				.filter(appointment -> expected.getUuid().equals(appointment.getUuid()))
				.findFirst()
				.orElse(null);

		assertNotNull(
				actual,
				"Встреча " + expected.getUuid() + " не найдена в списке за выбранный день"
		);
		assertNotNull(actual.getPatient(), "В найденной встрече отсутствует пациент");

		// Проверяем объект именно из ответа GET, а не из ответа на создание
		assertAll(
				() -> assertEquals(
						expected.getPatient().getUuid(),
						actual.getPatient().getUuid(),
						"В списке встреча привязана к другому пациенту"
				),
				() -> assertEquals(
						expectedStart.toInstant().toEpochMilli(),
						actual.getStartDateTime(),
						"startDateTime встречи из списка не совпадает с ожидаемой датой"
				)
		);
	}
}