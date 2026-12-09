package org.openmrs.testing.api.models.patient_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class NameRequest extends BaseModel {
    @GenerateRules(regex = "[A-Za-z0-9]{3,15}$")
    private String givenName;

    @GenerateRules(regex = "[A-Za-z0-9]{3,15}$")
    private String middleName;

    @GenerateRules(regex = "[A-Za-z0-9]{3,15}$")
    private String familyName;
}
