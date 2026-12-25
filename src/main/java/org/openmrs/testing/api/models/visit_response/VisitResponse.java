package org.openmrs.testing.api.models.visit_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.Link;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class VisitResponse extends BaseModel {

    private String uuid;
    private String display;
    private ReferenceResponse patient;
    private ReferenceResponse visitType;
    private ReferenceResponse indication;
    private ReferenceResponse location;
    private String startDatetime;
    private String stopDatetime;
    private List<ReferenceResponse> encounters;
    private List<Object> attributes;
    private boolean voided;
    private List<Link> links;
    private String resourceVersion;
}
