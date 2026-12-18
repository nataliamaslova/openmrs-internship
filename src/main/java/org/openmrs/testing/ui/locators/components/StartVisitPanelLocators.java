package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class StartVisitPanelLocators {

    private final SelenideElement panelTitle =
            $("#omrs-workspaces-container")
                    .$$("*")
                    .findBy(exactText("Start a visit"));

    private final ElementsCollection appointmentRows =
            $$("[role='row']:has(input[type='radio'])");
    private final SelenideElement locationCombobox = $("#location");
    private final ElementsCollection visitTypeLabels = $$("label");
    private final SelenideElement startVisitButton = $$("button").findBy(exactText("Start visit"));
}
