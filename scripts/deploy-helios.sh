#!/usr/bin/env bash
# ==============================================================================
# Скрипт автоматического развертывания Swagger UI бандла на сервер Helios (ИТМО)
# Лабораторная работа №1 по курсу "Сети и телекоммуникации" / "Сервис-ориентированная архитектура"
# ==============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
SWAGGER_DIR="${REPO_ROOT}/swagger-ui"

# Параметры по умолчанию (могут переопределяться через ENV или аргументы командной строки)
HELIOS_HOST="${HELIOS_HOST:-helios.se.ifmo.ru}"
HELIOS_PORT="${HELIOS_PORT:-2222}"
HELIOS_USER="${HELIOS_USER:-s409117}"
HELIOS_REMOTE_DIR="${HELIOS_REMOTE_DIR:-httpd-root/pages/soa-lab1}"
HELIOS_PUBLIC_HTML="${HELIOS_PUBLIC_HTML:-public_html/soa-lab1}"
DRY_RUN=false

show_help() {
    cat << EOF
Использование: $(basename "$0") [ОПЦИИ]

Опции:
  -H, --host HOST       Хост сервера Helios (по умолчанию: ${HELIOS_HOST})
  -P, --port PORT       SSH-порт сервера Helios (по умолчанию: ${HELIOS_PORT})
  -u, --user USER       Логин студента в ИСУ (по умолчанию: ${HELIOS_USER})
  -d, --dir DIR         Удаленный каталог назначения (по умолчанию: ${HELIOS_REMOTE_DIR})
  -n, --dry-run         Тестовый прогон без фактической передачи файлов
  -h, --help            Показать эту справку и выйти

Примеры:
  ./scripts/deploy-helios.sh
  ./scripts/deploy-helios.sh -u s409117 -P 2222
  HELIOS_HOST=helios.se.ifmo.ru ./scripts/deploy-helios.sh
EOF
}

# Разбор аргументов командной строки
while [[ $# -gt 0 ]]; do
    case "$1" in
        -H|--host)
            HELIOS_HOST="$2"
            shift 2
            ;;
        -P|--port)
            HELIOS_PORT="$2"
            shift 2
            ;;
        -u|--user)
            HELIOS_USER="$2"
            shift 2
            ;;
        -d|--dir)
            HELIOS_REMOTE_DIR="$2"
            shift 2
            ;;
        -n|--dry-run)
            DRY_RUN=true
            shift
            ;;
        -h|--help)
            show_help
            exit 0
            ;;
        *)
            echo "❌ Ошибка: неизвестный параметр: $1" >&2
            show_help
            exit 1
            ;;
    esac
done

echo "🚀 Начинаем деплой Swagger UI на Helios..."
echo "  Хост: ${HELIOS_HOST}"
echo "  Порт: ${HELIOS_PORT}"
echo "  Пользователь: ${HELIOS_USER}"
echo "  Каталог назначения: ~/${HELIOS_REMOTE_DIR}"

# 1. Проверка наличия исходных файлов бандла
if [[ ! -d "${SWAGGER_DIR}" ]]; then
    echo "❌ Ошибка: каталог ${SWAGGER_DIR} не найден!" >&2
    exit 1
fi

REQUIRED_FILES=("index.html" "swagger-initializer.js" "swagger-ui-bundle.js" "swagger-ui.css" "openapi.yaml")
for file in "${REQUIRED_FILES[@]}"; do
    if [[ ! -f "${SWAGGER_DIR}/${file}" ]]; then
        echo "❌ Ошибка: обязательный файл ${SWAGGER_DIR}/${file} отсутствует!" >&2
        exit 1
    fi
done

# Актуализируем openapi.yaml в swagger-ui перед деплоем
cp -f "${REPO_ROOT}/openapi/openapi.yaml" "${SWAGGER_DIR}/openapi.yaml"
echo "✅ Локальные файлы Swagger UI проверены и синхронизированы с openapi/openapi.yaml."

if [[ "${DRY_RUN}" == "true" ]]; then
    echo "🔍 [DRY-RUN] Проверка подключения к Helios..."
    ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new -o ConnectTimeout=5 "${HELIOS_USER}@${HELIOS_HOST}" "echo \"Helios SSH OK: \$(whoami) on \$(hostname)\""
    echo "🔍 [DRY-RUN] Деплой симулирован успешно. Фактические изменения не вносились."
    exit 0
fi

# 2. Создание каталогов на удаленном сервере и настройка прав родительских директорий
echo "📁 Создаем удаленные каталоги на Helios..."
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    mkdir -p ~/${HELIOS_REMOTE_DIR}
    mkdir -p ~/${HELIOS_PUBLIC_HTML}
    # Разрешаем веб-серверу Apache чтение домашнего каталога студента
    chmod 755 ~
    chmod -R 755 ~/${HELIOS_REMOTE_DIR} 2>/dev/null || true
    chmod -R 755 ~/${HELIOS_PUBLIC_HTML} 2>/dev/null || true
"

# 3. Синхронизация файлов через rsync (если доступен) или scp (надежный fallback)
echo "📤 Копируем файлы Swagger UI на Helios..."
if command -v rsync &> /dev/null; then
    rsync -avz -e "ssh -p ${HELIOS_PORT} -o StrictHostKeyChecking=accept-new" \
        --delete \
        "${SWAGGER_DIR}/" "${HELIOS_USER}@${HELIOS_HOST}:~/${HELIOS_REMOTE_DIR}/"
else
    scp -P "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new -r \
        "${SWAGGER_DIR}"/* "${HELIOS_USER}@${HELIOS_HOST}:~/${HELIOS_REMOTE_DIR}/"
fi

# Дублируем файлы также в public_html для универсальной доступности
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    cp -rf ~/${HELIOS_REMOTE_DIR}/* ~/${HELIOS_PUBLIC_HTML}/
    # Выставляем правильные права: 755 для директорий, 644 для файлов
    find ~/${HELIOS_REMOTE_DIR} ~/${HELIOS_PUBLIC_HTML} -type d -exec chmod 755 {} +
    find ~/${HELIOS_REMOTE_DIR} ~/${HELIOS_PUBLIC_HTML} -type f -exec chmod 644 {} +
"

# 4. Проверка развернутых файлов на Helios
echo "🔍 Проверяем целостность развертывания на сервере Helios..."
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    echo 'Проверка файлов в ~/${HELIOS_REMOTE_DIR}:'
    ls -lh ~/${HELIOS_REMOTE_DIR}/index.html ~/${HELIOS_REMOTE_DIR}/openapi.yaml ~/${HELIOS_REMOTE_DIR}/swagger-initializer.js
    test -f ~/${HELIOS_REMOTE_DIR}/index.html
    test -f ~/${HELIOS_REMOTE_DIR}/openapi.yaml
    test -f ~/${HELIOS_REMOTE_DIR}/swagger-ui-bundle.js
    echo 'Все обязательные файлы Swagger UI успешно развернуты на Helios!'
"

echo "🎉 Деплой успешно завершен!"
echo "Документация доступна на Helios в каталогах:"
echo "  1) ~/${HELIOS_REMOTE_DIR}"
echo "  2) ~/${HELIOS_PUBLIC_HTML}"
