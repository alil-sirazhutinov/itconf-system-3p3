# IT-конференция

Организаторы принимают доклады от спикеров и составляют программу по секциям. У заявки есть автор, тема, длительность и признак одобрения.

Сиражутинов Алил Джамалутдинович, группа 3П3.24. Введение в DevSecOps.

[![CI](https://github.com/alil-sirazhutinov/itconf-system-3p3/actions/workflows/ci.yml/badge.svg)](https://github.com/alil-sirazhutinov/itconf-system-3p3/actions/workflows/ci.yml)

## Запуск

Нужны Docker с Compose, Bash, curl и jq. Java 21 и Maven устанавливаются внутри сборочного образа.

```bash
git clone https://github.com/alil-sirazhutinov/itconf-system-3p3.git
cd itconf-system-3p3
./scripts/init-env.sh
docker compose up -d --build --wait
docker compose ps
./scripts/check.sh
```

Скрипт один раз создаёт .env с правами 600 и случайным паролем. Если .env уже есть, он останется без изменений. Можно скопировать .env.example вручную, заполнить DB_PASSWORD и выполнить chmod 600 .env. Для существующего тома нужен пароль, с которым база создана.

Для запуска готовых образов вместо шага сборки выполните:

```bash
docker compose pull
docker compose up -d --no-build --wait
```

| Сервис | Назначение |
|---|---|
| gateway | nginx, единственный вход на 127.0.0.1:8080 |
| speakers-service | CRUD спикеров, таблица speakers |
| talks-service | CRUD докладов, проверка автора, общий кэш и вызов notify |
| notify-service | Журнал последних 100 сообщений в памяти и вывод в лог |
| db | PostgreSQL 16, данные сохраняются в томе db_data |
| redis | Redis 7, список докладов на 30 секунд |

## Проверка

Пример работает и на заполненной базе. Номер спикера берётся из ответа сервера. Для примеров нужен curl с поддержкой --json.

```bash
api=http://localhost:8080/api
speaker=$(curl -fsS --json '{"fullName":"Иван Петров","phone":"101"}' "$api/speakers" | jq -er .id)
body=$(jq -nc --argjson id "$speaker" '{speakerId:$id,title:"Сборка без секретов",section:"DevOps",minutes:25,approved:false}')
curl -fsS --json "$body" "$api/talks" | jq
curl -fsS "$api/notifications" | jq
docker compose logs --tail=5 notify
for i in 1 2; do curl -sD - -o /dev/null "$api/talks" | grep -i x-cache; done
./scripts/check.sh
./scripts/smoke.sh
```

Сначала список читается из PostgreSQL (MISS), затем из Redis (HIT). Сквозной тест сам создаёт и удаляет свои записи. В журнале останутся сообщения. Для обоих ресурсов работают GET и POST коллекции, GET, PUT и DELETE по /api/speakers/{id} или /api/talks/{id}. PUT заменяет запись целиком. Журнал доступен через GET /api/notifications.

Неизвестный спикер при создании доклада даёт 400. Удаление автора с докладом возвращает 409. Если speakers не отвечает, доклад не принимается (503). Сбой notify после записи оставляет предупреждение в логах talks. Вызов POST /notify доступен только внутри сети.

## Балансировка и сохранность

```bash
docker compose up -d --wait --scale talks=2
docker compose restart gateway
sleep 3
for i in 1 2 3 4 5 6; do curl -sD - -o /dev/null localhost:8080/health/talks | grep -i x-upstream; done
docker compose down
docker compose up -d --wait
curl -fsS localhost:8080/api/talks | jq
```

Два адреса в X-Upstream показывают работу двух копий. Обычный down сохраняет базу. Флаг -v удаляет том вместе с данными. Уведомления в памяти при пересоздании контейнера исчезают.

## Документация и образы

- [Схемы C4 и путь запроса](docs/architecture.md), [PNG](docs/), [проверки безопасности](docs/security.md), [конфликт Git](git-conflict.md).
- Docker Hub для amd64 и arm64 — [itconf-speakers:1.0](https://hub.docker.com/r/alil1/itconf-speakers/tags), [itconf-talks:1.0](https://hub.docker.com/r/alil1/itconf-talks/tags), [itconf-notify:1.0](https://hub.docker.com/r/alil1/itconf-notify/tags).
- [GitHub Actions](https://github.com/alil-sirazhutinov/itconf-system-3p3/actions) проверяет Compose и Bash, собирает все три образа, запускает стенд и тесты. Публикация образов выполняется отдельно.

Стенд предназначен для локальной демонстрации. Используйте вымышленные контакты. Проверки прав на одобрение докладов пока нет.

## Портфолио

- Паспорт проекта — [PDF](portfolio/Pasport_proekta_Sirazhutinov.pdf) и [DOCX](portfolio/Pasport_proekta_Sirazhutinov.docx).
- Презентация — [PDF](portfolio/Prezentatsiya_Sirazhutinov.pdf) и [PPTX](portfolio/Prezentatsiya_Sirazhutinov.pptx).
- [Отчёт со скриншотами этапов 0–15](portfolio/Otchet_Sirazhutinov.pdf).
