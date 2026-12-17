# Параллельный запуск тестов: замеры и анализ

> Прогон от 12.12.2026. Источники: `test-timings.csv`, `test-timings-by-worker.csv`.

## Кратко

| Режим                  | Время               | Тестов | Failures | Errors | Skipped |
|------------------------|---------------------|-------:|---------:|-------:|--------:|
| Последовательно        | 1:36                | 87     | 0        | 0      | 6       |
| Параллельно, 5 потоков | 1:04 (~33% быстрее) | 87     | 0        | 0      | 6       |

- **Тесты потокобезопасны.** `SessionStorage` хранит данные в `ThreadLocal`, состояние расширений — в `ExtensionContext.Store`, системные настройки тесты только читают, у Selenide отдельный WebDriver на каждый поток.
- **Параллелизм в основном между классами.** Методы одного класса чаще выполняются на «своём» воркере: ForkJoinPool раздаёт работу через work-stealing, и свободных потоков почти не остаётся.
- **Потоков было больше 5** (до `worker-7`), потому что `parallelism=5` — не жёсткий потолок. Для жёсткого предела нужен `fixed.max-pool-size`.

---

## 1. Конфигурации

### 1.1. Без параллелизма — 01:36 min

```properties
junit.jupiter.execution.parallel.enabled=false
```

<details>
<summary>Вывод Maven</summary>

```text
[INFO] Results:
[INFO]
[WARNING] Tests run: 87, Failures: 0, Errors: 0, Skipped: 6
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  01:36 min
```

</details>

### 1.2. С параллелизмом — 01:04 min

```properties
junit.jupiter.execution.parallel.enabled=true
junit.jupiter.execution.parallel.mode.default=concurrent
junit.jupiter.execution.parallel.config.strategy=fixed
junit.jupiter.execution.parallel.config.fixed.parallelism=5
```

<details>
<summary>Вывод Maven</summary>

```text
[INFO] Results:
[INFO]
[WARNING] Tests run: 87, Failures: 0, Errors: 0, Skipped: 6
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  01:04 min
[INFO] Finished at: 2026-12-12T15:30:11+01:00
[INFO] ------------------------------------------------------------------------
```

</details>

---

## 2. Время выполнения тестов по воркерам

Данные — из `test-timings.csv` и `test-timings-by-worker.csv`. Во втором файле одна строка на воркер, дальше пары `test_method, duration_ms` в порядке старта тестов. Строки разной длины, потому что воркеры выполнили разное число тестов.

| Параметр                    | Значение                                     |
|-----------------------------|----------------------------------------------|
| Часовой пояс                | Варшава (UTC+1)                              |
| Первый старт теста          | 15:29:22.892                                 |
| Последнее завершение        | 15:30:08.953                                 |
| Длительность прогона        | 46.1 с                                       |
| Всего тестов в CSV          | 82 — PASSED: 81, FAILED: 1 ⚠️               |

> [!NOTE]
> Длительность измеряется только для тела теста, без `@BeforeEach`/`@AfterEach` и расширений.

> [!WARNING]
> Единственный FAILED — `A-042 Сессия истекает по таймауту` — на самом деле **пропущен**: его остановил `Assumptions.assumeTrue`, потому что не задан `-Dsession.timeoutSeconds` (отсюда 6 мс). Maven показывает его как Skipped. В CSV нужно исправить статус на `SKIPPED`.

### 2.1. Нагрузка по воркерам

| Воркер    | Тестов | Сумма, мс | Сумма, с | Макс, мс | Первый старт | Последний финиш |
|-----------|-------:|----------:|---------:|---------:|--------------|-----------------|
| worker-1  | 2      | 30 067    | 30.1     | 18 967   | 15:29:26.525 | 15:30:05.005    |
| worker-2  | 12     | 17 778    | 17.8     | 3 020    | 15:29:26.526 | 15:30:08.188    |
| worker-3  | 15     | 21 937    | 21.9     | 5 043    | 15:29:26.533 | 15:30:08.272    |
| worker-4  | 14     | 21 952    | 22.0     | 4 086    | 15:29:26.317 | 15:30:08.953    |
| worker-5  | 22     | 21 751    | 21.8     | 7 539    | 15:29:22.892 | 15:30:08.844    |
| worker-6  | 16     | 20 247    | 20.2     | 7 686    | 15:29:23.166 | 15:30:05.697    |
| worker-7  | 1      | 681       | 0.7      | 681      | 15:30:08.218 | 15:30:08.899    |
| **Итого** | **82** | **134 413** | **134.4** |      |              |                 |

