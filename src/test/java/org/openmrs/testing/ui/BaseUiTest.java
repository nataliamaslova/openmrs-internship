package org.openmrs.testing.ui;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.WebDriverRunner;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.constants.AuthorizationConstants;
import org.openmrs.testing.api.specs.RequestsSpecs;
import org.openmrs.testing.common.extensions.PatientSessionExtension;
import org.openmrs.testing.common.extensions.RequestSpecificationProvider;
import org.openmrs.testing.common.extensions.TimingExtension;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.pages.HomePage;
import org.openmrs.testing.ui.pages.LoginPage;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.Cookie;

@ExtendWith(PatientSessionExtension.class)
@ExtendWith(TimingExtension.class)
public class BaseUiTest implements RequestSpecificationProvider {

    private TestEntityManager entityManager;

    @BeforeAll
    static void setupUi() {
        boolean useSelenoid = Boolean.parseBoolean(
                Config.getProperty("selenoid.enabled")
        );

        String uiHost = useSelenoid
                ? Config.getProperty("ui.host")
                : Config.getProperty("host");

        Configuration.baseUrl = uiHost + "/spa";
        Configuration.browser = Config.getProperty("browser");
        Configuration.browserSize = Config.getProperty("browserSize");

        if (useSelenoid) {
            Configuration.remote = Config.getProperty("selenoid.url");
            Configuration.browserVersion = Config.getProperty("browserVersion");

            String browserTimeZone = ZoneId.systemDefault().getId();

            ChromeOptions options = new ChromeOptions();
            options.setCapability("selenoid:options", Map.of(
                    "enableVNC", true,
                    "enableVideo", true,
                    "enableLog", true,
                    "env", List.of("TZ=" + browserTimeZone)
            ));

            Configuration.browserCapabilities = options;
        }
        Configuration.timeout = Long.parseLong(Config.getProperty("ui.timeout"));

        if (useSelenoid) {
            Configuration.remote = Config.getProperty("selenoid.url");
            Configuration.browserVersion = Config.getProperty("browserVersion");

            String browserTimeZone = ZoneId.systemDefault().getId();

            ChromeOptions options = new ChromeOptions();
            options.setCapability("selenoid:options", Map.of(
                    "enableVNC", true,
                    "enableVideo", true,
                    "enableLog", true,
                    "env", List.of("TZ=" + browserTimeZone)
            ));

            Configuration.browserCapabilities = options;
        }

    }

    @BeforeAll
    static void setupAllure() {
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide()
                .screenshots(true)
                .savePageSource(false)
                .includeSelenideSteps(true));
    }

    @Override
    public RequestSpecification getRequestSpecification() {
        return RequestsSpecs.authAdminSpec();
    }

    protected HomePage loginAsAdminAtOutpatientClinic() {
        return new LoginPage()
                .open()
                .login(
                        Config.getProperty("admin.username"),
                        Config.getProperty("admin.password")
                )
                .selectOutpatientClinic();
    }

    @AfterEach
    protected void closeBrowserAfterEach() {
        try {
            if (entityManager != null) {
                entityManager.cleanup();
            }
        } finally {
            Selenide.closeWebDriver();
        }
    }

    protected void registerPatientForCleanup(String patientUuid) {
        if (entityManager == null) {
            entityManager = new TestEntityManager(getRequestSpecification());
        }

        entityManager.registerPatientForCleanup(patientUuid);
    }

    protected void registerAppointmentForCleanup(String appointmentUuid) {
        if (entityManager == null) {
            entityManager = new TestEntityManager(getRequestSpecification());
        }

        entityManager.registerAppointmentForCleanup(appointmentUuid);
    }

    protected void registerVisitForClosure(String visitUuid) {
        if (entityManager == null) {
            entityManager = new TestEntityManager(getRequestSpecification());
        }

        entityManager.registerVisitForClosure(visitUuid);
    }

    protected void registerEncounterForCleanup(String encounterUuid) {
        if (entityManager == null) {
            entityManager = new TestEntityManager(getRequestSpecification());
        }

        entityManager.registerEncounterForCleanup(encounterUuid);
    }

    protected void registerDiagnosisForCleanup(String diagnosisUuid) {
        if (entityManager == null) {
            entityManager = new TestEntityManager(getRequestSpecification());
        }

        entityManager.registerDiagnosisForCleanup(diagnosisUuid);
    }

    protected String browserSessionId() {
        Cookie sessionCookie = WebDriverRunner.getWebDriver()
                .manage()
                .getCookieNamed(AuthorizationConstants.SESSION_COOKIE);

        if (sessionCookie == null || sessionCookie.getValue().isBlank()) {
            throw new IllegalStateException(
                    "Browser session cookie was not created after UI login"
            );
        }

        return sessionCookie.getValue();
    }
}
