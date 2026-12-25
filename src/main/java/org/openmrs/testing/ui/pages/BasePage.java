package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.pages.components.HeaderComponent;

public abstract class BasePage<T extends BasePage> {

    protected final HeaderComponent header = new HeaderComponent();

    public abstract String url();

    public HeaderComponent header() {
        return header;
    }

    @SuppressWarnings("unchecked")
    public T open() {
        return StepLogger.log("Open page: " + url(), () -> {
            Selenide.open(Configuration.baseUrl + url());
            return (T) this;
        });
    }

    public <T extends BasePage> T getPage(Class<T> pageClass) {
        return Selenide.page(pageClass);
    }
}
