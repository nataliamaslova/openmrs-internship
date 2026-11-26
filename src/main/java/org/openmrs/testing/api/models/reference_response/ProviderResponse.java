package org.openmrs.testing.api.models.reference_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProviderResponse {

    private String uuid;
    private String display;
    private String identifier;
    private boolean retired;
}
