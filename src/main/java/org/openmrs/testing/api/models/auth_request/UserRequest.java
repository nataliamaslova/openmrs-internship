package org.openmrs.testing.api.models.auth_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.generators.GenerateRules;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_request.PersonRequest;

/** Тело запроса POST /user.
 * Пользователь создаётся без ролей: для тестов входа они не нужны
 * */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties
public class UserRequest extends BaseModel {
    @GenerateRules(regex = "qa_auth_[a-z0-9]{8}")
    private String username;

    /** Пароль под политику OpenMRS: от 8 символов, заглавная, строчная, цифра */
    @GenerateRules(regex = "[A-Z][a-z]{3}[0-9]{2}[A-Za-z0-9]{4}")
    private String password;

    private PersonRequest person;
}
