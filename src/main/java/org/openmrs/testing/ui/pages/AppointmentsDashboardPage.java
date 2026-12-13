package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.ui.locators.pages.AppointmentsDashboardPageLocators;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.codeborne.selenide.CollectionCondition.*;
import static com.codeborne.selenide.Condition.*;

public class AppointmentsDashboardPage extends BasePage<AppointmentsDashboardPage> {
    private final AppointmentsDashboardPageLocators locators = new AppointmentsDashboardPageLocators();

    @Override
    public String url() {
        return "/home/appointments";
    }

    public AppointmentsDashboardPage shouldBeOpened() {
        locators.getAppointmentList().shouldBe(visible);
        return this;
    }

    public AppointmentsDashboardPage selectAppointmentDate(LocalDate appointmentDate) {
        String label = appointmentDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH));

        locators.getDatePickerButton().shouldBe(visible).click();
        locators.getCalendarDays().findBy(attribute("aria-label", label)).shouldBe(visible).click();
        return this;
    }

    public AppointmentsDashboardPage openStatusFilter() {
        locators.getStatusFilterButton().shouldBe(visible).click();
        return this;
    }

    public AppointmentsDashboardPage shouldHaveAppointments() {
        locators.getAppointmentRows().shouldHave(sizeGreaterThan(0));
        return this;
    }

    private String statusUiText(String status) {
        return AppointmentConstants.STATUS_CHECKED_IN.equals(status) ? "Checked in" : status;
    }

    //кликает по статусу: ставит или снимает галочку
    public AppointmentsDashboardPage selectStatus(String status) {
        String uiText = statusUiText(status);
        locators.getStatusOptions()
                .findBy(attribute("aria-label", uiText))
                .shouldBe(visible)
                .click();
        return this;
    }

    //проверяет, что встреча нужного пациента видна и у неё ожидаемый статус.
    public AppointmentsDashboardPage shouldShowCorrectAppointmentStatus(String patientIdentifier, String status) {
        SelenideElement row = locators.getAppointmentRows().findBy(text(patientIdentifier));

        row.shouldBe(visible);
        row.$$(locators.getAppointmentCells())
                .findBy(exactText(statusUiText(status)))
                .shouldBe(visible);
        return this;
    }

    //перебирает все статусы и вызывает первые два метода. Дополнительно проверяет, что остальные тестовые встречи скрылись.
    public AppointmentsDashboardPage shouldFilterAppointmentsByStatuses(List<AppointmentResponse> appointments, List<String> statuses) {
        for (int i = 0; i < statuses.size(); i++) {
            String status = statuses.get(i);
            String patientIdentifier = appointments.get(i).getPatient().getOpenMRSID();

            selectStatus(status);
            shouldShowCorrectAppointmentStatus(patientIdentifier, status);

            for (int j = 0; j < appointments.size(); j++) {
                if (j != i) {
                    String otherPatientIdentifier = appointments.get(j).getPatient().getOpenMRSID();
                    locators.getAppointmentRows().filterBy(text(otherPatientIdentifier)).shouldHave(size(0));
                }
            }

            selectStatus(status);
        }
        return this;
    }

    public AppointmentsDashboardPage sortByAppointmentTime() {
        locators.getAppointmentTimeSortButton().shouldBe(visible).click();
        return this;
    }

    public AppointmentsDashboardPage shouldHaveAppointmentTimeSortDirection(String direction) {
        locators.getAppointmentTimeHeader().shouldHave(attribute("aria-sort", direction));
        return this;
    }

    public AppointmentsDashboardPage shouldHaveAppointmentsInOrder(List<String> patientIdentifiers) {
        ElementsCollection rows = locators.getAppointmentRows().filterBy(matchText(
                "(?s).*(" + patientIdentifiers.stream()
                        .map(Pattern::quote)
                        .collect(Collectors.joining("|")) + ").*"
        ));

        rows.shouldHave(size(patientIdentifiers.size()));

        for (int i = 0; i < patientIdentifiers.size(); i++) {
            rows.get(i).shouldHave(text(patientIdentifiers.get(i)));
        }

        return this;
    }

    public AppointmentsDashboardPage sortByPatientName() {
        locators.getPatientNameSortButton().shouldBe(visible).click();
        return this;
    }
}
