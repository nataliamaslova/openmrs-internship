package org.openmrs.testing.api.generators;

import com.github.curiousoddman.rgxgen.RgxGen;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/**
генерация отдельных значений(полей)
 */

public class RandomData {
    private static final Random RANDOM = new Random();

    private static final String ALPHANUMERIC =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final String DIGITS = "0123456789";
    private static final int DEFAULT_STRING_LENGTH = 8;
    private static final String OPENMRS_ID_CHARACTERS = "0123456789ACDEFGHJKLMNPRTUVWXY";

    private RandomData() {
    }

    public static String randomString() {
        return randomAlphanumeric(DEFAULT_STRING_LENGTH);
    }

    public static String randomAlphanumeric(int length) {
        return randomFromCharacters(length, ALPHANUMERIC);
    }

    public static String randomDigits(int length) {
        return randomFromCharacters(length, DIGITS);
    }

    /**
     * minInclusive входит в диапазон, maxExclusive — нет.
     */
    public static int randomInt(int minInclusive, int maxExclusive) {
        return RANDOM.nextInt(minInclusive, maxExclusive);
    }

    /**
     * minInclusive входит в диапазон, maxExclusive — нет.
     */
    public static long randomLong(long minInclusive, long maxExclusive) {
        return RANDOM.nextLong(minInclusive, maxExclusive);
    }

    public static double randomDouble(double minInclusive, double maxExclusive) {
        return RANDOM.nextDouble(minInclusive, maxExclusive);
    }

    public static boolean randomBoolean() {
        return RANDOM.nextBoolean();
    }

    public static String randomEmail() {
        return "qa_"
                + randomAlphanumeric(12).toLowerCase(Locale.ROOT)
                + "@example.com";
    }

    public static String randomPhone() {
        return "+7" + randomDigits(10);
    }

    public static LocalDate randomPastDate() {
        long daysAgo = randomLong(1, 36_500);
        return LocalDate.now().minusDays(daysAgo);
    }

    //Creates patient test data for B-05 with a birthdate more than 140 years ago.
    public static LocalDate randomBirthdateMoreThan140YearsAgo() {
        return LocalDate.now().minusYears(140).minusDays(1);
    }

    /**
     * Завтрашняя дата по UTC: ближайшая дата в будущем.
     * UTC, потому что стенд работает в UTC, и граница не зависит от часового пояса машины
     */
    public static LocalDate tomorrowUtc() {
        return LocalDate.now(ZoneOffset.UTC).plusDays(1);
    }

    public static LocalDateTime randomFutureDateTime() {
        long secondsInFuture = randomLong(
                Duration.ofHours(1).toSeconds(),
                Duration.ofDays(365).toSeconds()
        );

        return LocalDateTime.now().plusSeconds(secondsInFuture);
    }

    public static LocalDateTime randomDateTimeBetween(
            LocalDateTime startInclusive,
            LocalDateTime endExclusive
    ) {
        Objects.requireNonNull(startInclusive, "startInclusive must not be null");
        Objects.requireNonNull(endExclusive, "endExclusive must not be null");

        long seconds = Duration.between(startInclusive, endExclusive).toSeconds();

        if (seconds <= 0) {
            throw new IllegalArgumentException(
                    "endExclusive must be at least one second after startInclusive"
            );
        }

        return startInclusive.plusSeconds(randomLong(0, seconds));
    }

    public static <T> T randomElement(List<T> values) {
        Objects.requireNonNull(values, "values must not be null");

        if (values.isEmpty()) {
            throw new IllegalArgumentException("values must not be empty");
        }

        return values.get(randomInt(0, values.size()));
    }

    public static String randomFromRegex(String regex) {
        Objects.requireNonNull(regex, "regex must not be null");
        return new RgxGen(regex).generate();
    }

    public static String randomFromCharacters(int length, String characters) {
        if (length < 0) {
            throw new IllegalArgumentException("length must not be negative");
        }

        StringBuilder result = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int randomIndex = randomInt(0, characters.length());
            result.append(characters.charAt(randomIndex));
        }

        return result.toString();
    }

    public static String randomUUID(){
        return java.util.UUID.randomUUID().toString();
    }

    public static String randomOpenMrsIdentifier(int length) {
        String base = randomFromCharacters(length - 1, OPENMRS_ID_CHARACTERS);
        int alphabetSize = OPENMRS_ID_CHARACTERS.length();
        int sum = 0;
        int multiplier = 2;

        for (int i = base.length() - 1; i >= 0; i--) {
            int position = OPENMRS_ID_CHARACTERS.indexOf(base.charAt(i));
            int weighted = position * multiplier;
            sum += weighted / alphabetSize + weighted % alphabetSize;
            multiplier = multiplier == 2 ? 1 : 2;
        }

        int checkPosition = (alphabetSize - sum % alphabetSize) % alphabetSize;
        return base + OPENMRS_ID_CHARACTERS.charAt(checkPosition);
    }
}
