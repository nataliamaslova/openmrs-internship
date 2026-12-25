package org.openmrs.testing.ui.patient;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.generators.TestDataFactory;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.ui.BaseUiTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openmrs.testing.api.models.comparison.ModelAssertions.assertThatModels;

@Epic("Patients")
@Feature("Patient registration")
@Tag("ui")
public class PatientRegistrationUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("B-01 UI | Registering a patient with a full set of valid data")
    void registersPatientWithFullValidDataViaUi() {
        var expectedPerson =
                new TestDataFactory(getRequestSpecification()).validPersonWithPhone();

        var name = expectedPerson.getNames().getFirst();

        var homePage = loginAsAdminAtOutpatientClinic();

        homePage.header()
                .openPatientRegistration()
                .fillPatientForm(expectedPerson)
                .registerPatient();

        var patientSteps = new PatientSteps(getRequestSpecification());
        String patientName = name.getGivenName() + " " + name.getFamilyName();

        var patientUuids = patientSteps.findPatientUuids(patientName);

        patientUuids.stream()
                .findFirst()
                .ifPresent(this::registerPatientForCleanup);

        assertThat(patientUuids)
                .as("patient found by the submitted name")
                .hasSize(1);

        String patientUuid = patientUuids.getFirst();

        var savedPatient = patientSteps.getPatient(patientUuid);
        assertThatModels(expectedPerson, savedPatient.getPerson()).match();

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
