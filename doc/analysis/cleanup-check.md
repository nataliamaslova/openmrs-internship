# Проверка очистки тестовых данных на стенде

**Цель:** убедиться, что после прогона тестов на стенде не остаются активные тестовые пользователи, пациенты, встречи и визиты.

**Дата проверки:** 17.12.2026

## Подход

Проверяем прямо в базе стенда, что из созданного во время прогона осталось активным:

1. Запомнить последние ID в таблицах.
2. Запустить `mvn clean test`.
3. Посчитать записи с ID больше запомненных.

## Окружение

- Стенд локальный: `http://localhost:8080/openmrs`, docker compose из `openmrs-distro-referenceapplication`.
- База: сервис `db`, пользователь, пароль и имя базы — `openmrs`.

Подключение к базе (из папки `openmrs-distro-referenceapplication`):

```bash
docker compose exec db mariadb -uopenmrs -popenmrs openmrs
```

## Шаг 1. До прогона: запомнить последние ID

```sql
SELECT (SELECT MAX(patient_id)             FROM patient)             AS p,
       (SELECT MAX(visit_id)               FROM visit)               AS v,
       (SELECT MAX(patient_appointment_id) FROM patient_appointment) AS a,
       (SELECT MAX(user_id)                FROM users)               AS u,
       (SELECT MAX(encounter_id)           FROM encounter)           AS e;
```

## Шаг 2. Прогон тестов

```bash
mvn clean test
```

```text
[WARNING] Tests run: 96, Failures: 0, Errors: 0, Skipped: 6
[INFO] BUILD SUCCESS
[INFO] Total time:  03:34 min
[INFO] Finished at: 2026-12-17T10:21:32+01:00
```

## Шаг 3. После прогона: проверить, что осталось

Подставить записанные числа вместо `P`, `V`, `A`, `U`, `E`:

```sql
SELECT 'patients'     AS entity, COUNT(*) AS created, SUM(voided = 0) AS still_active
  FROM patient WHERE patient_id > P
UNION ALL
SELECT 'visits',       COUNT(*), SUM(voided = 0)
  FROM visit WHERE visit_id > V
UNION ALL
SELECT 'appointments', COUNT(*), SUM(voided = 0 AND status <> 'Cancelled')
  FROM patient_appointment WHERE patient_appointment_id > A
UNION ALL
SELECT 'encounters',   COUNT(*), SUM(voided = 0)
  FROM encounter WHERE encounter_id > E
UNION ALL
SELECT 'users',        COUNT(*), COUNT(*)
  FROM users WHERE user_id > U;
```

**Ожидаемый результат:** в колонке `created` больше нуля (тесты действительно создавали данные), в `still_active` везде 0.

### Как трактовать результат

Очистка в `TestEntityManager` физически удаляет только пользователей:

| Сущность     | Что делает cleanup                       | Что считается «чисто»  |
|--------------|------------------------------------------|------------------------|
| Пациенты     | `DELETE` без purge → `voided = 1`        | неанулированных нет    |
| Визиты       | `DELETE` → `voided = 1`                  | неанулированных нет    |
| Встречи      | `cancelAppointment` → статус `Cancelled` | все отменены           |
| Пользователи | purge, запись удаляется                  | строк нет вообще       |

Поэтому записи в таблицах остаются, и это нормально. Проверяем только, что среди них нет активных.

- **`users: created = 0`** — нормальный результат, а не признак того, что тесты не создавали пользователей. Пользователи удаляются полностью (purge), поэтому записей с новыми ID не остаётся. Значит, очистка пользователей работает.
- **Энкаунтеры** (витальные показатели, диагнозы, заметки) cleanup отдельно не обрабатывает. Если `encounters.still_active > 0`, значит при удалении визита его энкаунтеры не аннулировались.

## Результат

| entity       | created | still_active |
|--------------|--------:|-------------:|
| patients     |      80 |            0 |
| visits       |       9 |            0 |
| appointments |      44 |        **4** |
| encounters   |       5 |            0 |
| users        |       0 |            0 |

Обнаружено **4 утечки по встречам**.

## Поиск источника утечек

Запрос со значением `A` из шага 1:

