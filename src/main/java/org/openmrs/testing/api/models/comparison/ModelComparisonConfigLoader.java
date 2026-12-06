package org.openmrs.testing.api.models.comparison;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public final class ModelComparisonConfigLoader {

    private final Map<Class<?>, ComparisonRule> rules;

    public ModelComparisonConfigLoader(String resourceName) {
        this(loadProperties(resourceName));
    }

    ModelComparisonConfigLoader(Properties properties) {
        if (properties.isEmpty()) {
            throw new IllegalArgumentException("Model comparison rules must not be empty");
        }

        Map<Class<?>, ComparisonRule> parsedRules = new LinkedHashMap<>();
        for (String requestClassName : properties.stringPropertyNames().stream().sorted().toList()) {
            String definition = properties.getProperty(requestClassName).trim();
            int separator = definition.indexOf(':');
            if (separator <= 0 || separator != definition.lastIndexOf(':')) {
                throw invalidRule(requestClassName, "expected ResponseClass:field mappings");
            }

            Class<?> requestClass = loadClass(requestClassName.trim());
            Class<?> responseClass = loadClass(definition.substring(0, separator).trim());
            String mappings = definition.substring(separator + 1).trim();
            if (mappings.isEmpty()) {
                throw invalidRule(requestClassName, "no fields configured");
            }

            List<FieldMapping> fields = new ArrayList<>();
            Set<String> sourceFields = new HashSet<>();
            for (String pair : mappings.split(",", -1)) {
                String[] sides = pair.trim().split("=", -1);
                if (sides.length > 2 || sides[0].isBlank()) {
                    throw invalidRule(requestClassName, "invalid field mapping: " + pair);
                }

                String requestField = sides[0].trim();
                String target = sides.length == 2 ? sides[1].trim() : requestField;
                String[] targetParts = target.split("@", -1);
                if (targetParts.length > 2 || targetParts[0].isBlank()) {
                    throw invalidRule(requestClassName, "invalid target field: " + target);
                }

                ComparisonMode mode = ComparisonMode.EXACT;
                if (targetParts.length == 2) {
                    mode = switch (targetParts[1].trim()) {
                        case "instant" -> ComparisonMode.INSTANT;
                        case "unordered" -> ComparisonMode.UNORDERED;
                        case "date" -> ComparisonMode.DATE;
                        default -> throw invalidRule(requestClassName,
                                "unknown comparison mode: " + targetParts[1]);
                    };
                }

                if (!sourceFields.add(requestField)) {
                    throw invalidRule(requestClassName, "duplicate source field: " + requestField);
                }
                fields.add(new FieldMapping(requestField, targetParts[0].trim(), mode));
            }

            parsedRules.put(requestClass,
                    new ComparisonRule(requestClass, responseClass, List.copyOf(fields)));
        }
        rules = Map.copyOf(parsedRules);
    }

    public ComparisonRule getRuleFor(Class<?> requestClass) {
        return rules.get(requestClass);
    }

    private static Properties loadProperties(String resourceName) {
        InputStream stream = ModelComparisonConfigLoader.class.getClassLoader()
                .getResourceAsStream(resourceName);
        if (stream == null) {
            throw new IllegalArgumentException("Comparison config not found: " + resourceName);
        }

        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(reader);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load comparison config: " + resourceName, e);
        }
    }

    private static Class<?> loadClass(String className) {
        try {
            return Class.forName(className, false, ModelComparisonConfigLoader.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("Unknown model class in comparison config: " + className, e);
        }
    }

    private static IllegalArgumentException invalidRule(String className, String reason) {
        return new IllegalArgumentException("Invalid comparison rule for " + className + ": " + reason);
    }

    public enum ComparisonMode {
        EXACT, INSTANT, UNORDERED, DATE
    }

    public record FieldMapping(String requestField, String responseField, ComparisonMode mode) {
    }

    public record ComparisonRule(
            Class<?> requestClass,
            Class<?> responseClass,
            List<FieldMapping> fields
    ) {
    }
}
