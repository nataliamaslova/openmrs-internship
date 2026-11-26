package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generation.TestDataFactory;
import org.openmrs.testing.api.models.appointment_request.AppointmentStatusChangeRequest;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.ReferenceEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.VisitEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

public class VisitsCreationTest extends BaseApiTest {
	private final List<String> createdAppointmentUuids = new ArrayList<>();
	private final List<String> createdPatientUuids = new ArrayList<>();
	private final List<String> createdVisitUuids = new ArrayList<>();
	private static final DateTimeFormatter OPENMRS_DATE_TIME =
			DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

	@AfterEach
	void cleanup() {
		createdVisitUuids.forEach(this::safeEndVisit);                   // 1 — сначала визиты
		createdAppointmentUuids.forEach(this::safeCancelAppointment);    // 2 — потом встречи
		createdPatientUuids.forEach(this::safeDeletePatient);            // 3 — потом пациентов

		createdAppointmentUuids.clear();
		createdPatientUuids.clear();
		createdVisitUuids.clear();
	}

	private void safeCancelAppointment(String uuid) {
		try {
			new AppointmentSteps(requestSpecification).cancelAppointment(uuid);
		} catch (Throwable e) {   // <-- Throwable вместо Exception
			System.err.println("Failed to cancel appointment " + uuid + ": " + e.getMessage());
		}
	}

	private void safeDeletePatient(String uuid) {
		try {
			new PatientSteps(requestSpecification).deletePatient(uuid, "Cleanup");
		} catch (Throwable e) {
			System.err.println("Failed to delete patient " + uuid + ": " + e.getMessage());
		}
	}

	private void safeEndVisit(String uuid) {
		try {
			// 1. GET /visit/{uuid} → берём startDatetime
			VisitResponse visit = new CrudRequester(
					requestSpecification,
					VisitEndpoint.GET_BY_UUID,
					ResponseSpecs.ok()
			).get(uuid).extract().as(VisitResponse.class);

			// 2. stop = start + 30 минут
			ZonedDateTime start = ZonedDateTime.parse(visit.getStartDatetime(), OPENMRS_DATE_TIME);
			String stop = formatDateTime(start.plusMinutes(30));

			// 3. Закрываем
			new VisitSteps(requestSpecification).closeVisit(uuid, stop);
		} catch (Throwable e) {
			System.err.println("Failed to end visit " + uuid + ": " + e.getMessage());
		}
	}


