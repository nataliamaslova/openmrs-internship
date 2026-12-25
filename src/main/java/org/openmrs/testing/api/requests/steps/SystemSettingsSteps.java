package org.openmrs.testing.api.requests.steps;

import io.restassured.specification.RequestSpecification;
import org.openmrs.testing.api.models.systemsettings_response.SystemSettingsResponse;
import org.openmrs.testing.api.requests.skeleton.enums.SystemSettingsEndpoint;
import org.openmrs.testing.api.requests.skeleton.requesters.SearchRequester;
import org.openmrs.testing.api.specs.ResponseSpecs;
import org.openmrs.testing.common.helpers.StepLogger;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.openmrs.testing.api.constants.AuthorizationConstants.DEFAULT_LOCKOUT_ATTEMPTS;
import static org.openmrs.testing.api.constants.AuthorizationConstants.LOCKOUT_SETTING;

/** Чтение настроек стенда. Работает под администратором (adminSpec) */
public class SystemSettingsSteps {

    private final RequestSpecification requestSpecification;

    public SystemSettingsSteps(RequestSpecification requestSpecification) {
        this.requestSpecification = requestSpecification;
    }

    public Optional<String> findValue(String property) {
        return StepLogger.log("Find system setting: " + property, () -> {
            List<SystemSettingsResponse> results = new SearchRequester(
                    requestSpecification, SystemSettingsEndpoint.SEARCH, ResponseSpecs.ok())
                    .search(Map.of("q", property, "v", "full"))
                    .extract().jsonPath().getList("results", SystemSettingsResponse.class);

            return results.stream()
                    .filter(setting -> property.equals(setting.getProperty()))
                    .map(SystemSettingsResponse::getValue)
                    .filter(value -> value != null && !value.isBlank())
                    .findFirst();
        });
    }

    /** Порог блокировки берётся со стенда;
     * если его не удалось прочитать, используется значение по умолчанию */
    public int failedLoginsBeforeLockout() {
        try {
            return findValue(LOCKOUT_SETTING).map(String::trim).map(Integer::parseInt)
                    .orElse(DEFAULT_LOCKOUT_ATTEMPTS);
        } catch (RuntimeException | AssertionError e) {
            return DEFAULT_LOCKOUT_ATTEMPTS;
        }
    }
}