### 2.2. Тесты на каждом воркере

<details>
<summary><b>worker-1</b> — 2 теста, 30 067 мс</summary>

| #  | Старт        | мс     | Статус | Класс                 | Тест                       |
|---:|--------------|-------:|--------|-----------------------|----------------------------|
| 1  | 15:29:26.525 | 18 967 | PASSED | `PatientSearchUiTest` | Find patient by name       |
| 2  | 15:29:53.905 | 11 100 | PASSED | `PatientSearchUiTest` | Find patient by OpenMRS ID |

</details>

<details>
<summary><b>worker-2</b> — 12 тестов, 17 778 мс</summary>

| #  | Старт        | мс    | Статус | Класс                     | Тест |
|---:|--------------|------:|--------|---------------------------|------|
| 1  | 15:29:26.526 | 3 020 | PASSED | `AppointmentCreationTest` | C-01 Creating an appointment for an existing patient |
| 2  | 15:29:33.972 | 1 037 | PASSED | `AppointmentCreationTest` | C-02 Patient double booking warning |
| 3  | 15:29:38.569 | 1 247 | PASSED | `AppointmentCreationTest` | C-03 Concurrent appointment booking |
| 4  | 15:29:44.094 | 1 008 | PASSED | `AppointmentCreationTest` | C-04 Create appointment with past date |
| 5  | 15:29:49.293 | 1 070 | PASSED | `AppointmentCreationTest` | C-05 Appointment service unavailable warning |
| 6  | 15:29:51.610 | 2 574 | PASSED | `PatientValidationTest`   | B-12 \| Edit patient details after registration |
| 7  | 15:29:55.446 | 1 525 | PASSED | `PatientValidationTest`   | Non-standard POSTAL_CODE format: ### |
| 8  | 15:29:58.121 | 1 447 | PASSED | `PatientValidationTest`   | Non-standard EMAIL format: invalid-email |
| 9  | 15:30:00.881 | 1 075 | PASSED | `PatientValidationTest`   | Non-standard PHONE format: abc |
| 10 | 15:30:03.511 | 1 235 | PASSED | `PatientValidationTest`   | Jörg Schäfer |
| 11 | 15:30:05.405 | 0     | PASSED | `VisitsCreationTest`      | D-5. Отметка «пациент не явился» — встреча переходит в Missed |
| 12 | 15:30:05.648 | 2 540 | PASSED | `VisitsCreationTest`      | D-3. Закрытие визита НЕ меняет статус встречи |

</details>

<details>
<summary><b>worker-3</b> — 15 тестов, 21 937 мс</summary>

| #  | Старт        | мс    | Статус | Класс                       | Тест |
|---:|--------------|------:|--------|-----------------------------|------|
| 1  | 15:29:26.533 | 5 043 | PASSED | `AppointmentManagementTest` | C-08 Create seven weekly recurring appointments on Mondays |
| 2  | 15:29:35.850 | 1 483 | PASSED | `AppointmentManagementTest` | C-07 Cancel a scheduled appointment |
| 3  | 15:29:39.250 | 1 622 | PASSED | `AppointmentManagementTest` | C-06 Reschedule an existing appointment |
| 4  | 15:29:42.744 | 461   | PASSED | `PatientValidationTest`     | B-05 \| Reject patient creation when birthdate is more than 140 years ago |
| 5  | 15:29:43.212 | 958   | PASSED | `PatientValidationTest`     | Mary O'Brien |
| 6  | 15:29:45.683 | 2 485 | PASSED | `PatientValidationTest`     | Mary-Jane Smith |
| 7  | 15:29:49.291 | 1 242 | PASSED | `PatientValidationTest`     | François Gagnon |
| 8  | 15:29:51.612 | 633   | PASSED | `PatientValidationTest`     | Anaïs Roy |
| 9  | 15:29:53.023 | 846   | PASSED | `PatientValidationTest`     | Camille D’Amours |
| 10 | 15:29:54.774 | 2 030 | PASSED | `PatientValidationTest`     | Benoît Pelletier |
| 11 | 15:29:57.809 | 694   | PASSED | `PatientValidationTest`     | GIVEN_NAME, length 49 |
| 12 | 15:29:59.938 | 1 377 | PASSED | `PatientValidationTest`     | GIVEN_NAME, length 50 |
| 13 | 15:30:02.730 | 1 080 | PASSED | `PatientValidationTest`     | Jürgen Groß |
| 14 | 15:30:04.813 | 1 249 | PASSED | `PatientValidationTest`     | FAMILY_NAME, length 50 |
| 15 | 15:30:07.538 | 734   | PASSED | `PatientValidationTest`     | POSTAL_CODE, length 49 |

