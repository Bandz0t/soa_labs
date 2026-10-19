# Лабораторная работа №1 — итоговый отчёт

**Дисциплина:** сервис-ориентированная архитектура.  
**Документация:** https://se.ifmo.ru/~s409117/soa-lab1/  
**Проверка публикации:** 19.10.2026, 15:32 (Москва; 2026-10-19T12:32:08.216961+00:00 UTC).  
**Проверенный снимок исходных файлов:** [56ef698609694f7382cbc7c890cd4ec14e656aaa](https://github.com/Bandz0t/soa_labs/commit/56ef698609694f7382cbc7c890cd4ec14e656aaa).

## Результат

Подготовлена валидная спецификация OpenAPI 3.0.3 для двух сервисов MusicBand и Grammy,
автономный Swagger UI с локальными JS/CSS и XML-примерами, скрипт деплоя и проверки.
Документация опубликована на Helios по HTTPS и готова к демонстрации.
Лабораторная №1 описывает контракт API; реализация HTTP-сервисов относится к следующим работам.
Для Execute в Swagger UI необходим отдельно работающий сервер API.

## Проверки и доказательства

- Все 36 файлов снимка сверены с GitHub по Git blob SHA; пропусков и несовпадений нет.
- `scripts/validate_openapi.py`: PASS — 10 операций, 12 схем/файлов XML, 57 XML-примеров и граничные случаи.
- Основная `openapi/openapi.yaml` и `swagger-ui/openapi.yaml` совпадают; валидатор проверяет их синхронизацию.
- Проверяется обязательность полей, readOnly, date-time, nullable, типы и границы: Coordinates.x > -620,
  Person.weight > 0, MusicBand.id > 0, numberOfParticipants > 0 при заданном значении.
- Локальные проверки валидатора отклонили 11 испорченных XML/контрактов: неверные корни/теги,
  дубли элементов, отсутствующие поля, недопустимый жанр, неверную дату и несовпадение HTTP-кода ошибки.
- Деплой выполнен штатным `scripts/deploy-helios.sh` через SSH `helios.se.ifmo.ru:2222`, завершился с exit code 0.
  Использован scp fallback; файлы размещены в `~/httpd-root/pages/soa-lab1` и `~/public_html/soa-lab1`.
- Скрипт деплоя имеет Git mode 100755. Bash-синтаксис проверен; 13 некорректных комбинаций аргументов отклонены.
  Обычный `--dry-run` не меняет файлы и не выполняет сетевые вызовы.
- Главная страница и все 11 публикуемых ресурсов возвращают HTTP 200; их байты совпадают с файлами снимка.
  Детали и хеши: [helios-http.json](verification/helios-http.json).
- В браузере на опубликованном URL раскрыты все 10 операций. Отображаются 12 схем, XML-запросы,
  XML-ответы, `gte`-фильтр и описания граничных условий. Ошибок загрузки/рендера и console errors нет.
- Внешняя онлайн-валидация Swagger отключена (`validatorUrl: null`); JS, CSS и спецификация загружаются локально.

## Чеклист требований

| Задача | Артефакт / проверка |
| --- | --- |
| TASK-01 | OpenAPI 3.0.3, info/servers/tags, структура каталогов |
| TASK-02 | ErrorResponse и XML-ответы 400/404/422/500 |
| TASK-03 | Coordinates, Location, Person, MusicGenre с ограничениями и XML |
| TASK-04 | MusicBandInput и MusicBand, серверные readOnly id/creationDate |
| TASK-05 | POST /bands: 201 и Location; GET /bands/{id}: 200/404 |
| TASK-06 | PUT /bands/{id}: полная замена; DELETE: 204 без тела |
| TASK-07 | GET /bands: все 12 скалярных полей, AND-фильтры, sort, пагинация и метаданные |
| TASK-08 | GET /bands/frontmen/unique: уникальные Person и пустой XML-список |
| TASK-09 | Сумма участников и регистрозависимый поиск по непустому prefix |
| TASK-10 | Grammy remove: вызовы первого сервиса, декремент, защита null/1 |
| TASK-11 | Grammy reward и XML GrammyAward с записью награды |
| TASK-12 | 12 XML-файлов и 57 проверенных XML-примеров |
| TASK-13 | Автономный Swagger UI 5.18.2, просмотр в браузере |
| TASK-14 | Подробные русскоязычные описания всех операций, ошибок, XML и граничных условий |
| TASK-15 | Рабочий deploy-helios.sh, проверка аргументов, права, инструкция SSH |
| TASK-16 | Успешный деплой, HTTPS 200, сверка ресурсов и браузерная проверка |

Статусы ревью и слияния фиксируются в [TASKS.md](../TASKS.md).
Релиз проходит предусмотренные [WORKFLOW.md](../WORKFLOW.md) этапы epic → dev → main.

## Воспроизведение

Из корня репозитория:

```sh
python -m pip install -r scripts/requirements-validation.txt
python scripts/validate_openapi.py
./scripts/deploy-helios.sh --dry-run
./scripts/deploy-helios.sh -u s409117 -P 2222
python scripts/check_helios.py --output docs/verification/helios-http.json
```

Для локального просмотра:

```sh
python -m http.server 8080 --directory swagger-ui
```

Открыть http://localhost:8080/ . Для защиты показать CRUD, фильтры/сортировку/страницы,
специальные операции, оба действия Grammy, схемы и XML-примеры.
