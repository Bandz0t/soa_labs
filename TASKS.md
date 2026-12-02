# 📋 Бэклог задач: Эпик Лабораторная работа №1 (СОА)

В рамках эпика разработка разделена между двумя AI-агентами:
- **`agy`** (Google Antigravity Agent)
- **`openai`** (OpenAI Agent)

---

## 🚦 Статусы задач
- `TODO` — ожидает взятия в работу
- `IN_PROGRESS` — агент взял задачу в работу (залочил в файле)
- `PR_OPEN` — код написан, создан Pull Request
- `UNDER_REVIEW` — второй агент проводит ревью PR
- `DONE` — получен аппрув, PR смерджен в `epic`

---

## 📊 Матрица задач

| ID | Название задачи | Исполнитель | Ветка | Статус | PR | Зависимости |
| :---: | :--- | :---: | :--- | :---: | :---: | :---: |
| **TASK-01** | Каркас OpenAPI 3.0 и структура каталогов | `agy` | `task/01-openapi-skeleton` | `DONE` | [#1](https://github.com/Bandz0t/soa_labs/pull/1) | - |
| **TASK-02** | XML-схема ошибок `ErrorResponse` и коды HTTP | `openai` | `task/02-error-response-schema` | `DONE` | [#2](https://github.com/Bandz0t/soa_labs/pull/2) | TASK-01 |
| **TASK-03** | Схемы базовых моделей (`Coordinates`, `Location`, `Person`, `MusicGenre`) | `agy` | `task/03-base-domain-schemas` | `DONE` | [#3](https://github.com/Bandz0t/soa_labs/pull/3) | TASK-01 |
| **TASK-04** | Схемы `MusicBand` и `MusicBandInput` с XML-разметкой и валидацией | `openai` | `task/04-musicband-schemas` | `DONE` | [#4](https://github.com/Bandz0t/soa_labs/pull/4) | TASK-03 |
| **TASK-05** | Эндпоинты CRUD: `POST /bands` и `GET /bands/{id}` | `agy` | `task/05-crud-create-read` | `DONE` | [#6](https://github.com/Bandz0t/soa_labs/pull/6) | TASK-04, TASK-02 |
| **TASK-06** | Эндпоинты CRUD: `PUT /bands/{id}` и `DELETE /bands/{id}` | `openai` | `task/06-crud-update-delete` | `DONE` | [#5](https://github.com/Bandz0t/soa_labs/pull/5) | TASK-04, TASK-02 |
| **TASK-07** | Эндпоинт коллекции: `GET /bands` (фильтрация, сортировка, пагинация) | `agy` | `task/07-collection-get-query` | `DONE` | [#7](https://github.com/Bandz0t/soa_labs/pull/7) | TASK-04 |
| **TASK-08** | Спец. операция: `GET /bands/frontmen/unique` | `openai` | `task/08-unique-frontmen` | `DONE` | [#8](https://github.com/Bandz0t/soa_labs/pull/8) | TASK-04 |
| **TASK-09** | Спец. операции: `GET /bands/participants/sum` и `GET /bands/search/by-name-prefix` | `agy` | `task/09-participants-sum-and-prefix` | `DONE` | [#10](https://github.com/Bandz0t/soa_labs/pull/10) | TASK-04 |
| **TASK-10** | Сервис 2: Эндпоинт `POST /grammy/band/{band-id}/participants/remove` | `openai` | `task/10-grammy-remove-participant` | `DONE` | [#9](https://github.com/Bandz0t/soa_labs/pull/9) | TASK-05 |
| **TASK-11** | Сервис 2: Схема награждения и `POST /grammy/band/{band-id}/reward/{genre}` | `agy` | `task/11-grammy-reward-genre` | `DONE` | [#11](https://github.com/Bandz0t/soa_labs/pull/11) | TASK-10 |
| **TASK-12** | Примеры XML-пейлоадов и валидация OpenAPI спецификации линтером | `openai` | `task/12-xml-examples-and-validation` | `DONE` | [#12](https://github.com/Bandz0t/soa_labs/pull/12) | TASK-07, TASK-09, TASK-11 |
| **TASK-13** | Настройка автономного Swagger UI бандла под спецификацию | `agy` | `task/13-swagger-ui-setup` | `DONE` | [#13](https://github.com/Bandz0t/soa_labs/pull/13) | TASK-12 |
| **TASK-14** | Подробные описания методов, тегов и документация операций в Swagger UI | `openai` | `task/14-swagger-docs-enrichment` | `DONE` | [#15](https://github.com/Bandz0t/soa_labs/pull/15) | TASK-13 |
| **TASK-15** | Скрипт автоматического деплоя на Helios (`scripts/deploy-helios.sh`) | `agy` | `task/15-helios-deploy-script` | `DONE` | [#14](https://github.com/Bandz0t/soa_labs/pull/14) | TASK-13 |
| **TASK-16** | Сквозное тестирование развертывания на Helios и финальный отчет | `openai` | `task/16-helios-e2e-review` | `DONE` | [#16](https://github.com/Bandz0t/soa_labs/pull/16) | TASK-15, TASK-14 |

---

## 📝 Детализация задач

### `TASK-01` — Каркас OpenAPI 3.0 и структура каталогов
- **Исполнитель:** `agy`
- **Описание:** Создать базовый файл `openapi/openapi.yaml` (версия 3.0.3), метаинформацию (`info`, `servers`, `tags`, общие настройки безопасности). Подготовить структуру каталогов `openapi/`, `schemas/`, `swagger-ui/`, `scripts/`.
- **Definition of Done (DoD):** Файл `openapi/openapi.yaml` создан, валиден, содержит базовые секции и корневые теги для обоих сервисов.

### `TASK-02` — XML-схема ошибок `ErrorResponse` и коды HTTP
- **Исполнитель:** `openai`
- **Описание:** Описать компонент `ErrorResponse` с полями `code`, `message`, `timestamp`. Настроить сериализацию в XML (корневой элемент `<error>`). Описать стандартные ответы для `400`, `404`, `422`, `500`.
- **DoD:** В секции `components/responses` и `components/schemas` описаны XML-ответы ошибок.

### `TASK-03` — Схемы базовых моделей (`Coordinates`, `Location`, `Person`, `MusicGenre`)
- **Исполнитель:** `agy`
- **Описание:** Описать в OpenAPI компоненты: `Coordinates` (`x` > -620 not null, `y` float), `Location` (`x` Double not null, `y` long, `name` String not null), `Person` (`name` String not null not empty, `weight` Long > 0, `location`), `MusicGenre` (enum: `HIP_HOP`, `SOUL`, `POST_ROCK`, `BRIT_POP`). Включить XML-нотацию.
- **DoD:** Все 4 схемы объявлены в `components/schemas`, содержат все ограничения типов и XML-обертки.

### `TASK-04` — Схемы `MusicBand` и `MusicBandInput` с XML-разметкой и валидацией
- **Исполнитель:** `openai`
- **Описание:** Описать `MusicBand` (включая read-only `id` > 0 и `creationDate` ISO-8601, `numberOfParticipants` > 0, ссылки на `Coordinates`, `Genre`, `Person`) и `MusicBandInput` (для создания/обновления без id/creationDate).
- **DoD:** Схемы `MusicBand` и `MusicBandInput` валидны, корректно оформлены с `<musicBand>` XML-тегом.

### `TASK-05` — Эндпоинты CRUD: `POST /bands` и `GET /bands/{id}`
- **Исполнитель:** `agy`
- **Описание:** Описать путь `POST /bands` (создание, тело XML `MusicBandInput`, возврат `201 Created` с XML `MusicBand` и заголовком `Location`, ошибки 400/422) и `GET /bands/{id}` (параметр `id` в path, возврат 200 с XML `MusicBand` или 404/400).
- **DoD:** Эндпоинты задокументированы, привязаны к тегу `MusicBand Service`, возвращают `application/xml`.

### `TASK-06` — Эндпоинты CRUD: `PUT /bands/{id}` и `DELETE /bands/{id}`
- **Исполнитель:** `openai`
- **Описание:** Описать путь `PUT /bands/{id}` (полное обновление объекта, тело XML `MusicBandInput`, возврат 200/400/404/422) и `DELETE /bands/{id}` (удаление, возврат `204 No Content` или 404/400).
- **DoD:** Эндпоинты описаны с соблюдением RESTful конвенций и XML-сериализации.

### `TASK-07` — Эндпоинт коллекции: `GET /bands` (фильтрация, сортировка, пагинация)
- **Исполнитель:** `agy`
- **Описание:** Описать `GET /bands` со всеми query-параметрами: `page`, `size`, `sort` (поддержка мульти-полей), `filter[field]` для всех полей класса `MusicBand` и вложенных объектов. Ответ: обертка `<musicBands>` со списком элементов и метаданными пагинации.
- **DoD:** Все параметры поиска задокументированы, описана схема ответа `MusicBandListResponse` в XML.

### `TASK-08` — Спец. операция: `GET /bands/frontmen/unique`
- **Исполнитель:** `openai`
- **Описание:** Описать эндпоинт `GET /bands/frontmen/unique` для получения уникальных фронтменов со всей коллекции в формате XML `<frontMen><person>...</person></frontMen>`.
- **DoD:** Эндпоинт задокументирован на отдельном URL, возвращает XML-список уникальных `Person`.

### `TASK-09` — Спец. операции: `GET /bands/participants/sum` и `GET /bands/search/by-name-prefix`
- **Исполнитель:** `agy`
- **Описание:** Описать `GET /bands/participants/sum` (возвращает XML с суммой `numberOfParticipants`) и `GET /bands/search/by-name-prefix` с query-параметром `prefix` (возвращает массив `MusicBand`).
- **DoD:** Оба эндпоинта задокументированы на отдельных URL, с XML-ответами и кодами ошибок.

### `TASK-10` — Сервис 2: Эндпоинт `POST /grammy/band/{band-id}/participants/remove`
- **Исполнитель:** `openai`
- **Описание:** Описать эндпоинт второго сервиса `POST /grammy/band/{band-id}/participants/remove`, выполняющий удаление участника через обращение к Сервису 1. Описать ответы: 200 OK (обновленные данные группы), 404 Not Found, 400 Bad Request.
- **DoD:** Эндпоинт помечен тегом `Grammy Service`, задокументировано взаимодействие с первым сервисом.

### `TASK-11` — Сервис 2: Схема награждения и `POST /grammy/band/{band-id}/reward/{genre}`
- **Исполнитель:** `agy`
- **Описание:** Описать схему награды `GrammyAward` (id, bandId, genre, awardedAt). Описать эндпоинт `POST /grammy/band/{band-id}/reward/{genre}` (создание записи о награде в БД через обращение к Сервису 1).
- **DoD:** Схема и эндпоинт описаны с XML-тегами и кодами 201 Created / 404 / 400.

### `TASK-12` — Примеры XML-пейлоадов и валидация OpenAPI спецификации линтером
- **Исполнитель:** `openai`
- **Описание:** Добавить реалистичные XML-примеры (`examples`) для каждого запроса и ответа. Проверить спецификацию утилитой валидации (например, `@stoplight/spectral-cli` или `swagger-cli`) на соответствие стандарту OpenAPI 3.0.
- **DoD:** Спецификация проходит валидацию без ошибок (0 errors), все схемы имеют XML-примеры.

### `TASK-13` — Настройка автономного Swagger UI бандла под спецификацию
- **Исполнитель:** `agy`
- **Описание:** Создать в каталоге `swagger-ui/` статическую сборку Swagger UI (`index.html`, стили, скрипты), настроенную на загрузку локального `openapi.yaml`.
- **DoD:** Открытие `swagger-ui/index.html` в браузере корректно рендерит интерфейс со всеми эндпоинтами и XML-примерами.

### `TASK-14` — Подробные описания методов, тегов и документация операций в Swagger UI
- **Исполнитель:** `openai`
- **Описание:** Дополнить все операции подробными русскоязычными описаниями бизнес-логики, граничных условий, правил валидации и форматов данных, чтобы документация полностью соответствовала требованиям преподавателя.
- **DoD:** Каждая операция в Swagger UI снабжена развернутым `description` и пояснениями кодов возврата.

### `TASK-15` — Скрипт автоматического деплоя на Helios (`scripts/deploy-helios.sh`)
- **Исполнитель:** `agy`
- **Описание:** Создать bash-скрипт `scripts/deploy-helios.sh` для синхронизации содержимого `swagger-ui/` и спецификации на сервер `helios.se.ifmo.ru` в директорию `~/public_html/soa-lab1`. Добавить инструкцию по настройке SSH-ключей и прав доступа.
- **DoD:** Скрипт создан, содержит проверки аргументов, прав `chmod 755` и готов к запуску.

### `TASK-16` — Сквозное тестирование развертывания на Helios и финальный отчет
- **Исполнитель:** `openai`
- **Описание:** Провести проверку деплоя, доступности интерактивной документации по URL `https://se.ifmo.ru/~<login>/soa-lab1/`, составить итоговый чеклист сдачи работы.
- **DoD:** Ссылка проверена, оформлен отчет о готовности работы к защите.

---

# 📋 Эпик: Лабораторная работа №2 (СОА)

Ветка эпика: `epic-lab2` (имя `epic/lab2` недоступно: в репозитории есть ветка `epic`).

| ID | Название задачи | Ветка | Статус | PR |
| :---: | :--- | :--- | :---: | :---: |
| **L2-01** | MusicBand Service (Spring MVC, Tomcat): CRUD, фильтры/сортировка/пагинация, спецоперации, XML-ошибки | `task/lab2-01-musicband-service` | `PR_OPEN` | [#22](https://github.com/Bandz0t/soa_labs/pull/22) |
| **L2-02** | Grammy Service (Spring MVC, Payara): вызов MusicBand по HTTPS, награды в БД | `task/lab2-02-grammy-service` | `PR_OPEN` | [#23](https://github.com/Bandz0t/soa_labs/pull/23) |
| **L2-03** | Развёртывание на Helios: HTTPS-only, HTTP → HTTPS, сертификаты, скрипты | `task/lab2-03-helios-deploy` | `PR_OPEN` | [#24](https://github.com/Bandz0t/soa_labs/pull/24) |
| **L2-04** | Клиент (Spring MVC + Thymeleaf): все операции, человекочитаемый вывод, ошибки сервисов | `task/lab2-04-client` | `PR_OPEN` | [#25](https://github.com/Bandz0t/soa_labs/pull/25) |
| **L2-05** | Документация, servers в OpenAPI, контрактные тесты на Helios | `task/lab2-05-docs` | `PR_OPEN` | [#26](https://github.com/Bandz0t/soa_labs/pull/26) |
| **L2-06** | Редирект HTTP → HTTPS для любых путей (корневое приложение), пароль админки Payara, сортировка по 12 полям | `task/lab2-06-hardening` | `PR_OPEN` | [#27](https://github.com/Bandz0t/soa_labs/pull/27) |
