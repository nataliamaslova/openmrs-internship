package org.openmrs.testing.ui.auth;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;

import org.apache.http.HttpStatus;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.steps.AuthSteps;
import org.openmrs.testing.ui.BaseUiTest;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Authentication")
@Tag("ui")
@Tag("auth")
class AuthenticationUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @Tag("positive")
    @Feature("Login")
    @Feature("Logout")
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("A-01 UI | Logging in and out as a valid user")
    void validUserCanLoginAndLogout() {
        var homePage = loginAsAdminAtOutpatientClinic();

        String sessionId = browserSessionId();
        AuthSteps auth = new AuthSteps();

        SessionResponse activeSession = auth.sessionInfo(sessionId);

        assertThat(activeSession.isAuthenticated()).isTrue();
        assertThat(activeSession.getUser().getDisplay())
                .isEqualTo(ADMIN_USERNAME);

        homePage.header().logout();

        SessionResponse endedSession =
                auth.sessionResponse(sessionId).as(SessionResponse.class);

        assertThat(endedSession.isAuthenticated()).isFalse();
        assertThat(auth.probeProtectedResource(sessionId))
                .isEqualTo(HttpStatus.SC_UNAUTHORIZED);
    }
}
