package org.openmrs.testing.api.models.visit_request;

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
public class CreateVisitRequest extends BaseModel {

    private String patient;
    private String visitType;
    private String startDatetime;
    private String location;
    private String indication;
    private List<String> encounters;
}
