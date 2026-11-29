package org.openmrs.testing.api.models.appointment_request;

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
public class RecurringPatternRequest {

    private String type;
    private Integer period;
    private List<String> daysOfWeek;
    private String endDate;
}