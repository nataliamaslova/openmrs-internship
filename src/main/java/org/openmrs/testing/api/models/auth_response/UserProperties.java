package org.openmrs.testing.api.models.auth_response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProperties {
    private String defaultLocale;
    private String lastLoginTimestamp;
    private String loginAttempts;
    private String lockoutTimestamp;
    private String patientsVisited;
}
