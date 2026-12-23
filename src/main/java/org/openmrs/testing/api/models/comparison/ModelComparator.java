package org.openmrs.testing.api.models.comparison;

import org.openmrs.testing.api.models.comparison.ModelComparisonConfigLoader.ComparisonMode;
import org.openmrs.testing.api.models.comparison.ModelComparisonConfigLoader.ComparisonRule;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

public final class ModelComparator {

    private static final DateTimeFormatter OFFSET_WITHOUT_COLON = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME).appendOffset("+HHMM", "Z").toFormatter();

    /**
     * Элемент списка в пути: names[0]
     */
    private static final Pattern INDEXED_FIELD = Pattern.compile("(\\w+)\\[(\\d+)]");

    private final ModelComparisonConfigLoader configLoader;

    public ModelComparator() {
        this(new ModelComparisonConfigLoader("model-comparison.properties"));
    }

    public ModelComparator(ModelComparisonConfigLoader configLoader) {
        this.configLoader = Objects.requireNonNull(configLoader);
    }

    public ComparisonResult compare(Object expected, Object actual) {
        return compare(expected, actual, Map.of());
    }

    public ComparisonResult compare(
            Object expected,
            Object actual,
            Map<String, ?> expectedOverrides
    ) {
        Objects.requireNonNull(expected, "Expected model must not be null");
        Objects.requireNonNull(expectedOverrides, "Expected overrides must not be null");

        ComparisonRule rule = configLoader.getRuleFor(expected.getClass());
        if (rule == null) {
            throw new IllegalArgumentException(
                    "No comparison rule for " + expected.getClass().getName()
            );
        }

        for (String field : expectedOverrides.keySet()) {
            boolean isConfigured = rule.fields().stream()
                    .anyMatch(mapping -> mapping.requestField().equals(field));

            if (!isConfigured) {
                throw new IllegalArgumentException(
                        "Expected override field '" + field
                                + "' is not configured for "
                                + rule.requestClass().getSimpleName()
                );
            }
        }

        try {
            Map<String, Object> expectedValues =
                    project(expected, rule, true, expectedOverrides);
            Map<String, Object> actualValues =
                    project(actual, rule, false, Map.of());

            assertThat(actualValues).usingRecursiveComparison()
                    .withStrictTypeChecking()
                    .isEqualTo(expectedValues);
            return new ComparisonResult(null);
        } catch (AssertionError difference) {
            return new ComparisonResult(difference.getMessage());
        }
    }

    private Map<String, Object> project(
            Object model,
            ComparisonRule rule,
            boolean expected
    ) {
        return project(model, rule, expected, Map.of());
    }

    private Map<String, Object> project(
            Object model,
            ComparisonRule rule,
            boolean expected,
            Map<String, ?> expectedOverrides
    ) {
        assertThat(model)
                .as("%s -> %s",
                        rule.requestClass().getSimpleName(),
                        rule.responseClass().getSimpleName())
                .isInstanceOf(expected ? rule.requestClass() : rule.responseClass());

        Map<String, Object> values = new LinkedHashMap<>();

        for (var mapping : rule.fields()) {
            String label = mapping.requestField().equals(mapping.responseField())
                    ? mapping.requestField()
                    : mapping.requestField() + " -> " + mapping.responseField();

            FieldValue field = readPath(
                    model,
                    model.getClass(),
                    expected ? mapping.requestField() : mapping.responseField()
            );

            Type requestType = expected
                    ? field.type()
                    : readPath(null, rule.requestClass(), mapping.requestField()).type();

            Object value = expected
                    && expectedOverrides.containsKey(mapping.requestField())
                    ? expectedOverrides.get(mapping.requestField())
                    : field.value();

            try {
                values.put(
                        label,
                        normalize(value, requestType, expected, mapping.mode())
                );
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "Cannot prepare field '" + label + "' using @"
                                + mapping.mode().name().toLowerCase(Locale.ROOT)
                                + ": " + e.getMessage(),
                        e
                );
            }
        }

        return values;
    }

    private Object normalize(Object value, Type requestType, boolean expected, ComparisonMode mode) {
        if (value == null) {
            return null;
        }
        if (mode == ComparisonMode.INSTANT) {
            return instant(value).truncatedTo(ChronoUnit.MILLIS);
        }
        if (mode == ComparisonMode.DATE) {
            return localDate(value);
        }
        if (mode == ComparisonMode.UNORDERED) {
            assertThat(value).isInstanceOf(Collection.class);
        }
        if (value instanceof Collection<?> items) {
            Type itemType = requestType instanceof ParameterizedType list
                    ? list.getActualTypeArguments()[0] : Object.class;
            var normalized = items.stream()
                    .map(item -> normalize(item, itemType, expected, ComparisonMode.EXACT))
                    .toList();
            if (mode != ComparisonMode.UNORDERED) {
                return normalized;
            }
            Map<Object, Integer> counts = new LinkedHashMap<>();
            normalized.forEach(item -> counts.merge(item, 1, Integer::sum));
            return counts;
        }
        ComparisonRule nestedRule = configLoader.getRuleFor(rawClass(requestType));
        if (nestedRule != null) {
            return project(value, nestedRule, expected);
        }
        if (value instanceof Number number) {
            BigDecimal decimal = new BigDecimal(number.toString()).stripTrailingZeros();
            return decimal.scale() < 0 ? decimal.setScale(0) : decimal;
        }
        return value;
    }

    private static FieldValue readPath(Object model, Class<?> rootType, String path) {
        Object value = model;
        Type type = rootType;
        for (String segment : path.split("\\.", -1)) {
            Matcher indexed = INDEXED_FIELD.matcher(segment);
            boolean isIndexed = indexed.matches();
            String name = isIndexed ? indexed.group(1) : segment;
            Field field = findField(value == null ? rawClass(type) : value.getClass(), name);
            type = field.getGenericType();
            if (value != null) {
                try {
                    field.setAccessible(true);
                    value = field.get(value);
                } catch (IllegalAccessException e) {
                    throw new IllegalArgumentException("Cannot read field path: " + path, e);
                }
            }
            if (isIndexed) {
                // names[0]: тип — тип элемента списка; если элемента нет, значение null
                type = elementType(type);
                if (value != null) {
                    if (!(value instanceof List<?> list)) {
                        throw new IllegalArgumentException("Field '" + name + "' is not a list: " + path);
                    }
                    int index = Integer.parseInt(indexed.group(2));
                    value = index < list.size() ? list.get(index) : null;
                }
            }
        }
        return new FieldValue(value, type);
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // Look for fields inherited from the parent model.
            }
        }
        throw new IllegalArgumentException("Field '" + name + "' not found in " + type.getName());
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> modelClass) {
            return modelClass;
        }
        if (type instanceof ParameterizedType generic) {
            return (Class<?>) generic.getRawType();
        }
        return Object.class;
    }

    private static Type elementType(Type listType) {
        return listType instanceof ParameterizedType list ? list.getActualTypeArguments()[0] : Object.class;
    }

    /**
     * Дата без времени: "1990-01-01" из запроса или "1990-01-01T00:00:00.000+0000" из ответа.
     * Дата берётся в смещении самой строки, чтобы полночь не переехала на соседний день
     */
    private static LocalDate localDate(Object value) {
        return switch (value) {
            case LocalDate date -> date;
            case String text when text.length() == 10 -> LocalDate.parse(text);
            case String text -> offsetDateTime(text).toLocalDate();
            case Date date -> date.toInstant().atOffset(ZoneOffset.UTC).toLocalDate();
            case TemporalAccessor temporal -> LocalDate.from(temporal);
            default -> throw new IllegalArgumentException("Unsupported date value: " + value.getClass().getName());
        };
    }

    private static Instant instant(Object value) {
        return switch (value) {
            case Date date -> date.toInstant();
            case Number milliseconds -> Instant.ofEpochMilli(new BigDecimal(milliseconds.toString()).longValueExact());
            case String text -> offsetDateTime(text).toInstant();
            case TemporalAccessor temporal -> Instant.from(temporal);
            default -> throw new IllegalArgumentException("Unsupported date value: " + value.getClass().getName());
        };
    }

    private static OffsetDateTime offsetDateTime(String text) {
        try {
            return OffsetDateTime.parse(text, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        } catch (DateTimeParseException ignored) {
            return OffsetDateTime.parse(text, OFFSET_WITHOUT_COLON);
        }
    }

    private record FieldValue(Object value, Type type) {
    }

    public record ComparisonResult(String failureMessage) {
        public boolean isSuccess() {
            return failureMessage == null;
        }

        @Override
        public String toString() {
            return isSuccess() ? "All configured model fields match." : failureMessage;
        }
    }
}