	@Test
	@DisplayName("D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn;")
	@Tag("positive")
	@Tag("critical")
	public void openVisitOnAppointment() {
		// создаем пациента
		TestDataFactory testDataFactory = new TestDataFactory(requestSpecification);
		PatientResponse patientResponse = testDataFactory.createPatient();
		createdPatientUuids.add(patientResponse.getUuid());

		String serviceUuid = getFirstAppointmentServiceUuid();
		String locationUuid = getFirstLocationUuid();
		String visitTypeUuid = getFirstVisitTypeUuid();

		// создаем встречу
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		String visitStart = formatDateTime(sharedStart);

		CreateAppointmentRequest createAppointmentRequest = buildAppointmentRequest(patientResponse.getUuid(),serviceUuid,
				locationUuid, sharedStart, "D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn;");


		AppointmentResponse appointmentResponse = createAppointment(createAppointmentRequest);

		assertEquals("Scheduled", appointmentResponse.getStatus(),
				"Новая встреча должна иметь статус Scheduled");
		// создаем визит
		CreateVisitRequest createVisitRequest = CreateVisitRequest.builder()
				.visitType(visitTypeUuid)
				.patient(patientResponse.getUuid())
				.startDatetime(visitStart)
				.location(locationUuid)
				.build();

		VisitResponse visitResponse = new CrudRequester(requestSpecification,
				VisitEndpoint.CREATE, ResponseSpecs.created())
				.create(createVisitRequest).extract().as(VisitResponse.class);

		createdVisitUuids.add(visitResponse.getUuid());

		String now = ZonedDateTime.now(ZoneOffset.UTC)
				.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"));

		AppointmentStatusChangeRequest appointmentNewStatus = AppointmentStatusChangeRequest.builder()
				.toStatus("CheckedIn")
				.onDate(now)
				.timeZone("Europe/Moscow")
				.build();

		 AppointmentResponse actualAppointment = new ActionRequester(
				 requestSpecification,
				 AppointmentEndpoint.CHANGE_STATUS,
				 ResponseSpecs.ok())
		         .execute(appointmentResponse.getUuid(), appointmentNewStatus)
		         .extract()
				 .as(AppointmentResponse.class);

	 VisitResponse visitResponseAfterChangeStatus = new CrudRequester(requestSpecification, VisitEndpoint.GET_BY_UUID, ResponseSpecs.ok())
			 .get(visitResponse.getUuid()).extract().as(VisitResponse.class);

		// Проверка сохраненных данных
		assertAll(
				() -> assertNotNull(actualAppointment.getPatient(),
						"В ответе status-change отсутствует пациент"),
				() -> assertNotNull(visitResponseAfterChangeStatus.getPatient(),
						"В ответе GET визита отсутствует пациент"),
				() -> assertEquals(
						"CheckedIn", actualAppointment.getStatus(),
						"Статус не совпадает с ожидаемым CheckedIn"),
				() -> assertEquals(
						patientResponse.getUuid(), visitResponse.getPatient().getUuid(),
				"UUIDы пациента не совпадают"),
				() -> assertEquals(
						visitResponse.getPatient().getUuid(), visitResponseAfterChangeStatus.getPatient().getUuid(),
						"UUID пациентов не совпадают"
				),
				() -> assertEquals(visitResponse.getStartDatetime(), visitResponseAfterChangeStatus.getStartDatetime(),
						"Время визитов не совпадает"),
				() -> assertEquals(visitResponse.getVisitType().getUuid(),
						visitResponseAfterChangeStatus.getVisitType().getUuid(),
						"UUID типа визита не совпадает"),
				() -> assertEquals(visitResponse.getUuid(), visitResponseAfterChangeStatus.getUuid(),
					"UUIDы визитов не совпадают"),
				() -> assertEquals(createAppointmentRequest.getStartDateTime(), visitResponseAfterChangeStatus.getStartDatetime(),
						"Время визита и встречи не совпадают"),
				() -> assertEquals(actualAppointment.getPatient().getUuid(), visitResponseAfterChangeStatus.getPatient().getUuid(),
						"UUIDы пациентов не совпадают")
		);

	}

	@Test
	@DisplayName("D-2. Запись результатов приёма (наблюдения, диагноз, назначения) — сохранение")
	@Tag("positive")
	@Tag("critical")
	public void recordingOfResults(){
		// создаем пациента
		// создаем визит
		// создаем Наблюдения (витальные)
		// создаем Visit Note
		// создаем Диагноз
		// создаем Назначения
		// контроль Наблюдений
		// контроль Visit Note
		// контроль Диагноза
		// контроль Назначения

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

	// Метод для извлечения visitTypeUuid
	private String getFirstVisitTypeUuid() {
		List<String> visitTypeUuids = given()
				.spec(requestSpecification)
				.when()
				.get(ReferenceEndpoint.VISIT_TYPES.getUrl())
				.then()
				.spec(ResponseSpecs.ok())
				.extract()
				.jsonPath()
				.getList("results.uuid", String.class);

		assertNotNull(visitTypeUuids, "Сервер не вернул ни одного типа визита");
		assertFalse(visitTypeUuids.isEmpty(), "На стенде не найден ни один тип визита");

		return visitTypeUuids.get(0);
	}

	// Форматирование даты
	private static String formatDateTime(ZonedDateTime dateTime) {
		return OPENMRS_DATE_TIME.format(dateTime);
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


}
