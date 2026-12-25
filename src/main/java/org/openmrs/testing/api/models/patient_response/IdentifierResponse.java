package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.identifier_response.IdentifierTypeResponse;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentifierResponse extends BaseModel {
    private String uuid;
    private String display;
    private String identifier;
    private IdentifierTypeResponse identifierType;
    private boolean preferred;
    private List<Link> links;
}
