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
    /** Ошибки, не привязанные к конкретному полю */
    private List<FieldError> globalErrors;


    /**
     * Все ошибки одной строкой: общее сообщение, ошибки полей ("поле: код текст") и общие ошибки.
     * Нужна, чтобы проверить, что ответ указывает на нужное поле, не завязываясь на формат ключей
     */
    public String describe() {
        StringBuilder text = new StringBuilder(message == null ? "" : message);
        if (fieldErrors != null) {
            fieldErrors.forEach((field, errors) -> errors.forEach(error -> text
                    .append(" | ").append(field).append(": ")
                    .append(error.getCode()).append(" ").append(error.getMessage())));
        }
        if (globalErrors != null) {
            globalErrors.forEach(error -> text
                    .append(" | ").append(error.getCode()).append(" ").append(error.getMessage()));
        }
        return text.toString();
    }

    public List<FieldError> getBirthdateErrors() {
        if (fieldErrors == null) {
            return List.of();
        }
        return fieldErrors.getOrDefault("birthdate", List.of());

    }

    public List<FieldError> getStartDatetimeErrors() {
        if (fieldErrors == null) {
            return List.of();
        }
        return fieldErrors.getOrDefault("startDatetime", List.of());
    }
}
