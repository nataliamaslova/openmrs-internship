package org.openmrs.testing.api.models.auth_request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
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
    private String username;
    private String password;
    private PersonRequest person;
}