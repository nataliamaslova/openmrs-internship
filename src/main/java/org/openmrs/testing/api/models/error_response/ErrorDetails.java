package org.openmrs.testing.api.models.error_response;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)

public class ErrorDetails {
    private String code;
    private String message;
    private String detail;
    private Map<String, List<FieldError>> fieldErrors;


    public List<FieldError> getBirthdateErrors() {
        if (fieldErrors == null) {
            return List.of();
        }
        return fieldErrors.getOrDefault("birthdate", List.of());

    }
}
