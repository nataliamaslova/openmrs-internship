package org.openmrs.testing.api.models.comparison;

import org.assertj.core.api.AbstractAssert;
import org.assertj.core.api.SoftAssertions;

import java.util.Objects;

public final class ModelAssertions extends AbstractAssert<ModelAssertions, Object> {

    private static final ModelComparator COMPARATOR = new ModelComparator();

    private final Object expected;

    private ModelAssertions(Object expected, Object actual) {
        super(actual, ModelAssertions.class);
        this.expected = expected;
    }

    public static ModelAssertions assertThatModels(Object expected, Object actual) {
        return new ModelAssertions(expected, actual);
    }

    public ModelAssertions match() {
        if (expected == null) {
            failWithMessage("Expected model must not be null");
        }
        isNotNull();

        ModelComparator.ComparisonResult result = COMPARATOR.compare(expected, actual);
        if (!result.isSuccess()) {
            failWithMessage("%s", result);
        }
        return this;
    }

    public ModelAssertions match(SoftAssertions softly) {
        Objects.requireNonNull(softly, "SoftAssertions must not be null").check(this::match);
        return this;
    }
}
