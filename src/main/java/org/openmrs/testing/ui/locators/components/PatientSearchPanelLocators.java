package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class PatientSearchPanelLocators {

    private final SelenideElement searchInput = $("[placeholder='Search for a patient by name or identifier number']");
    private final SelenideElement searchButton = $$("button").findBy(exactText("Search"));
    private final ElementsCollection patientResultLinks = $$("a[href*='/patient/'][href$='/chart/']");
}
