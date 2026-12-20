# IT-конференция

Сиражутинов Алил Джамалутдинович, группа 3П3.24

Введение в DevSecOps

Спикер подаёт доклад, организатор меняет секцию, время выступления и статус заявки.

- speakers-service хранит имена и телефоны спикеров
- talks-service проверяет автора и сохраняет доклады
- notify-service пишет уведомления в лог и хранит последние 100 сообщений в памяти

Вход через nginx на http://localhost:8080. Данные хранятся в PostgreSQL 16, список докладов кэшируется в Redis 7 на 30 секунд.

## Запуск

Нужны Docker Compose, Bash, curl с поддержкой --json, openssl и jq

```bash
git clone https://github.com/alil-sirazhutinov/itconf-system-3p3.git
cd itconf-system-3p3
./scripts/init-env.sh
docker compose up -d --build --wait
docker compose ps
./scripts/check.sh
```

Скрипт init-env.sh создаёт .env со случайным паролем и правами 600. Если файл уже есть, скрипт его не меняет. Сохрани этот пароль для повторного подключения к базе.

Для запуска из Docker Hub вместо локальной сборки

```bash
docker compose pull
docker compose up -d --no-build --wait
```

## Проверка

Номер спикера берём из ответа на первый запрос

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

Первое чтение списка после изменения даёт MISS, второе — HIT. Скрипт smoke.sh сам создаёт и удаляет свои тестовые записи.

- GET и POST для /api/speakers и /api/talks
- GET, PUT и DELETE для отдельной записи по id
- GET /api/notifications для просмотра уведомлений

Если спикера нет, запрос вернёт 400. Если справочник недоступен, вернётся 503. Удалить автора с докладом нельзя (409).

## Две копии сервиса и перезапуск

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

- [Схемы C4 и путь запроса](docs/architecture.md), [PNG](docs/), [проверки безопасности](docs/security.md), [конфликт Git](git-conflict.md)
- Docker Hub для amd64 и arm64 — [itconf-speakers:1.0](https://hub.docker.com/r/alil1/itconf-speakers/tags), [itconf-talks:1.0](https://hub.docker.com/r/alil1/itconf-talks/tags), [itconf-notify:1.0](https://hub.docker.com/r/alil1/itconf-notify/tags)
- [GitHub Actions](https://github.com/alil-sirazhutinov/itconf-system-3p3/actions) проверяет Compose и Bash, собирает все три образа, запускает стенд и тесты. Публикация образов выполняется отдельно.

Для проверки используй вымышленные контакты. В проекте пока нет авторизации.

## Портфолио

- Паспорт проекта — [PDF](portfolio/Pasport_proekta_Sirazhutinov.pdf) и [DOCX](portfolio/Pasport_proekta_Sirazhutinov.docx)
- Презентация — [PDF](portfolio/Prezentatsiya_Sirazhutinov.pdf) и [PPTX](portfolio/Prezentatsiya_Sirazhutinov.pptx)
- [Отчёт со скриншотами этапов 0–15](portfolio/Otchet_Sirazhutinov.pdf)
