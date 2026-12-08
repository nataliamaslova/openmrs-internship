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
public class Address extends BaseModel {
    private String address1;
    private String cityVillage;
    private String country;

    @GenerateRules(regex = "[0-9]{6}")
    private String postalCode;
}