```sql
SELECT pa.patient_appointment_id,
       pa.uuid,
       pa.status,
       pa.comments,
       s.name                AS service,
       pa.start_date_time,
       pa.date_created,
       pa.date_changed,
       pn.given_name, pn.family_name,
       p.voided              AS patient_voided
  FROM patient_appointment pa
  JOIN patient p                  ON p.patient_id = pa.patient_id
  LEFT JOIN person_name pn        ON pn.person_id = pa.patient_id AND pn.preferred = 1
  LEFT JOIN appointment_service s ON s.appointment_service_id = pa.appointment_service_id
 WHERE pa.patient_appointment_id > A
   AND pa.voided = 0
   AND pa.status <> 'Cancelled'\G
```

Найденные встречи:

| ID   | Статус    | `comments` (тест)                                               | Начало           | Создана          | Пациент аннулирован |
|------|-----------|-----------------------------------------------------------------|------------------|------------------|:-------------------:|
| 2019 | Scheduled | C-11. Назначение встречи архивному пациенту — отказ             | 2026-12-18 10:00 | 2026-12-17 09:18 | да |
| 2038 | Completed | C-10.1 status filter                                            | 2026-12-20 11:00 | 2026-12-17 09:19 | да |
| 2040 | Missed    | C-10.1 status filter                                            | 2026-12-20 13:00 | 2026-12-17 09:19 | да |
| 2045 | Missed    | D-5. Отметка «пациент не явился» — встреча переходит в Missed   | 2026-12-17 09:19 | 2026-12-17 09:19 | да |

<details>
<summary>Полный вывод запроса</summary>

```text
*************************** 1. row ***************************
patient_appointment_id: 2019
                  uuid: 57d904b6-6be3-4ad9-803c-286877083e60
                status: Scheduled
              comments: C-11. Назначение встречи архивному пациенту — отказ
               service: General Medicine service
       start_date_time: 2026-12-18 10:00:00
          date_created: 2026-12-17 09:18:35
          date_changed: NULL
            given_name: 9U4Y6eAHR3f
           family_name: EvCCf
        patient_voided: 1
*************************** 2. row ***************************
patient_appointment_id: 2038
                  uuid: 627467c2-1679-4887-bb7e-a1d59086dcf7
                status: Completed
              comments: C-10.1 status filter
               service: General Medicine service
       start_date_time: 2026-12-20 11:00:00
          date_created: 2026-12-17 09:19:19
          date_changed: NULL
            given_name: sLcK8m
           family_name: VH3cLIxh9ti
        patient_voided: 1
*************************** 3. row ***************************
patient_appointment_id: 2040
                  uuid: 50ab50eb-cd89-4c35-9ddc-294765512b8c
                status: Missed
              comments: C-10.1 status filter
               service: General Medicine service
       start_date_time: 2026-12-20 13:00:00
          date_created: 2026-12-17 09:19:22
          date_changed: NULL
            given_name: mSeNfhGyBO
           family_name: ou2D0KEm
        patient_voided: 1
*************************** 4. row ***************************
patient_appointment_id: 2045
                  uuid: 6e2dbe45-ccfb-4e30-8a74-a543ce8ac780
                status: Missed
              comments: D-5. Отметка «пациент не явился» — встреча переходит в Missed
               service: General Medicine service
       start_date_time: 2026-12-17 09:19:49
          date_created: 2026-12-17 09:19:49
          date_changed: 2026-12-17 09:19:50
            given_name: GmnedpJ1y
           family_name: rqNnje8LhQz
        patient_voided: 1
4 rows in set (0.004 sec)
```

</details>

## Выводы

Очистка в расширениях и `TestEntityManager` в целом работает корректно: очищены 80 пациентов, 9 визитов, 5 энкаунтеров и 40 из 44 встреч.

Утечки встреч дают три теста, их нужно проанализировать:

1. **C-11** — `AppointmentsTest.createAppointmentForArchivePatient()`: встреча в статусе `Scheduled`.
2. **C-10.1** — `AppointmentsUiTest.filtersDailyAppointmentsByStatus()`: встречи в статусах `Missed` и `Completed`.
3. **D-5.1** — `VisitsCreationTest.createVisitAndCheckInMissedAppointment()`: встреча в статусе `Missed`.

Во всех четырёх случаях пациент аннулирован, а его встреча осталась активной. Для каждого теста нужно проверить одно из двух: встречу вообще не пытались отменить, или отмена прошла без ошибки, но статус не изменился (например, если отмена недоступна из статусов `Missed`/`Completed`).
