package org.openmrs.testing.api.models.auth_response;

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
public class Provider {

    private String uuid;
    private String display;
    private List<Link> links;
}
