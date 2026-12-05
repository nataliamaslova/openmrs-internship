package org.openmrs.testing.api.patient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.api.requests.verify.PatientAssertions;

/**
 * Создание, поиск, обновление и архивация пациента.
 * Пациенты создаются через TestEntityManager (entities) и удаляются после теста
 */
public class PatientTest extends BaseApiTest {

    private PatientSteps patientSteps;
    private PatientAssertions patientCheck;

    /** Выполняется после @BeforeEach базового класса: requestSpecification, softly и entities уже созданы */
    @BeforeEach
    void initSteps() {
        patientSteps = new PatientSteps(requestSpecification);
        patientCheck = new PatientAssertions(softly);
    }

    @Test
    @DisplayName("Новый пациент сохраняется и находится по номеру и имени")
    public void createAndValidateNewPatientTest() {
        PatientRequest expectedPatient = patientSteps.prepareNewPatient();
        PatientResponse createdPatient = entities.createPatient(expectedPatient);

        PatientResponse savedPatient = patientSteps.getPatient(createdPatient.getUuid());
        softly.assertThat(savedPatient.getUuid()).isEqualTo(createdPatient.getUuid());
        patientCheck.savedAsRequested(expectedPatient, savedPatient);
        patientCheck.addressSavedAsRequested(expectedPatient, savedPatient);

        String identifier = expectedPatient.getIdentifiers().getFirst().getIdentifier();
        NameRequest name = expectedPatient.getPerson().getNames().getFirst();
        softly.assertThat(patientSteps.findPatientUuids(identifier))
                .as("Поиск по выданному номеру возвращает созданного пациента")
                .contains(createdPatient.getUuid());
        softly.assertThat(patientSteps.findPatientUuids(name.getGivenName() + " " + name.getFamilyName()))
                .as("Поиск по имени возвращает созданного пациента")
                .contains(createdPatient.getUuid());
    }

    @Test
    @DisplayName("Данные пациента обновляются, карточка архивируется через DELETE")
    public void updateAndArchivePatientTest() {
        PatientRequest patientRequest = patientSteps.prepareNewPatient();
        String patientUuid = entities.createPatient(patientRequest).getUuid();
        String patientIdentifier = patientRequest.getIdentifiers().getFirst().getIdentifier();

        PersonUpdateRequest personUpdate = PersonUpdateRequest.builder()
                .gender("M")
                .birthdate("1991-02-03")
                .build();

        PatientResponse updatedPatient = patientSteps.updatePatient(patientUuid, personUpdate);
        softly.assertThat(updatedPatient.getUuid()).isEqualTo(patientUuid);
        softly.assertThat(updatedPatient.isVoided()).isFalse();
        softly.assertThat(updatedPatient.getPerson().getGender()).isEqualTo(personUpdate.getGender());
        softly.assertThat(updatedPatient.getPerson().getBirthdate()).startsWith(personUpdate.getBirthdate());
        softly.assertThat(updatedPatient.getPerson().getPreferredName().getFamilyName())
                .isEqualTo(patientRequest.getPerson().getNames().getFirst().getFamilyName());
        softly.assertThat(updatedPatient.getPerson().getPreferredAddress().getAddress1())
                .isEqualTo(patientRequest.getPerson().getAddresses().getFirst().getAddress1());
        softly.assertThat(updatedPatient.getIdentifiers())
                .extracting(IdentifierResponse::getIdentifier)
                .contains(patientIdentifier);

        patientSteps.deletePatient(patientUuid, "API CRUD test: archive");
        // пациент уже архивирован самим тестом: повторная очистка не нужна
        entities.removePatientFromCleanup(patientUuid);

        PatientResponse archivedPatient = patientSteps.getPatient(patientUuid);
        softly.assertThat(archivedPatient.isVoided()).as("Карточка пациента архивирована").isTrue();
        softly.assertThat(patientSteps.findPatientUuids(patientIdentifier))
                .as("Архивированный пациент отсутствует в обычном поиске")
                .doesNotContain(patientUuid);
    }
}
