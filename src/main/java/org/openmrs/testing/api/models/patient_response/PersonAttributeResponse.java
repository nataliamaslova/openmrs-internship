package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.PersonAttributeTypesResponse.AttributeType;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PersonAttributeResponse extends BaseModel {
    private String uuid;
    private AttributeType attributeType;
    private String value;
}

