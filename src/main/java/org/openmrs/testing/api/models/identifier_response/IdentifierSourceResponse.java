package org.openmrs.testing.api.models.identifier_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentifierSourceResponse {
    private String uuid;
    private String name;
    private IdentifierTypeResponse identifierType;
}
