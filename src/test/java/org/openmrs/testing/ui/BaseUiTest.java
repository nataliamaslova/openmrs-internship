package org.openmrs.testing.ui;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;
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

@ExtendWith(PatientSessionExtension.class)
@ExtendWith(TimingExtension.class)
public class BaseUiTest implements RequestSpecificationProvider {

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
        Selenide.closeWebDriver();
    }
}