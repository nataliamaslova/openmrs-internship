package org.openmrs.testing.api.visits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.appointment_request.AppointmentStatusChangeRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.encounter_request.CreateEncounterRequest;
import org.openmrs.testing.api.models.encounter_request.EncounterObservationRequest;
import org.openmrs.testing.api.models.encounter_response.EncounterResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_request.CreateVisitRequest;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.skeleton.enums.AppointmentEndpoint;
import org.openmrs.testing.api.requests.skeleton.enums.VisitEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.ActionRequester;
import org.openmrs.testing.api.requests.skeleton.requesters.CrudRequester;
import org.openmrs.testing.api.requests.steps.EncounterSteps;
import org.openmrs.testing.api.requests.steps.VisitSteps;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.annotations.AppointmentSession;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class VisitsCreationTest extends BaseApiTest{

	private String visitTypeUuid;
	private PatientResponse patientResponse;
	private AppointmentResponse appointment;
	private String locationUuid;

	private void loadSessionData() {
		patientResponse = SessionStorage.getPatient();
		appointment = SessionStorage.getAppointment();
		locationUuid = appointment.getLocation().getUuid();
	}

	@BeforeEach
	void setUpReferenceData() {
		visitTypeUuid = entities.getFirstVisitTypeUuid();
	}

	@Test
	@DisplayName("D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn;")
	@Tag("positive")
	@Tag("critical")
	@PatientSession
	@AppointmentSession
	public void openVisitOnAppointment() {
		loadSessionData();

		Long data = appointment.getStartDateTime();
		ZonedDateTime zonedDateTimeAppointment = Instant.ofEpochMilli(data)
						.atZone(ZoneOffset.UTC);
		String visitStart = entities.formatDateTime(zonedDateTimeAppointment);


		assertEquals("Scheduled", appointment.getStatus(),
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
		         .execute(appointment.getUuid(), appointmentNewStatus)
		         .extract()
				 .as(AppointmentResponse.class);

	 VisitResponse visitResponseAfterChangeStatus = new CrudRequester(requestSpecification, VisitEndpoint.GET_BY_UUID, ResponseSpecs.ok())
			 .get(visitResponse.getUuid()).extract().as(VisitResponse.class);

		ZonedDateTime visitDateTime = ZonedDateTime.parse(
				visitResponseAfterChangeStatus.getStartDatetime(),
				DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ")
		);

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
				() -> assertEquals( zonedDateTimeAppointment.toInstant(),
						visitDateTime.toInstant(),
						"Время визита и встречи не совпадают"),
				() -> assertEquals(actualAppointment.getPatient().getUuid(), visitResponseAfterChangeStatus.getPatient().getUuid(),
						"UUIDы пациентов не совпадают")
		);
		

		VisitSteps visitSteps = new VisitSteps(requestSpecification);
		visitSteps.deleteVisit(visitResponse.getUuid(), "Cleanup");

	}

    @Disabled("Тест в процессе разработки: Expected status code <201> but was <400>")
	@Test
	@DisplayName("D-2. Запись результатов приёма (наблюдения, диагноз, назначения) — сохранение")
	@Tag("positive")
	@Tag("critical")
	@PatientSession
	@AppointmentSession
	public void recordingOfResults(){

		// создаем визит
		ZonedDateTime sharedStart = ZonedDateTime.now(ZoneOffset.UTC)
				.plusDays(30 + ThreadLocalRandom.current().nextInt(335))
				.withHour(10)
				.withMinute(0)
				.withSecond(0)
				.withNano(0);

		String forDate = entities.formatDateTime(sharedStart);

		CreateVisitRequest createVisitRequest = CreateVisitRequest.builder()
				.visitType(visitTypeUuid)
				.patient(SessionStorage.getPatient().getUuid())
				.startDatetime(forDate)
				.location(SessionStorage.getAppointment().getLocation().getUuid())
				.build();

		VisitResponse visit = new CrudRequester(requestSpecification,
				VisitEndpoint.CREATE, ResponseSpecs.created())
				.create(createVisitRequest).extract().as(VisitResponse.class);
		// создаем Наблюдения (витальные)
		EncounterSteps encounterSteps = new EncounterSteps(requestSpecification);

		EncounterObservationRequest observationRequest = EncounterObservationRequest.builder()
				.concept("pulse")
				.value(72.0)
				.build();

		CreateEncounterRequest encounterRequestVitals = CreateEncounterRequest.builder()
				.patient(SessionStorage.getPatient().getUuid())
				.visit(visit.getUuid())
				.encounterType(encounterSteps.getEncounterTypeUuid("Vitals"))
				.encounterDatetime(forDate)
				//.location(locationUuid)
				.obs(List.of(observationRequest))
				.build();

		EncounterResponse responseVitals = new EncounterSteps(requestSpecification).createEncounter(encounterRequestVitals);

		assertAll(
				() -> assertEquals(responseVitals.getVisit().getUuid(),visit.getUuid(),
						"UUIDы визитов не совпадают")
		);




		// создаем Visit Note
		// создаем Диагноз
		// создаем Назначения
		// контроль Наблюдений
		// контроль Visit Note
		// контроль Диагноза
		// контроль Назначения

	}



}
