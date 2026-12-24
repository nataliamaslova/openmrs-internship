package org.openmrs.testing.ui.locators.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selectors.byText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class PatientRegistrationPageLocators {

    private final SelenideElement pageTitle = $$("h4").findBy(exactText("Create new patient"));

    private final SelenideElement givenNameInput = $("#givenName");
    private final SelenideElement middleNameInput = $("#middleName");
    private final SelenideElement familyNameInput = $("#familyName");

    private final SelenideElement maleOption = $("label[for='gender-option-male']");
    private final SelenideElement femaleOption = $("label[for='gender-option-female']");

    private final SelenideElement birthDayInput = $("[data-testid='birthdate'] [data-type='day']");
    private final SelenideElement birthMonthInput = $("[data-testid='birthdate'] [data-type='month']");
    private final SelenideElement birthYearInput = $("[data-testid='birthdate'] [data-type='year']");

    private final SelenideElement address1Input = $("#address1");
    private final SelenideElement cityVillageInput = $("#cityVillage");
    private final SelenideElement countryInput = $("#country");
    private final SelenideElement postalCodeInput = $("#postalCode");

    private final SelenideElement phoneInput = $("#phone");

    private final SelenideElement registerPatientButton = $$("button").findBy(exactText("Register patient"));
    private final SelenideElement registrationSuccessMessage =
            $(byText("New Patient Created"));
}
