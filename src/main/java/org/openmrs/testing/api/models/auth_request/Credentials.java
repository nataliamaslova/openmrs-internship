package org.openmrs.testing.api.models.auth_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Credentials extends BaseModel {
    private String username;
    private String password;
}
