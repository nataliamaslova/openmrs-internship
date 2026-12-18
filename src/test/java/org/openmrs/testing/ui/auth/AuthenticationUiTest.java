package org.openmrs.testing.ui.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmrs.testing.api.models.auth_response.SessionResponse;
import org.openmrs.testing.api.requests.steps.AuthSteps;
import org.openmrs.testing.config.Config;
import org.openmrs.testing.ui.BaseUiTest;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationUiTest extends BaseUiTest {

    @Test
    @Tag("P0")
    @DisplayName("A-01 UI | Валидный пользователь может войти и выйти")
    void validUserCanLoginAndLogout() {
        // ШАГ 1. Войти через UI и открыть главную O3.
        var homePage = loginAsAdminAtOutpatientClinic();

        // API: проверить сессию, полученную браузером после UI-входа.
        String sessionId = browserSessionId();
        AuthSteps auth = new AuthSteps();

        SessionResponse activeSession = auth.sessionInfo(sessionId);

        assertThat(activeSession.isAuthenticated()).isTrue();
        assertThat(activeSession.getUser().getDisplay())
                .isEqualTo(Config.getProperty("admin.username"));

        // ШАГ 2. Выйти через UI.
        homePage.header().logout();

        // API: убедиться, что браузерная сессия завершена.
        SessionResponse endedSession =
                auth.sessionResponse(sessionId).as(SessionResponse.class);

        assertThat(endedSession.isAuthenticated()).isFalse();
        assertThat(auth.probeProtectedResource(sessionId)).isEqualTo(401);
    }
}
