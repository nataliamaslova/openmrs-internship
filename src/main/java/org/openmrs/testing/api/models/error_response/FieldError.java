package org.openmrs.testing.api.models.error_response;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public  class FieldError {
    /** Код ошибки OpenMRS, например Person.gender.required:
     * стабильнее текста */
    private String code;
    private String message;
    private String code;
}
