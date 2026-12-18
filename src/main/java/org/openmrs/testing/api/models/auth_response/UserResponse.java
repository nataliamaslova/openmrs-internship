package org.openmrs.testing.api.models.auth_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.patient_response.Link;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserResponse {

    private String uuid;
    private String display;
    private String username;
    private String systemId;
    private UserProperties userProperties;
    private Person person;
    private List<Object> privileges;
    private List<Role> roles;
    private List<Link> links;
    private String resourceVersion;
}
