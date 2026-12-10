package org.openmrs.testing.storage;

import org.openmrs.testing.api.Concept;
import org.openmrs.testing.api.EncounterType;
import org.openmrs.testing.api.requests.steps.EncounterSteps;

import java.util.EnumMap;
import java.util.Map;

public class ConceptRegistry {
	private final EncounterSteps steps;
	private final Map<Concept, String> cache = new EnumMap<>(Concept.class);

	public ConceptRegistry(EncounterSteps steps) {
		this.steps = steps;
	}

	public String getUuid(Concept concept) {
		return cache.computeIfAbsent(concept,
				c -> steps.getConceptUuid(c.getDisplay()));
	}
}
