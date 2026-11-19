package org.openmrs.testing.api.models.reference;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReferenceItemResponse {
    private String uuid;
    private String name;
}
