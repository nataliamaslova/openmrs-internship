package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class VisitNotePanelLocators {

    private final SelenideElement panelTitle = $$("h2").findBy(exactText("Add visit note"));
    private final SelenideElement diagnosisSearch = $("#diagnosisSearch");
    private final SelenideElement notesInput = $("#additionalNote");
    private final SelenideElement saveButton = $$("button").findBy(exactText("Save and close"));
}