package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class LoginLocationPageLocators {

    private final SelenideElement welcomeMessage = $("p[class*='welcomeTitle']");
    private final SelenideElement outpatientClinic = $$("fieldset label").findBy(exactText("Outpatient Clinic"));
    private final SelenideElement confirmLocationButton = $("button[class*='location-picker__confirmButton']");
}
