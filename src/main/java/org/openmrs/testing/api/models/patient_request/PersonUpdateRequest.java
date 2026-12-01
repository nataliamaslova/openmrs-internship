package org.openmrs.testing.api.models.patient_request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.generators.GenerateRules;
import org.openmrs.testing.api.models.BaseModel;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PersonUpdateRequest extends BaseModel {
    @GenerateRules(regex = "M|F")
    private String gender;
    private String birthdate;
}
