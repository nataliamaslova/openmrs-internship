package org.openmrs.testing.api;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum Concept {
    PULSE("Pulse"),
    ARTERIAL_BLOOD_OXYGEN_SATURATION("Arterial blood oxygen saturation (pulse oximeter)"),
    IRREGULAR_HEARTBEAT("Irregular heartbeat"),
    PULP_AND_PERIAPICAL_TISSUE_DISEASE("Pulp and periapical tissue disease");

    private final String display;

}
