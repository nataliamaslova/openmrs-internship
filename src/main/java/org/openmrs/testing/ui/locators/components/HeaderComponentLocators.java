package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class HeaderComponentLocators {

    private final SelenideElement addPatientButton = $("[data-tutorial-target='add-patient']");
    private final SelenideElement searchPatientButton = $("[data-testid='searchPatientIcon']");
    private final SelenideElement myAccountButton = $("button[data-tutorial-target='user-settings']");
    private final SelenideElement logoutButton = $$("button").findBy(exactText("Logout"));
}
