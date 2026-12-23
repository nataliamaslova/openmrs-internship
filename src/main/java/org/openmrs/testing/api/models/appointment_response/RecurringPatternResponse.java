package org.openmrs.testing.api.models.appointment_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RecurringPatternResponse {

    private Long id;
    private String frequency;
    private Integer period;
    private Long endDate;
    private String type;
    private List<String> daysOfWeek;
}
