package org.openmrs.testing.api.generators;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
случайное заполнение моделей
Эта реализация:
обрабатывает поля superclass'ов;
пропускает служебные поля;
использует RandomData;
поддерживает @GenerateRules;
рекурсивно создаёт вложенные объекты;
создаёт один элемент для List<T>;
поддерживает enum, Date и основные примитивы;
ограничивает глубину рекурсии.
 */
public class RandomModelGenerator {
    private static final int MAX_DEPTH = 10;
    private static final int DEFAULT_LIST_SIZE = 1;

    private RandomModelGenerator() {
    }

    public static <T> T generate(Class<T> clazz) {
        Objects.requireNonNull(clazz, "clazz must not be null");

        try {
            return generateInternal(clazz, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Failed to generate model: " + clazz.getName(),
                    e
            );
        }
    }

    /**
     * Заполняет только поля с @GenerateRules; остальные остаются null,
     * их задаёт вызывающий код. Подходит для моделей со ссылками на другие сущности
     * (например, UserRequest.person), которые случайными значениями заполнять нельзя
     */
    public static <T> T generateByRules(Class<T> clazz) {
        Objects.requireNonNull(clazz, "clazz must not be null");

        try {
            T instance = clazz.getDeclaredConstructor().newInstance();

            for (Field field : getAllFields(clazz)) {
                GenerateRules rules = field.getAnnotation(GenerateRules.class);

                if (rules == null || shouldSkip(field)) {
                    continue;
                }

                field.setAccessible(true);
                field.set(instance, generateFromRegex(rules.regex(), field.getType()));
            }

            return instance;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Failed to generate model: " + clazz.getName(),
                    e
            );
        }
    }

    private static <T> T generateInternal(Class<T> clazz, int depth)
            throws ReflectiveOperationException {

        if (depth > MAX_DEPTH) {
            throw new IllegalStateException(
                    "Maximum generation depth exceeded for: " + clazz.getName()
            );
        }

        T instance = clazz.getDeclaredConstructor().newInstance();

        for (Field field : getAllFields(clazz)) {
            if (shouldSkip(field)) {
                continue;
            }

            field.setAccessible(true);

            Object value;
            GenerateRules rules = field.getAnnotation(GenerateRules.class);

            if (rules != null) {
                value = generateFromRegex(rules.regex(), field.getType());
            } else {
                value = generateRandomValue(field, depth);
            }

            try {
                field.set(instance, value);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(
                        "Failed to set field: "
                                + clazz.getName() + "." + field.getName(),
                        e
                );
            }
        }

        return instance;
    }

    private static List<Field> getAllFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Class<?> currentClass = clazz;

        while (currentClass != null && currentClass != Object.class) {
            fields.addAll(Arrays.asList(currentClass.getDeclaredFields()));
            currentClass = currentClass.getSuperclass();
        }

        return fields;
    }

    private static boolean shouldSkip(Field field) {
        int modifiers = field.getModifiers();

        return Modifier.isStatic(modifiers)
                || Modifier.isFinal(modifiers)
                || field.isSynthetic();
    }

    private static Object generateRandomValue(Field field, int depth)
            throws ReflectiveOperationException {

        Class<?> type = field.getType();

        if (List.class.isAssignableFrom(type)) {
            return generateRandomList(field, depth);
        }

        return generateValueForType(type, depth);
    }

    private static Object generateValueForType(Class<?> type, int depth)
            throws ReflectiveOperationException {

        if (type == String.class) {
            return RandomData.randomString();
        }

        if (type == Integer.class || type == int.class) {
            return RandomData.randomInt(0, 1_000);
        }

        if (type == Long.class || type == long.class) {
            return RandomData.randomLong(0, 1_000_000);
        }

        if (type == Double.class || type == double.class) {
            return RandomData.randomDouble(0, 100);
        }

        if (type == Boolean.class || type == boolean.class) {
            return RandomData.randomBoolean();
        }

        if (Date.class.isAssignableFrom(type)) {
            long millisAgo = RandomData.randomLong(0, 1_000_000_000L);
            return new Date(System.currentTimeMillis() - millisAgo);
        }

        if (type.isEnum()) {
            Object[] values = type.getEnumConstants();
            return values[RandomData.randomInt(0, values.length)];
        }

        return generateInternal(type, depth + 1);
    }

    private static List<Object> generateRandomList(Field field, int depth)
            throws ReflectiveOperationException {

        Class<?> elementType = getListElementType(field);
        List<Object> result = new ArrayList<>(DEFAULT_LIST_SIZE);

        for (int i = 0; i < DEFAULT_LIST_SIZE; i++) {
            Object element = generateValueForType(elementType, depth + 1);
            result.add(element);
        }

        return result;
    }

    private static Class<?> getListElementType(Field field) {
        Type genericType = field.getGenericType();

        if (!(genericType instanceof ParameterizedType parameterizedType)) {
            throw new IllegalArgumentException(
                    "Cannot determine list element type for field: "
                            + field.getName()
            );
        }

        Type[] typeArguments = parameterizedType.getActualTypeArguments();

        if (typeArguments.length != 1
                || !(typeArguments[0] instanceof Class<?> elementType)) {
            throw new IllegalArgumentException(
                    "Unsupported list generic type for field: "
                            + field.getName()
            );
        }

        return elementType;
    }

    private static Object generateFromRegex(String regex, Class<?> type) {
        String value = RandomData.randomFromRegex(regex);

        if (type == String.class) {
            return value;
        }

        if (type == Integer.class || type == int.class) {
            return Integer.valueOf(value);
        }

        if (type == Long.class || type == long.class) {
            return Long.valueOf(value);
        }

        if (type == Double.class || type == double.class) {
            return Double.valueOf(value);
        }

        throw new IllegalArgumentException(
                "@GenerateRules does not support type: " + type.getName()
        );
    }
}
