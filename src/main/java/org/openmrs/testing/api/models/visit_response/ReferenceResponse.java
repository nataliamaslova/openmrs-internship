package org.openmrs.testing.api.models.visit_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.Link;

import java.util.List;

// DTO for repeated nested reference objects in the Visit response JSON.
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReferenceResponse extends BaseModel {

    private String uuid;
    private String display;
    private List<Link> links;
}
