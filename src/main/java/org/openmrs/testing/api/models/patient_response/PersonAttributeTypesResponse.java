package org.openmrs.testing.api.models.patient_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PersonAttributeTypesResponse extends BaseModel {
    private List<AttributeType> results;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AttributeType {
        private String display;
        private String uuid;
    }
}