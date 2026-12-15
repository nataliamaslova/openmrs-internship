package org.openmrs.testing.ui.patient;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.ui.BaseUiTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

public class PatientRegistrationUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("B-01 UI | Регистрация пациента с полными валидными данными")
    void registersPatientWithFullValidDataViaUi() {
        // Подготовить полные валидные данные пациента.
        var expectedPerson =
                new TestDataFactory(getRequestSpecification()).validPersonWithPhone();

        var name = expectedPerson.getNames().getFirst();
        var address = expectedPerson.getAddresses().getFirst();

        // ШАГ 1. Войти через UI и открыть форму регистрации пациента.
        var homePage = loginAsAdminAtOutpatientClinic();

        // ШАГ 2. Заполнить форму полными данными и зарегистрировать пациента.
        homePage.header()
                .openPatientRegistration()
                .enterName(name.getGivenName(), name.getMiddleName(), name.getFamilyName())
                .selectGender(expectedPerson.getGender())
                .enterBirthDate(LocalDate.parse(expectedPerson.getBirthdate()))
                .enterAddress(
                        address.getAddress1(),
                        address.getCityVillage(),
                        address.getCountry(),
                        address.getPostalCode()
                )
                .enterPhone(expectedPerson.getAttributes().getFirst().getValue())
                .registerPatient();

        var patientSteps = new PatientSteps(getRequestSpecification());
        String patientName = name.getGivenName() + " " + name.getFamilyName();

        // API: найти зарегистрированного пациента по имени и получить его UUID.
        var patientUuids = patientSteps.findPatientUuids(patientName);

        patientUuids.stream()
                .findFirst()
                .ifPresent(this::registerPatientForCleanup);

        assertThat(patientUuids)
                .as("patient found by the submitted name")
                .hasSize(1);

        String patientUuid = patientUuids.getFirst();

        // API: получить карточку по UUID и сверить сохранённые данные с отправленными.
        var savedPatient = patientSteps.getPatient(patientUuid);
        assertThatModels(expectedPerson, savedPatient.getPerson()).match();

        // API: проверить, что пациент активен.
        assertThat(savedPatient.isVoided())
                .as("registered patient is active")
                .isFalse();

        assertThat(savedPatient.getPerson().getPreferredName().getMiddleName())
                .isEqualTo(name.getMiddleName());

        String expectedPhone = expectedPerson.getAttributes().getFirst().getValue();
        assertThat(savedPatient.getPerson().getAttributes())
                .anySatisfy(attribute ->
                        assertThat(attribute.getValue()).isEqualTo(expectedPhone));
    }
}
