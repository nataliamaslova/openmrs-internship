package org.openmrs.testing.api.models.auth_response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionResponse extends BaseModel {
    private boolean authenticated;
    private String locale;
    private List<String> allowedLocales;
    private User user;
    private Object sessionLocation;
    private Provider currentProvider;
}
