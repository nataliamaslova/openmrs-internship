package org.openmrs.testing.ui;

import com.codeborne.selenide.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.openmrs.testing.config.Config;

public class BaseUiTest {

    @BeforeAll
    static void setupUi() {
        Configuration.baseUrl = Config.getProperty("host") + "/spa";
        Configuration.browser = Config.getProperty("browser");
        Configuration.browserSize = Config.getProperty("browserSize");
    }
}
