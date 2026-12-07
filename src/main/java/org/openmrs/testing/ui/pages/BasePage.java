package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import org.openmrs.testing.ui.pages.components.HeaderComponent;

public abstract class BasePage<T extends BasePage> {

    protected final HeaderComponent header = new HeaderComponent();

    public abstract String url();

    public HeaderComponent header() {
        return header;
    }

    public T open() {
        return Selenide.open(Configuration.baseUrl + url(),
                (Class<T>) this.getClass());
    }

    public <T extends BasePage> T getPage(Class<T> pageClass) {
        return Selenide.page(pageClass);
    }
}