</details>

<details>
<summary><b>worker-4</b> — 14 тестов, 21 952 мс</summary>

| #  | Старт        | мс    | Статус | Класс                   | Тест |
|---:|--------------|------:|--------|-------------------------|------|
| 1  | 15:29:26.317 | 3 392 | PASSED | `AppointmentsTest`      | C-11. Назначение встречи архивному пациенту — отказ |
| 2  | 15:29:30.005 | 2 590 | PASSED | `AppointmentsTest`      | C-09. Встреча без указания врача (только услуга) |
| 3  | 15:29:34.466 | 417   | PASSED | `AppointmentsTest`      | C-11. Назначение встречи несуществующему пациенту — отказ |
| 4  | 15:29:35.102 | 4 086 | PASSED | `AppointmentsTest`      | C-10. Список встреч на день |
| 5  | 15:29:45.812 | 908   | PASSED | `VisitHistoryTest`      | D-06 \| Закрытый визит и результаты доступны в истории |
| 6  | 15:29:49.162 | 1 927 | PASSED | `PatientValidationTest` | B-10 \| Reject an identifier already assigned to another patient |
| 7  | 15:29:51.625 | 929   | PASSED | `PatientValidationTest` | Find patient by name |
| 8  | 15:29:53.768 | 882   | PASSED | `PatientValidationTest` | Find patient by OpenMRS ID |
| 9  | 15:29:56.850 | 1 343 | PASSED | `PatientValidationTest` | Émilie Tremblay |
| 10 | 15:29:59.150 | 922   | PASSED | `PatientValidationTest` | Noël Bouchard |
| 11 | 15:30:01.228 | 1 095 | PASSED | `PatientValidationTest` | Hélène Lefebvre |
| 12 | 15:30:03.647 | 1 147 | PASSED | `PatientValidationTest` | FAMILY_NAME, length 49 |
| 13 | 15:30:05.869 | 1 496 | PASSED | `PatientValidationTest` | ADDRESS_LINE_1, length 254 |
| 14 | 15:30:08.135 | 818   | PASSED | `PatientValidationTest` | PHONE, length 49 |

</details>

<details>
<summary><b>worker-5</b> — 22 теста, 21 751 мс</summary>

| #  | Старт        | мс    | Статус     | Класс                   | Тест |
|---:|--------------|------:|------------|-------------------------|------|
| 1  | 15:29:22.892 | 7 539 | PASSED     | `AuthorizationTest`     | A-04 Повторная аутентификация после завершения сессии |
| 2  | 15:29:33.037 | 1 071 | PASSED     | `AuthorizationTest`     | A-021 Блокировка после превышения допустимого числа неудачных попыток |
| 3  | 15:29:34.876 | 131   | PASSED     | `AuthorizationTest`     | A-01 Логин валидного пользователя |
| 4  | 15:29:36.008 | 599   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: пароль из пробела |
| 5  | 15:29:38.262 | 192   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: верный пароль в другом регистре |
| 6  | 15:29:40.300 | 318   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: верный пароль с пробелом в конце |
| 7  | 15:29:42.624 | 387   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: верный пароль без последнего символа |
| 8  | 15:29:44.090 | 290   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: чужой пароль |
| 9  | 15:29:47.594 | 258   | PASSED     | `AuthorizationTest`     | A-02 Неверный пароль: пустой пароль |
| 10 | 15:29:48.534 | 6     | FAILED ⚠️  | `AuthorizationTest`     | A-042 Сессия истекает по таймауту |
| 11 | 15:29:48.560 | 87    | PASSED     | `AuthorizationTest`     | A-041 Неизвестный идентификатор сессии отклоняется |
| 12 | 15:29:48.653 | 369   | PASSED     | `AuthorizationTest`     | A-011 Логаут валидного пользователя |
| 13 | 15:29:49.067 | 684   | PASSED     | `PatientValidationTest` | ADDRESS_LINE_1, length 255 |
| 14 | 15:29:50.718 | 918   | PASSED     | `PatientValidationTest` | CITY_VILLAGE, length 254 |
| 15 | 15:29:52.062 | 786   | PASSED     | `PatientValidationTest` | CITY_VILLAGE, length 255 |
| 16 | 15:29:54.139 | 953   | PASSED     | `PatientValidationTest` | COUNTRY, length 49 |
| 17 | 15:29:56.850 | 1 343 | PASSED     | `PatientValidationTest` | COUNTRY, length 50 |
| 18 | 15:29:58.920 | 1 112 | PASSED     | `PatientValidationTest` | POSTAL_CODE, length 50 |
| 19 | 15:30:01.230 | 1 216 | PASSED     | `PatientValidationTest` | PHONE, length 50 |
| 20 | 15:30:03.655 | 1 267 | PASSED     | `PatientValidationTest` | EMAIL, length 50 |
| 21 | 15:30:05.896 | 1 572 | PASSED     | `PatientValidationTest` | EMAIL, length 49 |
| 22 | 15:30:08.191 | 653   | PASSED     | `PatientValidationTest` | PATIENT_IDENTIFIER, length 50 |

