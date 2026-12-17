package org.openmrs.testing.ui.e2e;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.AppointmentsPage;
import org.openmrs.testing.ui.pages.PatientRegistrationPage;
import static com.codeborne.selenide.Selectors.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F03UiTest extends BaseUiTest {

	private final TestDataFactory factory = new TestDataFactory(getRequestSpecification());
	private final PatientSteps patientSteps = new PatientSteps(getRequestSpecification());
	private final AppointmentSteps appointmentSteps = new AppointmentSteps(getRequestSpecification());

	private String createdPatientUuid;

	@AfterEach
	void cleanupCreatedPatient() {
		if (createdPatientUuid != null) {
			patientSteps.deletePatient(createdPatientUuid, "auto-test cleanup");
			createdPatientUuid = null;
		}
	}

	@Test
	@DisplayName("F-3. Путь «пациент не явился»: регистрация → встреча → Missed → визит не создаётся, пациент доступен для повторной записи")
	@Tag("positive")
	public void patientDidNotShow() {
		loginAsAdminAtOutpatientClinic();
		PatientRequest request = factory.validPatientRequest();
		String givenName  = request.getPerson().getNames().get(0).getGivenName();
		String familyName = request.getPerson().getNames().get(0).getFamilyName();
		LocalDate birthDate = LocalDate.parse(request.getPerson().getBirthdate().substring(0, 10));

		// регистрация через Page Object
		new PatientRegistrationPage()
				.open()
				.shouldBeOpened()
				.enterName(givenName, null, familyName)
				.selectGender(request.getPerson().getGender())
				.enterBirthDate(birthDate);
		$(byText("Register patient")).shouldBe(enabled).click();
		$(byText("New Patient Created")).shouldBe(visible);

		// API: пациент создан с теми же данными
		List<String> uuids = patientSteps.findPatientUuids(givenName);
		assertEquals(1, uuids.size(), "Пациент не найден через API");
		createdPatientUuid = uuids.getFirst();

		PatientResponse patient = patientSteps.getPatient(createdPatientUuid);
		assertEquals(familyName, patient.getPerson().getPreferredName().getFamilyName());
		assertEquals(request.getPerson().getGender(), patient.getPerson().getGender());
		assertTrue(patient.getPerson().getBirthdate().startsWith(birthDate.toString()),
				"Дата рождения в БД не совпадает с введённой в UI");

		// встреча → Missed
		LocalDateTime start = LocalDateTime.now().plusDays(1)
				.withHour(10).withMinute(0).withSecond(0).withNano(0);
		AppointmentsPage appointmentsPage = new AppointmentsPage(createdPatientUuid)
				.open().shouldBeOpened();
		createAppointment(appointmentsPage, start, "F-3 auto test");

		appointmentsPage.editAppointment()
				.selectAppointmentStatus(AppointmentConstants.STATUS_MISSED)
				.saveEditedAppointment();

		List<AppointmentResponse> appointments = appointmentSteps.findAllByPatient(createdPatientUuid);
		assertEquals(1, appointments.size());
		assertEquals(AppointmentConstants.STATUS_MISSED, appointments.getFirst().getStatus());

		// визит не создаётся
		assertTrue(patientSteps.getVisits(createdPatientUuid).getList("results").isEmpty(),
				"У пациента со статусом Missed не должно быть визитов");

		// повторная запись возможна
		createAppointment(appointmentsPage, start.plusDays(1), "F-3 rebooking");
		List<String> statuses = appointmentSteps.findAllByPatient(createdPatientUuid)
				.stream().map(AppointmentResponse::getStatus).toList();
		assertEquals(2, statuses.size());
		assertTrue(statuses.containsAll(List.of("Missed", "Scheduled")),
				"Ожидались Missed и Scheduled, фактически: " + statuses);
	}

	private void createAppointment(AppointmentsPage page, LocalDateTime start, String notes) {
		page.addAppointment()
				.selectLocation("Outpatient Clinic")
				.selectService("General Medicine service")
				.selectAppointmentType("Scheduled")
				.setDateTime(start)
				.setDurationMinutes(30)
				.enterNotes(notes)
				.save()
				.shouldHaveAppointment();
	}
}