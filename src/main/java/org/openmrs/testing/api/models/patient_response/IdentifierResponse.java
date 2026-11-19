package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.reference.ReferenceItemResponse;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentifierResponse {
    private String uuid;
    private String display;
    private String identifier;
    private ReferenceItemResponse identifierType;
    private ReferenceItemResponse location;
    private boolean preferred;
    private List<LinkResponse> links;
}
