package org.openmrs.testing.api.patient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.BaseApiTest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

public class PatientTest extends BaseApiTest {

    private final List<String> createdPatientUuids = new ArrayList<>();

    @AfterEach
    public void archiveCreatedPatients() {
        PatientSteps steps = new PatientSteps(requestSpecification);
        for (String uuid : createdPatientUuids) {
            steps.deletePatient(uuid, "API test cleanup");
        }
    }

    @Test
    @DisplayName("Новый пациент сохраняется и находится по номеру и имени")
    public void createAndValidateNewPatientTest() {
        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        PatientRequest expectedPatient = patientSteps.prepareNewPatient();

        PatientResponse createdPatient = patientSteps.createPatient(expectedPatient);
        assertThat(createdPatient.getUuid()).as("UUID созданного пациента").isNotBlank();
        createdPatientUuids.add(createdPatient.getUuid());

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
        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        PatientRequest patientRequest = patientSteps.prepareNewPatient();
        PatientResponse createdPatient = patientSteps.createPatient(patientRequest);
        String patientUuid = createdPatient.getUuid();
        assertThat(patientUuid).as("UUID созданного пациента").isNotBlank();
        createdPatientUuids.add(patientUuid);

        PersonUpdateRequest personUpdate = PersonUpdateRequest.builder()
                .gender("M")
                .birthdate("1991-02-03")
                .build();
        String patientIdentifier = patientRequest.getIdentifiers().getFirst().getIdentifier();

        try {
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
        } finally {
            patientSteps.deletePatient(patientUuid, "API CRUD test cleanup");
            createdPatientUuids.remove(patientUuid);
        }

        PatientResponse archivedPatient = patientSteps.getPatient(patientUuid);
        softly.assertThat(archivedPatient.isVoided()).as("Карточка пациента архивирована").isTrue();
        softly.assertThat(patientSteps.findPatientUuids(patientIdentifier))
                .as("Архивированный пациент отсутствует в обычном поиске")
                .doesNotContain(patientUuid);
    }
}
