package org.openmrs.testing.api.models.auth_response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Person {
    private String uuid;
    private String display;
    private String resourceVersion;
}