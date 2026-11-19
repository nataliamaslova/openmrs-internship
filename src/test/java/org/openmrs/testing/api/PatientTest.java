package org.openmrs.testing.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.models.patient_request.AddressRequest;
import org.openmrs.testing.api.models.patient_request.IdentifierRequest;
import org.openmrs.testing.api.models.patient_request.NameRequest;
import org.openmrs.testing.api.models.patient_request.PatientRequest;
import org.openmrs.testing.api.models.patient_request.PersonRequest;
import org.openmrs.testing.api.models.patient_request.PersonUpdateRequest;
import org.openmrs.testing.api.models.patient_response.IdentifierResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PersonResponse;
import org.openmrs.testing.api.models.patient_response.PreferredAddressResponse;
import org.openmrs.testing.api.models.patient_response.PreferredName;
import org.openmrs.testing.api.requests.steps.PatientSteps;

import static org.assertj.core.api.Assertions.assertThat;

public class PatientTest extends BaseApiTest {

    @Test
    @DisplayName("Новый пациент сохраняется и находится по номеру и имени")
    public void createAndValidateNewPatientTest() {
        PatientSteps patientSteps = new PatientSteps(requestSpecification);
        PatientRequest expectedPatient = patientSteps.prepareNewPatient();

        PatientResponse createdPatient = patientSteps.createPatient(expectedPatient);
        assertThat(createdPatient.getUuid()).as("UUID созданного пациента").isNotBlank();

        PatientResponse savedPatient = patientSteps.getPatient(createdPatient.getUuid());
        softy.assertThat(savedPatient.getUuid()).isEqualTo(createdPatient.getUuid());
        softy.assertThat(savedPatient.isVoided()).as("Карточка пациента активна").isFalse();

        PersonRequest expectedPerson = expectedPatient.getPerson();
        PersonResponse savedPerson = savedPatient.getPerson();
        assertThat(savedPerson).as("Данные пациента в сохранённой карточке").isNotNull();
        softy.assertThat(savedPerson.getGender()).isEqualTo(expectedPerson.getGender());
        softy.assertThat(savedPerson.getBirthdate()).startsWith(expectedPerson.getBirthdate());
        softy.assertThat(savedPerson.isBirthdateEstimated()).isEqualTo(expectedPerson.isBirthdateEstimated());
        softy.assertThat(savedPerson.isDead()).isFalse();

        NameRequest expectedName = expectedPerson.getNames().getFirst();
        PreferredName savedName = savedPerson.getPreferredName();
        assertThat(savedName).as("Имя пациента").isNotNull();
        softy.assertThat(savedName.getGivenName()).isEqualTo(expectedName.getGivenName());
        softy.assertThat(savedName.getFamilyName()).isEqualTo(expectedName.getFamilyName());

        AddressRequest expectedAddressRequest = expectedPerson.getAddresses().getFirst();
        PreferredAddressResponse savedAddress = savedPerson.getPreferredAddress();
        assertThat(savedAddress).as("Адрес пациента").isNotNull();
        softy.assertThat(savedAddress.getAddress1()).isEqualTo(expectedAddressRequest.getAddress1());
        softy.assertThat(savedAddress.getCityVillage()).isEqualTo(expectedAddressRequest.getCityVillage());
        softy.assertThat(savedAddress.getCountry()).isEqualTo(expectedAddressRequest.getCountry());
        softy.assertThat(savedAddress.getPostalCode()).isEqualTo(expectedAddressRequest.getPostalCode());

        IdentifierRequest expectedIdentifier = expectedPatient.getIdentifiers().getFirst();
        assertThat(savedPatient.getIdentifiers()).as("Номер пациента").hasSize(1);
        IdentifierResponse savedIdentifier = savedPatient.getIdentifiers().getFirst();
        softy.assertThat(savedIdentifier.getIdentifier()).isEqualTo(expectedIdentifier.getIdentifier());
        assertThat(savedIdentifier.getIdentifierType()).as("Тип номера пациента").isNotNull();
        softy.assertThat(savedIdentifier.getIdentifierType().getUuid())
                .isEqualTo(expectedIdentifier.getIdentifierType());
        softy.assertThat(savedIdentifier.isPreferred()).isTrue();

        softy.assertThat(patientSteps.findPatientUuids(expectedIdentifier.getIdentifier()))
                .as("Поиск по выданному номеру возвращает созданного пациента")
                .contains(createdPatient.getUuid());
        softy.assertThat(patientSteps.findPatientUuids(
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

        PersonUpdateRequest personUpdate = PersonUpdateRequest.builder()
                .gender("M")
                .birthdate("1991-02-03")
                .build();
        String patientIdentifier = patientRequest.getIdentifiers().getFirst().getIdentifier();

        try {
            PatientResponse updatedPatient = patientSteps.updatePatient(patientUuid, personUpdate);
            softy.assertThat(updatedPatient.getUuid()).isEqualTo(patientUuid);
            softy.assertThat(updatedPatient.isVoided()).isFalse();
            softy.assertThat(updatedPatient.getPerson().getGender()).isEqualTo(personUpdate.getGender());
            softy.assertThat(updatedPatient.getPerson().getBirthdate()).startsWith(personUpdate.getBirthdate());
            softy.assertThat(updatedPatient.getPerson().getPreferredName().getFamilyName())
                    .isEqualTo(patientRequest.getPerson().getNames().getFirst().getFamilyName());
            softy.assertThat(updatedPatient.getPerson().getPreferredAddress().getAddress1())
                    .isEqualTo(patientRequest.getPerson().getAddresses().getFirst().getAddress1());
            softy.assertThat(updatedPatient.getIdentifiers())
                    .extracting(IdentifierResponse::getIdentifier)
                    .contains(patientIdentifier);
        } finally {
            patientSteps.deletePatient(patientUuid, "API CRUD test cleanup");
        }

        PatientResponse archivedPatient = patientSteps.getPatient(patientUuid);
        softy.assertThat(archivedPatient.isVoided()).as("Карточка пациента архивирована").isTrue();
        softy.assertThat(patientSteps.findPatientUuids(patientIdentifier))
                .as("Архивированный пациент отсутствует в обычном поиске")
                .doesNotContain(patientUuid);
    }
}
