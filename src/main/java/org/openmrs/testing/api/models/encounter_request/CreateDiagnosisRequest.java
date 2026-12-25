package org.openmrs.testing.api.models.encounter_request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateDiagnosisRequest extends BaseModel {
    private String patient;
    private String encounter;
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String condition;
    private DiagnosisRequest diagnosis;
    private String certainty;
    private Integer rank;

}
