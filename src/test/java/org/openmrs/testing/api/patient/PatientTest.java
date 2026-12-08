package org.openmrs.testing.api.patient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import java.time.LocalDate;

import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

/**
 * Создание, поиск, обновление и архивация пациента.
 * Данные — из TestDataFactory; пациенты создаются через TestEntityManager (entities)
 * и удаляются после теста
 */
public class PatientTest extends BaseApiTest {

    private TestDataFactory factory;
    private PatientSteps patientSteps;

    /** Выполняется после @BeforeEach базового класса: requestSpecification, softly и entities уже созданы */
    @BeforeEach
    void initSteps() {
        factory = new TestDataFactory(requestSpecification);
        patientSteps = new PatientSteps(requestSpecification);
    }

    @Test
    @DisplayName("Новый пациент сохраняется и находится по номеру и имени")
    public void createAndValidateNewPatientTest() {
        PatientRequest expectedPatient = factory.validPatientRequest();
        PatientResponse createdPatient = entities.createPatient(expectedPatient);

        PatientResponse savedPatient = patientSteps.getPatient(createdPatient.getUuid());
        softly.assertThat(savedPatient.getUuid()).isEqualTo(createdPatient.getUuid());
        softly.assertThat(savedPatient.isVoided()).as("Карточка пациента активна").isFalse();
        assertThatModels(expectedPatient, savedPatient).match(softly);

        String expectedIdentifier = expectedPatient.getIdentifiers().getFirst().getIdentifier();
        NameRequest expectedName = expectedPatient.getPerson().getNames().getFirst();

        softly.assertThat(patientSteps.findPatientUuids(expectedIdentifier))
                .as("Поиск по выданному номеру возвращает созданного пациента")
                .contains(createdPatient.getUuid());
        softly.assertThat(patientSteps.findPatientUuids(
                        expectedName.getGivenName() + " " + expectedName.getFamilyName()))
                .as("Поиск по имени возвращает созданного пациента")
                .contains(createdPatient.getUuid());
    }

    @Test
    @DisplayName("Данные пациента обновляются, карточка архивируется через DELETE")
    public void updateAndArchivePatientTest() {
        PatientRequest patientRequest = factory.validPatientRequest();
        String patientUuid = entities.createPatient(patientRequest).getUuid();
        String patientIdentifier = patientRequest.getIdentifiers().getFirst().getIdentifier();

        // новые значения заведомо отличаются от исходных,
        // иначе успешное обновление не отличить от «ничего не изменилось»
        PersonRequest original = patientRequest.getPerson();
        PersonUpdateRequest personUpdate = PersonUpdateRequest.builder()
                .gender("M".equals(original.getGender()) ? "F" : "M")
                .birthdate(LocalDate.parse(original.getBirthdate()).minusYears(1).toString())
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
