# Архитектура системы «IT-конференция»

## 1. Приём доклада

Спикер оставляет контакты и подаёт тему с секцией и длительностью. Организатор меняет статус approved после рассмотрения. У обоих одна точка входа. Роли на схеме описывают людей, в API пока нет разграничения прав.

## 2. C4 Context

![Схема контекста в PNG](c4-context.png)

<details>
<summary>Исходный код Mermaid</summary>

```mermaid
flowchart LR
  S(["Спикер"]) -->|Подаёт доклад| C["IT-конференция<br/>Учёт заявок"]
  O(["Организатор"]) -->|Меняет статус| C
  C -.->|Имитация отправки| E["Почтовый сервис<br/>Внешняя система"]
```

</details>

## 3. C4 Container

![Схема контейнеров в PNG](c4-container.png)

<details>
<summary>Исходный код Mermaid</summary>

```mermaid
flowchart TB
  U(["Спикер и организатор"]) -->|HTTP 8080| G["API Gateway · nginx"]
  subgraph B["Внутренняя сеть backend"]
    T["talks-service<br/>Spring Boot · 1 или 2 копии"]
    P["speakers-service<br/>Spring Boot"]
    N["notify-service<br/>Spring Boot"]
    D[("PostgreSQL 16<br/>speakers и talks")]
    R[("Redis 7<br/>список на 30 с")]
    T -->|HTTP · проверка| P
    T -->|POST /notify| N
    P -->|SQL| D
    T -->|SQL| D
    T -->|GET, SET, DEL| R
  end
  G -->|/api/talks| T
  G -->|/api/speakers| P
  G -->|/api/notifications| N
  N -.->|Запись в лог| E["Имитация почты"]
```

</details>

## 4. C4 Component

![Компоненты в PNG](c4-component.png)

<details>
<summary>Исходный код Mermaid</summary>

```mermaid
flowchart TB
  G["nginx"] -->|HTTP| A
  subgraph T["talks-service · Java 21"]
    A["TalkController<br/>Маршруты и проверка полей"]
    A -->|Запросы| J["JdbcTemplate"]
    A -->|Список| R["StringRedisTemplate"]
    A -->|HTTP| C["ConferenceClient<br/>Два RestClient"]
  end
  J -->|SQL| D[("PostgreSQL")]
  R -->|talks:all| K[("Redis")]
  C -->|GET /speakers/id| S["speakers-service"]
  C -->|POST /notify| N["notify-service"]
```

</details>

## 5. Путь запроса

![Последовательность в PNG](request-flow.png)

<details>
<summary>Исходный код Mermaid</summary>

```mermaid
sequenceDiagram
    actor U as Спикер
    participant G as nginx
    participant T as talks
    participant S as speakers
    participant D as PostgreSQL
    participant R as Redis
    participant N as notify
    U->>G: POST /api/talks
    G->>T: POST /talks
    T->>S: GET /speakers/1
    S->>D: SELECT
    D-->>S: Результат
    alt Нет спикера
        S-->>T: 404
        T-->>G: 400
        G-->>U: Проверьте speakerId
    else Спикер найден
        S-->>T: 200
        T->>D: INSERT RETURNING
        D-->>T: Доклад с id
        T->>R: DEL talks:all
        T->>N: POST /notify
        N-->>T: 202
        T-->>G: 201
        G-->>U: Созданный доклад
    end
```

</details>

При тайм-ауте проверки спикера запрос заканчивается кодом 503 до записи. Если отказала почта, запись уже есть в базе. Сервис возвращает 201 и оставляет предупреждение. Автоматической повторной доставки нет.

## 6. Роли компонентов

| Компонент | Технология | Что делает |
|---|---|---|
| gateway | nginx 1.28 | Проверяет путь и частоту, распределяет запросы, снимает префикс /api |
| speakers-service | Java 21, Spring JDBC | Хранит ФИО и телефон, возвращает 404 для неизвестного id |
| talks-service | Java 21, Spring Web | Проверяет автора по HTTP, меняет доклады и сбрасывает кэш |
| notify-service | Java 21, Spring Boot | Принимает сообщения и оставляет последние 100 в памяти |
| db | PostgreSQL 16 | Хранит две таблицы в db_data, не даёт удалить автора доклада |
| redis | Redis 7 | Хранит JSON списка, общий для обеих копий talks |

## 7. Почему Redis

Во время просмотра программы несколько человек запрашивают один список. Первая копия читает таблицу в порядке id и кладёт JSON в talks:all на 30 секунд. Вторая может сразу вернуть его с X-Cache HIT. После POST, PUT и DELETE ключ удаляется. Один доклад всегда читается из базы. Если Redis не отвечает, приложение читает базу. При одновременном обновлении и заполнении кэша список может устареть до истечения TTL.

## 8. Безопасность

- Порт 8080 привязан к loopback. У базы и приложений нет опубликованных портов.
- Сеть backend с internal ограничивает связь снаружи. Шлюз входит также во frontend.
- Права 600 защищают .env от чтения другими обычными пользователями, .gitignore исключает файл из коммитов.
- USER app ограничивает права Java-процессов. В финальном слое нет Maven и исходников.
- Параметры JDBC передаются отдельно от SQL. Поля проверяются до вставки.
- nginx скрывает номер версии, ограничивает частоту и отклоняет неизвестные пути. Внутренний POST /notify через шлюз недоступен.

Стенд рассчитан на локальную проверку с тестовыми данными. Для работы с реальными контактами нужны авторизация, TLS и отдельные права БД.
