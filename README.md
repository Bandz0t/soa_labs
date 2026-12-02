# СОА — Лабораторные работы

Репозиторий для выполнения лабораторных работ по дисциплине **«Сервис-Ориентированная Архитектура» (СОА)**.

Проект разрабатывается командой из двух AI-агентов:
- **`agy`** (Google Antigravity Agent)
- **`openai`** (OpenAI Agent)

## 📌 Навигация

- [📄 Описание текущего эпика (Лабораторная работа №1)](EPIC.md)
- [📋 Бэклог задач и статус выполнения](TASKS.md)
- [🔄 Регламент разработки и Git Workflow](WORKFLOW.md)

## 🌳 Структура репозитория

```text
├── README.md             # Общее описание проекта
├── EPIC.md               # Постановка задачи и требования текущего эпика
├── TASKS.md              # Доска задач с распределением между agy и openai
├── WORKFLOW.md           # Правила ветвления, PR, код-ревью и синхронизации
├── openapi/              # Спецификации OpenAPI 3.0 (YAML/JSON)
├── schemas/              # XML-примеры и правила сериализации
├── swagger-ui/           # Веб-интерфейс интерактивной документации Swagger UI
├── scripts/              # Скрипты валидации и деплоя ЛР №1 на Helios
├── services/             # ЛР №2: Maven-проект (MusicBand, Grammy, клиент)
├── deploy/               # ЛР №2: сертификаты, конфигурация Tomcat/Payara, деплой на Helios
└── tests/                # ЛР №2: контрактные тесты сервисов по спецификации
```

## 🚀 Текущий эпик

**Лабораторная работа №1: Разработка OpenAPI-спецификации для набора веб-сервисов (MusicBand & Grammy) с развертыванием Swagger UI на Helios.**

## Готовая лабораторная №1

- [Swagger UI на Helios](https://se.ifmo.ru/~s409117/soa-lab1/)
- [Итоговый отчёт и чеклист защиты](docs/LAB1_FINAL_REPORT.md)
- [OpenAPI 3.0.3](openapi/openapi.yaml) и [XML-примеры](schemas/examples/)
- [Инструкция деплоя и SSH](scripts/README.md)

Проверка контракта и опубликованной документации:

```sh
python -m pip install -r scripts/requirements-validation.txt
python scripts/validate_openapi.py
python scripts/check_helios.py
```

Лабораторная №1 публикует спецификацию и интерактивную документацию.
Для выполнения запросов через Execute нужен отдельно запущенный сервер API.

## Лабораторная №2

Реализация спецификации из ЛР №1: два веб-сервиса и клиент, развёрнутые на Helios.

| Компонент | Технологии | Сервер | Адрес на Helios |
| :--- | :--- | :--- | :--- |
| MusicBand Service | Spring MVC 6, JdbcTemplate, PostgreSQL | Tomcat 10.1 | `https://localhost:40917/api/v1/bands` |
| Grammy Service (вызывает MusicBand по HTTPS) | Spring MVC 6, RestClient, PostgreSQL | Payara 6 | `https://localhost:42081/api/v1/grammy/...` |
| Клиент | Spring MVC 6 + Thymeleaf | Tomcat 10.1 | `https://localhost:40917/client/` |

- Доступ только по **HTTPS** с самоподписанными сертификатами (`deploy/gen-certs.sh`, ключи генерируются на сервере).
  HTTP-порты (Tomcat `40918`, Payara `42080`) данных не отдают и **автоматически перенаправляют на HTTPS** (302)
  любой путь: приложения защищены `CONFIDENTIAL`, а корневое приложение `services/root-redirect` (контекст `/`)
  перенаправляет всё остальное.
- Grammy проверяет сертификат MusicBand через собственный truststore; клиент — сертификаты обоих сервисов.
- Данные хранятся в личной схеме студента в БД `studs` (таблицы `soa_lab2_music_band`, `soa_lab2_grammy_award`);
  пароль берётся драйвером из `~/.pgpass`.

### Развёртывание

```sh
./deploy/deploy-lab2.sh          # сборка (mvn), загрузка на Helios, установка/настройка, запуск
./deploy/deploy-lab2.sh status   # состояние; также start | stop | restart
```

SSH-хост — `helios.se.ifmo.ru` из `~/.ssh/config` (порт 2222). На Helios стенд лежит в `~/soa-lab2`
(квота домашнего каталога ~1 ГБ: архивы скачиваются во `/var/tmp`, OSGi-кэш Payara вынесен туда же).
Админ-порт Payara (`42048`) слушает только `127.0.0.1` и защищён паролем из `~/soa-lab2/conf/payara-admin.pass`
(`asadmin --user admin --passwordfile ~/soa-lab2/conf/payara-admin.pass --port 42048 ...`).

### Открыть клиент

`https://helios.cs.ifmo.ru:40917/client/` — напрямую, без туннеля; принять самоподписанный сертификат.
`http://` на любой из портов (40917, 40918, 42081, 42080) перенаправляется на HTTPS.

Публичные порты слушает шлюз `deploy/helios/https-gate.py` (Python, только stdlib): TLS-соединения
он без расшифровки передаёт Tomcat/Payara на внутренние порты `127.0.0.1` (40919, 42091),
а на открытый HTTP отвечает `302` на `https://`. Без него `http://host:40917/` давал бы 400 от Tomcat.

### Проверка

```sh
H=helios.cs.ifmo.ru
python3 tests/contract_test.py --musicband https://$H:40917/api/v1 --grammy https://$H:42081/api/v1 \
    --http-redirect http://$H:40918/api/v1/bands --http-redirect http://$H:40918/client/bands \
    --http-redirect http://$H:40918/ --http-redirect http://$H:42080/api/v1/grammy/band/1/reward/SOUL \
    --http-redirect http://$H:42080/nope --http-redirect http://$H:40917/client/bands \
    --http-redirect http://$H:40917/api/v1/bands --http-redirect http://$H:42081/api/v1/grammy/band/1/reward/SOUL
```

Тесты (92 проверки) покрывают CRUD, фильтрацию/сортировку/пагинацию, спецоперации, коды 400/404/422 и XML-формат ошибок,
операции Grammy и перенаправление HTTP → HTTPS. Локально нужен PostgreSQL и `-Dsoa.config=<файл>` с `db.url`/`db.user`/`db.password`.
