# 🌐 Автономный бандл Swagger UI

В данном каталоге размещена полностью автономная статическая сборка Swagger UI (версия 5.18.2), настроенная на визуализацию спецификации OpenAPI 3.0 сервисов `MusicBand` и `Grammy`.

## 📁 Структура каталога
- `index.html` — главная страница Swagger UI с русскоязычным заголовком
- `swagger-initializer.js` — инициализация SwaggerUIBundle с загрузкой локального `./openapi.yaml` и настроенными параметрами отображения
- `openapi.yaml` — автономная копия спецификации OpenAPI 3.0.3
- `swagger-ui.css`, `index.css` — стили Swagger UI
- `swagger-ui-bundle.js`, `swagger-ui-standalone-preset.js` — скрипты Swagger UI
- `favicon-16x16.png`, `favicon-32x32.png` — фавиконки
- `oauth2-redirect.html` — заглушка OAuth2-редиректа

## 🚀 Локальный запуск

Для просмотра документации в браузере достаточно запустить любой легковесный HTTP-сервер:

```bash
# Вариант 1: встроенный Python HTTP-сервер
python3 -m http.server 8080 --directory swagger-ui

# Вариант 2: npx serve
npx serve swagger-ui -l 8080
```

После запуска откройте в браузере: `http://localhost:8080/`.

## 📡 Деплой на Helios

Содержимое этого каталога копируется на сервер Helios (`helios.se.ifmo.ru`) в каталог веб-страниц студента (`~/httpd-root/pages/soa-lab1` или `~/public_html/soa-lab1`) с помощью скрипта `scripts/deploy-helios.sh`.