</details>

<details>
<summary><b>worker-6</b> — 16 тестов, 20 247 мс</summary>

| #  | Старт        | мс    | Статус | Класс                               | Тест |
|---:|--------------|------:|--------|-------------------------------------|------|
| 1  | 15:29:23.166 | 7 686 | PASSED | `PatientTest`                       | Данные пациента обновляются, карточка архивируется через DELETE |
| 2  | 15:29:30.859 | 3 024 | PASSED | `PatientTest`                       | Новый пациент сохраняется и находится по номеру и имени |
| 3  | 15:29:35.684 | 421   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-04 \| Дата рождения в будущем — отказ |
| 4  | 15:29:36.111 | 1 399 | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-02 \| Регистрация только с обязательными полями |
| 5  | 15:29:39.034 | 510   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: пустое имя |
| 6  | 15:29:39.551 | 442   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: нет пола |
| 7  | 15:29:40.002 | 596   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: нет идентификаторов |
| 8  | 15:29:40.605 | 648   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: пустой номер идентификатора |
| 9  | 15:29:41.260 | 388   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: идентификатор без типа |
| 10 | 15:29:41.652 | 586   | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-03 \| Пустое обязательное поле: нет имён |
| 11 | 15:29:42.246 | 1 468 | PASSED | `PatientTestPlanSuite_B01_B04_Test` | B-01 \| Регистрация пациента с полным набором валидных данных |
| 12 | 15:29:48.821 | 1 455 | PASSED | `VisitsCreationTest`                | D-2.3 Запись результатов приёма (назначения) |
| 13 | 15:29:53.021 | 560   | PASSED | `VisitsCreationTest`                | D-2.1 Запись результатов приёма (наблюдения) |
| 14 | 15:29:58.005 | 204   | PASSED | `VisitsCreationTest`                | D-1. Открытие визита по назначенной встрече: отметка о прибытии пациента переводит встречу в CheckedIn |
| 15 | 15:30:01.691 | 329   | PASSED | `VisitsCreationTest`                | D-2.2 Запись результатов приёма (диагноз) |
| 16 | 15:30:05.166 | 531   | PASSED | `VisitsCreationTest`                | D-4. Пересечение визитов |

</details>

<details>
<summary><b>worker-7</b> — 1 тест, 681 мс</summary>

| #  | Старт        | мс  | Статус | Класс                   | Тест |
|---:|--------------|----:|--------|-------------------------|------|
| 1  | 15:30:08.218 | 681 | PASSED | `PatientValidationTest` | PATIENT_IDENTIFIER, length 49 |

</details>

### 2.3. Топ-10 самых долгих тестов

| #  | мс     | Воркер   | Класс                       | Тест |
|---:|-------:|----------|-----------------------------|------|
| 1  | 18 967 | worker-1 | `PatientSearchUiTest`       | Find patient by name |
| 2  | 11 100 | worker-1 | `PatientSearchUiTest`       | Find patient by OpenMRS ID |
| 3  | 7 686  | worker-6 | `PatientTest`               | Данные пациента обновляются, карточка архивируется через DELETE |
| 4  | 7 539  | worker-5 | `AuthorizationTest`         | A-04 Повторная аутентификация после завершения сессии |
| 5  | 5 043  | worker-3 | `AppointmentManagementTest` | C-08 Create seven weekly recurring appointments on Mondays |
| 6  | 4 086  | worker-4 | `AppointmentsTest`          | C-10. Список встреч на день |
| 7  | 3 392  | worker-4 | `AppointmentsTest`          | C-11. Назначение встречи архивному пациенту — отказ |
| 8  | 3 024  | worker-6 | `PatientTest`               | Новый пациент сохраняется и находится по номеру и имени |
| 9  | 3 020  | worker-2 | `AppointmentCreationTest`   | C-01 Creating an appointment for an existing patient |
| 10 | 2 590  | worker-4 | `AppointmentsTest`          | C-09. Встреча без указания врача (только услуга) |

