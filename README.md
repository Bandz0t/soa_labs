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
└── scripts/              # Скрипты сборки, валидации и деплоя на Helios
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
