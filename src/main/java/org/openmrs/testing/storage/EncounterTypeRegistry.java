package org.openmrs.testing.storage;

import org.openmrs.testing.api.EncounterType;
import org.openmrs.testing.api.requests.steps.EncounterSteps;

import java.util.EnumMap;
import java.util.Map;


public class EncounterTypeRegistry {

    private final EncounterSteps steps;
    private final Map<EncounterType, String> cache = new EnumMap<>(EncounterType.class);

    public EncounterTypeRegistry(EncounterSteps steps) {
        this.steps = steps;
    }

    public String getUuid(EncounterType type) {
        return cache.computeIfAbsent(type,
                t -> steps.getEncounterTypeUuid(t.getDisplay()));
    }
}

