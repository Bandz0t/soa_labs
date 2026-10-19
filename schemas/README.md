# XML-примеры

`examples/<SchemaName>.xml` содержит полный XML-пример каждого компонента OpenAPI.
Тот же текст хранится в расширении `x-xml-example` соответствующей схемы.
Тела запросов и ответов дополнительно имеют стандартные OpenAPI `example`/`examples`
на уровне `application/xml`, чтобы Swagger UI показывал готовый XML.

Необязательные nullable-поля передаются отсутствием XML-элемента; пустой элемент
не эквивалентен null для числовых полей и объектов. `MusicBandInput` не содержит
серверных `id` и `creationDate`. Коллекция с пагинацией использует
`<musicBands><page>…</page><size>…</size><totalPages>…</totalPages><totalElements>…</totalElements><items><musicBand>…</musicBand></items></musicBands>`.
Префиксный поиск возвращает `<musicBands><musicBand>…</musicBand></musicBands>`,
уникальные фронтмены — `<frontMen><person>…</person></frontMen>`.

Проверка из корня репозитория (Python 3.10+):

```sh
python -m pip install -r scripts/requirements-validation.txt
python scripts/validate_openapi.py
```

Валидатор проверяет OpenAPI 3.0.3, все локальные ссылки, обязательные операции,
XML-корни и вложенные элементы, соответствие примеров схемам (включая date-time,
readOnly и required), XML-коды ошибок и граничные ограничения предметной области.
Он также проверяет совпадение файлов примеров с `x-xml-example` и наличие XML-примеров
для каждого тела запроса и ответа. Успешный DELETE 204 проверяется отдельно: тела нет.

Проверяется контракт и документация. Реализация HTTP-сервисов в лабораторную №1 не входит.
