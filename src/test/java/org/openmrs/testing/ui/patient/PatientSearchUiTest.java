package org.openmrs.testing.ui.patient;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;
import org.openmrs.testing.ui.pages.PatientChartPage;

import java.util.Map;

import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.openmrs.testing.api.constants.TestMessages.SEARCH_QUERY_MESSAGE;

@Epic("Patients")
@Feature("Patient search")
@Tag("ui")
public class PatientSearchUiTest extends BaseUiTest {
    private static final String SEARCH_BY_NAME = "name";
    private static final String SEARCH_BY_ID = "OpenMRS ID";
    private static final String PATIENT_CHART_PATH = "/patient/%s/chart/";

    @ParameterizedTest(name = "Find patient by {0}")
    @ValueSource(strings = {SEARCH_BY_NAME, SEARCH_BY_ID})
    @Tag("P1")
    @Tag("positive")
    @Severity(SeverityLevel.CRITICAL)
    @PatientSession
    @DisplayName("B-11 UI | Find a patient immediately after registration")
    void findsNewlyRegisteredPatient(String searchBy) {
        String patientUuid = SessionStorage.getPatient().getUuid();

        PatientSearchData patient = PatientSearchData.load(getRequestSpecification(), patientUuid);

        String query = Map.of(SEARCH_BY_NAME, patient.fullName(), SEARCH_BY_ID, patient.openMrsId()).get(searchBy);

        assertThat(query).as(SEARCH_QUERY_MESSAGE, searchBy).isNotBlank();

        HomePage homePage = loginAsAdminAtOutpatientClinic();

        PatientChartPage chartPage = homePage.header()
                .openPatientSearch()
                .search(query)
                .openPatient(patient.fullName(), patientUuid);

        webdriver().shouldHave(urlContaining(PATIENT_CHART_PATH.formatted(patientUuid)));

        chartPage.shouldDisplayOpenMrsId(patient.openMrsId());
    }
}
