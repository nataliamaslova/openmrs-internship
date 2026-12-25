package org.openmrs.testing.api.models.visit_request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateVisitRequest extends BaseModel {

    private String stopDatetime;
}