---

## 3. Анализ

### 3.1. Как ForkJoinPool раздаёт тесты

JUnit по умолчанию раздаёт тесты через `ForkJoinPool`. Он работает по принципу **work-stealing**, а не по кругу:

1. Каждый воркер берёт себе класс. Методы класса и вызовы параметризованного теста он кладёт в **свою** очередь.
2. Воркер сам выполняет задачи из своей очереди. Другой поток заберёт («украдёт») задачу, только если ему самому нечего делать.

Поэтому многие классы целиком выполнились на одном воркере — классов было примерно столько же, сколько потоков:

| Класс                                                | Воркер   |
|------------------------------------------------------|----------|
| `AuthorizationTest` (A-01…A-042)                     | worker-5 |
| `AppointmentsTest`                                   | worker-4 |
| `AppointmentCreationTest`                            | worker-2 |
| `AppointmentManagementTest`                          | worker-3 |
| `PatientTest`, `PatientTestPlanSuite_B01_B04_Test`   | worker-6 |

`PatientValidationTest` начал выполняться позже, когда потоки стали освобождаться, и его вызовы разошлись по worker-2…worker-7.

**Итог:** параллельность сейчас в основном между классами, а методы внутри класса обычно идут последовательно на одном воркере.

### 3.2. worker-1 и `PatientSearchUiTest`

worker-1 достались оба вызова UI-теста `PatientSearchUiTest` (19 и 11 с), и всё время он был занят только ими — около 30 с из 46 с прогона.

**Почему вызовы не распараллелились?** Тест разрешено выполнять параллельно, но его второй вызов не забрал ни один свободный поток — свободных не было:

- в 15:29:26 worker-1 взял `PatientSearchUiTest` и положил в свою очередь оба вызова (name и OpenMRS ID);
- worker-2…worker-6 в это время были заняты своими классами и до конца прогона не простаивали;
- поэтому второй вызов дождался, пока worker-1 освободится, и worker-1 выполнил его сам.

**worker-1 не был узким местом.** Второй UI-вызов закончился около 15:30:05, а последние API-тесты на других воркерах — около 15:30:09. Параллельный запуск двух UI-вызовов почти не сократил бы общее время.

**Нужен ли `@Execution(CONCURRENT)` для `PatientSearchUiTest`?** Для конфигурации 1.2 — нет. При `mode.default=concurrent` и без `PER_CLASS`/`MethodOrderer` аннотация ничего не меняет. Сам тест к параллельному запуску готов: в Selenide WebDriver привязан к потоку, каждый вызов получает своего пациента через `@PatientSession`, браузер закрывается в `@AfterEach`. При наличии свободного потока вызовы пойдут одновременно.

### 3.3. Почему потоков больше 5

`parallelism=5` — это **желаемое** число потоков, а не жёсткий потолок. В документации JUnit прямо сказано, что одна только параллельность не означает максимального числа одновременных потоков.

Когда поток блокируется, ForkJoinPool создаёт **компенсирующий** поток. Пример: в `C-03 Concurrent appointment booking` есть свой `ExecutorService`, а ещё есть ожидание `@ResourceLock`. Так появились worker-6 и worker-7 (worker-7 сделал всего один тест в самом конце).

Для fixed-стратегии предел задаётся отдельно через `fixed.max-pool-size`. Значение должно быть не меньше `parallelism`, по умолчанию оно равно `256 + parallelism`. Если нужно ровно N потоков:

```properties
# жёсткий потолок числа потоков
junit.jupiter.execution.parallel.config.fixed.max-pool-size=5
```

При таком потолке заблокированный поток просто временно уменьшает фактическую параллельность. Прогон может стать немного дольше, зато число потоков будет предсказуемым — это важно, например, для нагрузки на стенд OpenMRS.

> [!TIP]
> **Номера в именах потоков.** Простаивающий поток ForkJoinPool может завершиться, и новый получит следующий номер. Поэтому в CSV может встретиться worker-6 и worker-7 даже при потолке 5. Проверять нужно число потоков, работающих **одновременно** (по пересечению интервалов `start_time + duration_ms`), а не количество разных имён.

---
