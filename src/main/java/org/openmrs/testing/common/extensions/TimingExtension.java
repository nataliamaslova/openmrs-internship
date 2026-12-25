package org.openmrs.testing.common.extensions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Замеряет время выполнения каждого теста и пишет результат в CSV-файл.
 *
 * Файл: ${test.timing.dir:-target/test-timings}/test-timings-<pid>.csv
 * Отдельный файл на каждый JVM-процесс, чтобы форки Surefire (forkCount > 1)
 * не писали в один и тот же файл
 *
 * Потокобезопасно для параллельного запуска JUnit 5
 * (junit.jupiter.execution.parallel.enabled=true)
 */
public class TimingExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(TimingExtension.class);
    private static final String START_NANOS = "startNanos";
    private static final String START_INSTANT = "startInstant";

    private static final String HEADER =
            "start_time,thread,test_class,test_method,display_name,duration_ms,status";

    /** Один файл на JVM; инициализация static-поля потокобезопасна */
    private static final Path REPORT_FILE = initReportFile();

    /** Монитор для записи: строки разных потоков не перемешиваются */
    private static final Object WRITE_LOCK = new Object();

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        // Store привязан к конкретному тесту, поэтому общий HashMap не нужен
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        store.put(START_INSTANT, Instant.now());
        store.put(START_NANOS, System.nanoTime());
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);
        long startNanos = store.remove(START_NANOS, long.class);
        Instant startInstant = store.remove(START_INSTANT, Instant.class);
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        /** Первоначальная версия, по которой выполнен анализ */
//        String status = context.getExecutionException().isPresent() ? "FAILED" : "PASSED";

        /** Обновленная версия, чтобы тесты типа "A-042 Сессия истекает по таймауту" были в корректном статусе */
        String status = context.getExecutionException()
                .map(e -> e instanceof org.opentest4j.TestAbortedException ? "ABORTED" : "FAILED")
                .orElse("PASSED");

        String line = String.join(",",
                startInstant.toString(),
                csv(Thread.currentThread().getName()),
                csv(context.getRequiredTestClass().getName()),
                csv(context.getRequiredTestMethod().getName()),
                csv(context.getDisplayName()),
                Long.toString(durationMs),
                status);

        append(line);
    }

    private static Path initReportFile() {
        try {
            Path dir = Paths.get(System.getProperty("test.timing.dir", "target/test-timings"));
            Files.createDirectories(dir);
            Path file = dir.resolve("test-timings-" + currentPid() + ".csv");
            Files.write(file, Collections.singletonList(HEADER), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create test timing report", e);
        }
    }

    private static void append(String line) {
        synchronized (WRITE_LOCK) {
            try {
                Files.write(REPORT_FILE, Collections.singletonList(line), StandardCharsets.UTF_8,
                        StandardOpenOption.APPEND);
            } catch (IOException e) {
                // Отчёт не должен ронять тест
                System.err.println("TimingExtension: cannot write to " + REPORT_FILE + ": " + e);
            }
        }
    }

    /** Работает и на Java 8; на Java 9+ можно заменить на ProcessHandle.current().pid() */
    private static String currentPid() {
        String jvmName = ManagementFactory.getRuntimeMXBean().getName(); // "12345@hostname"
        int at = jvmName.indexOf('@');
        return at > 0 ? jvmName.substring(0, at) : jvmName;
    }

    /** Экранирование для CSV: display name может содержать запятые и кавычки */
    private static String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
