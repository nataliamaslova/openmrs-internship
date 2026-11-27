package org.openmrs.testing.api.models.auth_response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {
    private String uuid;
    private String display;
    private String name;
    private String resourceVersion;
}
