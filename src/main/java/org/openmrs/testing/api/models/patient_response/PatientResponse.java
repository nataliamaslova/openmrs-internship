package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PatientResponse extends BaseModel {
    private String uuid;
    private String display;
    private List<IdentifierResponse> identifiers;
    private PersonResponse person;
    private boolean voided;
    private List<Link> links;
    private String resourceVersion;
}
