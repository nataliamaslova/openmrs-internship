package org.openmrs.testing.ui.patient;

import com.codeborne.selenide.Selenide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.patient_response.PreferredName;
import org.openmrs.testing.api.requests.steps.PatientSteps;
import org.openmrs.testing.common.annotations.PatientSession;
import org.openmrs.testing.storage.SessionStorage;
import org.openmrs.testing.ui.BaseUiTest;
import org.openmrs.testing.ui.pages.HomePage;
import org.openmrs.testing.ui.pages.PatientChartPage;

import java.util.Map;

import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class PatientSearchUiTest extends BaseUiTest {

    @PatientSession
    @ParameterizedTest(name = "Find patient by {0}")
    @ValueSource(strings = {"name", "OpenMRS ID"})
    @DisplayName("B-11 UI | Find a patient immediately after registration")
    @Tag("positive")
    @Tag("critical")
    void findsNewlyRegisteredPatient(String searchBy) {
        //get patient id
        String patientUuid = SessionStorage.getPatient().getUuid();

        PatientSearchData patient = PatientSearchData.load(getRequestSpecification(), patientUuid);

        //текст, который тест введёт в строку поиска
        String query = Map.of("name", patient.fullName(), "OpenMRS ID", patient.openMrsId()).get(searchBy);

        assertThat(query).as("Search query for %s", searchBy).isNotBlank();

        HomePage homePage = loginAsAdminAtOutpatientClinic();

        //открываем карточку зарег-го пациента
        PatientChartPage chartPage = homePage.header()
                .openPatientSearch()
                .search(query)
                .openPatient(patient.fullName(), patientUuid);

        // Verify the chart URL and the OpenMRS ID shown in the patient banner.
        webdriver().shouldHave(urlContaining("/patient/" + patientUuid + "/chart/"));

        chartPage.shouldDisplayOpenMrsId(patient.openMrsId());
    }

    @AfterEach
    void closeBrowser() {
        Selenide.closeWebDriver();
    }
}