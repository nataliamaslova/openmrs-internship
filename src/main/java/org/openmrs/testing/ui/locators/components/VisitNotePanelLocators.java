package org.openmrs.testing.ui.locators.components;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class VisitNotePanelLocators {

    private final SelenideElement panelTitle =
            $$("[aria-label='Workspace header'] a").findBy(exactText("Add visit note"));
    private final SelenideElement diagnosisSearch = $("#diagnosisSearch");
    private final ElementsCollection diagnosisResults = $$("#diagnosisSearch-results button");
    private final SelenideElement notesInput = $("#additionalNote");
    private final SelenideElement saveButton = $$("button").findBy(exactText("Save and close"));

    public SelenideElement primaryCheckboxLabelForDiagnosis(String diagnosis) {
        return $$("[role='group'][aria-label]")
                .findBy(attribute("aria-label", diagnosis))
                .$("label[for]");
    }
}
