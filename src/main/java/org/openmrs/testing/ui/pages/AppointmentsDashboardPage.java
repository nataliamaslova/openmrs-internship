package org.openmrs.testing.ui.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import org.openmrs.testing.api.constants.AppointmentConstants;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.common.helpers.StepLogger;
import org.openmrs.testing.ui.locators.pages.AppointmentsDashboardPageLocators;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.matchText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.openmrs.testing.ui.locators.pages.AppointmentsDashboardPageLocators.ARIA_LABEL_ATTRIBUTE;

public class AppointmentsDashboardPage extends BasePage<AppointmentsDashboardPage> {
    private final AppointmentsDashboardPageLocators locators = new AppointmentsDashboardPageLocators();
    private static final DateTimeFormatter CALENDAR_MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);

    @Override
    public String url() {
        return "/home/appointments";
    }

    public AppointmentsDashboardPage shouldBeOpened() {
        locators.getAppointmentList().shouldBe(visible);
        return this;
    }

    public AppointmentsDashboardPage selectAppointmentDate(LocalDate appointmentDate) {
        return StepLogger.log("Select appointment date: " + appointmentDate, () -> {
            locators.getDatePickerButton().shouldBe(visible).click();

        String displayedMonth = locators.getCalendarGrid()
                .shouldBe(visible)
                .getAttribute(ARIA_LABEL_ATTRIBUTE);

        YearMonth currentMonth = YearMonth.parse(displayedMonth, CALENDAR_MONTH_FORMAT);
        YearMonth targetMonth = YearMonth.from(appointmentDate);

        long monthDifference = ChronoUnit.MONTHS.between(currentMonth, targetMonth);

        SelenideElement navigationButton = monthDifference >= 0
                ? locators.getNextMonthButton()
                : locators.getPreviousMonthButton();

            int direction = monthDifference >= 0 ? 1 : -1;

            for (long i = 0; i < Math.abs(monthDifference); i++) {
                navigationButton.shouldBe(visible, enabled).click();

                currentMonth = currentMonth.plusMonths(direction);

                locators.getCalendarGrid().shouldHave(
                        attribute(ARIA_LABEL_ATTRIBUTE, currentMonth.format(CALENDAR_MONTH_FORMAT))
                );
            }

            locators.getCalendarDays()
                    .findBy(exactText(String.valueOf(appointmentDate.getDayOfMonth())))
                    .shouldBe(visible, enabled)
                    .click();

            locators.getCalendarGrid().should(disappear);
            return this;
        });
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
        return StepLogger.log("Verify appointment filtering by statuses: " + statuses, () -> {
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
        });
    }

    public AppointmentsDashboardPage sortByAppointmentTime() {
        return StepLogger.log("Sort appointments by appointment time", () -> {
            locators.getAppointmentTimeSortButton().shouldBe(visible).click();
            return this;
        });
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
        return StepLogger.log("Sort appointments by patient name", () -> {
            locators.getPatientNameSortButton().shouldBe(visible).click();
            return this;
        });
    }
}
