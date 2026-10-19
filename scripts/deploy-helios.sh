#!/usr/bin/env bash
# ==============================================================================
# Скрипт автоматического развертывания Swagger UI бандла на сервер Helios (ИТМО)
# Лабораторная работа №1 по курсу "Сети и телекоммуникации" / "Сервис-ориентированная архитектура"
# ==============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
SWAGGER_DIR="${REPO_ROOT}/swagger-ui"

# Значения по умолчанию
DEFAULT_HOST="helios.se.ifmo.ru"
DEFAULT_PORT="2222"
DEFAULT_USER="s409117"
DEFAULT_REMOTE_DIR="httpd-root/pages/soa-lab1"
DEFAULT_PUBLIC_HTML="public_html/soa-lab1"

HELIOS_HOST="${HELIOS_HOST:-$DEFAULT_HOST}"
HELIOS_PORT="${HELIOS_PORT:-$DEFAULT_PORT}"
HELIOS_USER="${HELIOS_USER:-$DEFAULT_USER}"
HELIOS_REMOTE_DIR="${HELIOS_REMOTE_DIR:-$DEFAULT_REMOTE_DIR}"
HELIOS_PUBLIC_HTML="${HELIOS_PUBLIC_HTML:-$DEFAULT_PUBLIC_HTML}"
DRY_RUN=false
CHECK_CONNECT=false

show_help() {
    cat << EOF
Использование: $(basename "$0") [ОПЦИИ]

Скрипт развертывания автономного бандла Swagger UI на сервере Helios (ИТМО).

Опции:
  -H, --host HOST          Хост сервера Helios (по умолчанию: ${DEFAULT_HOST})
  -P, --port PORT          SSH-порт сервера Helios (1..65535, по умолчанию: ${DEFAULT_PORT})
  -u, --user USER          Логин студента в ИСУ (по умолчанию: ${DEFAULT_USER})
  -d, --dir DIR            Удаленный каталог назначения внутри ~ (по умолчанию: ${DEFAULT_REMOTE_DIR})
  --public-html DIR        Каталог public_html внутри ~ (по умолчанию: ${DEFAULT_PUBLIC_HTML})
  -n, --dry-run            Локальный тестовый прогон (без сетевых вызовов и изменений на диске)
  -c, --check-connection   Проверить только SSH-подключение к Helios и выйти
  -h, --help               Показать эту справку и выйти

Примеры:
  ./scripts/deploy-helios.sh
  ./scripts/deploy-helios.sh -u s409117 -P 2222
  ./scripts/deploy-helios.sh --dry-run
  ./scripts/deploy-helios.sh --check-connection
EOF
}

# Безопасный разбор аргументов
while [[ $# -gt 0 ]]; do
    case "$1" in
        -H|--host)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "❌ Ошибка: для флага $1 требуется указать хост!" >&2
                exit 1
            fi
            HELIOS_HOST="$2"
            shift 2
            ;;
        -P|--port)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "❌ Ошибка: для флага $1 требуется указать порт!" >&2
                exit 1
            fi
            HELIOS_PORT="$2"
            shift 2
            ;;
        -u|--user)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "❌ Ошибка: для флага $1 требуется указать пользователя!" >&2
                exit 1
            fi
            HELIOS_USER="$2"
            shift 2
            ;;
        -d|--dir)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "❌ Ошибка: для флага $1 требуется указать каталог назначения!" >&2
                exit 1
            fi
            HELIOS_REMOTE_DIR="$2"
            shift 2
            ;;
        --public-html)
            if [[ $# -lt 2 || -z "$2" ]]; then
                echo "❌ Ошибка: для флага $1 требуется указать каталог public_html!" >&2
                exit 1
            fi
            HELIOS_PUBLIC_HTML="$2"
            shift 2
            ;;
        -n|--dry-run)
            DRY_RUN=true
            shift
            ;;
        -c|--check-connection)
            CHECK_CONNECT=true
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

# Валидация входных параметров
# 1. Валидация порта (целое число от 1 до 65535)
if ! [[ "${HELIOS_PORT}" =~ ^[0-9]+$ ]] || (( HELIOS_PORT < 1 || HELIOS_PORT > 65535 )); then
    echo "❌ Ошибка: некорректный порт: '${HELIOS_PORT}'. Порт должен быть числом от 1 до 65535." >&2
    exit 1
fi

# 2. Валидация пользователя (только латиница, цифры, дефис, подчеркивание)
if ! [[ "${HELIOS_USER}" =~ ^[a-zA-Z0-9._-]+$ ]]; then
    echo "❌ Ошибка: некорректное имя пользователя: '${HELIOS_USER}'." >&2
    exit 1
fi

# 3. Валидация хоста
if ! [[ "${HELIOS_HOST}" =~ ^[a-zA-Z0-9.-]+$ ]]; then
    echo "❌ Ошибка: некорректный хост: '${HELIOS_HOST}'." >&2
    exit 1
fi

# 4. Валидация путей (должны быть безопасными относительными путями внутри домашнего каталога)
validate_relative_path() {
    local path_name="$1"
    local path_val="$2"

    if [[ -z "${path_val}" ]]; then
        echo "❌ Ошибка: параметр ${path_name} не может быть пустым." >&2
        exit 1
    fi
    if [[ "${path_val}" =~ ^/ || "${path_val}" =~ ^~ ]]; then
        echo "❌ Ошибка: путь ${path_name} ('${path_val}') должен быть относительным внутри ~." >&2
        exit 1
    fi
    if [[ "${path_val}" == "." || "${path_val}" == ".." || "${path_val}" =~ (^|/)\.\.(/|$) ]]; then
        echo "❌ Ошибка: путь ${path_name} ('${path_val}') содержит запрещенные сегменты '.' или '..'." >&2
        exit 1
    fi
    if ! [[ "${path_val}" =~ ^[a-zA-Z0-9_-]+(/[a-zA-Z0-9_-]+)*$ ]]; then
        echo "❌ Ошибка: путь ${path_name} ('${path_val}') содержит недопустимые символы." >&2
        exit 1
    fi
}

validate_relative_path "HELIOS_REMOTE_DIR" "${HELIOS_REMOTE_DIR}"
validate_relative_path "HELIOS_PUBLIC_HTML" "${HELIOS_PUBLIC_HTML}"

echo "📋 Параметры деплоя:"
echo "  Хост: ${HELIOS_HOST}"
echo "  Порт: ${HELIOS_PORT}"
echo "  Пользователь: ${HELIOS_USER}"
echo "  Каталог назначения: ~/${HELIOS_REMOTE_DIR}"
echo "  Каталог public_html: ~/${HELIOS_PUBLIC_HTML}"

# Проверка исходных файлов
REQUIRED_FILES=("index.html" "swagger-initializer.js" "swagger-ui-bundle.js" "swagger-ui.css" "openapi.yaml")
for file in "${REQUIRED_FILES[@]}"; do
    if [[ ! -f "${SWAGGER_DIR}/${file}" ]]; then
        echo "❌ Ошибка: обязательный файл ${SWAGGER_DIR}/${file} отсутствует!" >&2
        exit 1
    fi
done

# Режим --check-connection: только проверка доступности хоста
if [[ "${CHECK_CONNECT}" == "true" ]]; then
    echo "🔍 Проверка SSH-подключения к ${HELIOS_USER}@${HELIOS_HOST}:${HELIOS_PORT}..."
    ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new -o ConnectTimeout=5 "${HELIOS_USER}@${HELIOS_HOST}" \
        "echo '✅ Успешное подключение к Helios: '\$(whoami)' на '\$(hostname)"
    exit 0
fi

# Режим --dry-run: чисто локальный план без записи и без сетевых вызовов
if [[ "${DRY_RUN}" == "true" ]]; then
    echo "🔍 [DRY-RUN] Режим симуляции активен."
    echo "  [План 1] Локальная синхронизация: cp ${REPO_ROOT}/openapi/openapi.yaml -> ${SWAGGER_DIR}/openapi.yaml"
    echo "  [План 2] Удаленное создание каталогов: ~/${HELIOS_REMOTE_DIR} и ~/${HELIOS_PUBLIC_HTML}"
    echo "  [План 3] Копирование файлов из ${SWAGGER_DIR}/ на ${HELIOS_USER}@${HELIOS_HOST}:~/${HELIOS_REMOTE_DIR}/"
    echo "  [План 4] Дублирование в ~/${HELIOS_PUBLIC_HTML}/"
    echo "  [План 5] Установка прав: 755 на созданные подкаталоги, 644 на файлы"
    echo "✅ [DRY-RUN] Проверка плана завершена успешно. Изменения не вносились."
    exit 0
fi

# 1. Локальная синхронизация openapi.yaml
echo "🔄 Синхронизируем локальный swagger-ui/openapi.yaml с openapi/openapi.yaml..."
cp -f "${REPO_ROOT}/openapi/openapi.yaml" "${SWAGGER_DIR}/openapi.yaml"

# 2. Создание изолированных каталогов на удаленном сервере (без рекурсивного изменения прав домашней папки)
echo "📁 Создаем удаленные каталоги на Helios..."
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    mkdir -p ~/'${HELIOS_REMOTE_DIR}'
    mkdir -p ~/'${HELIOS_PUBLIC_HTML}'
    # Даем доступ веб-серверу на чтение каталога страниц (только для целевых папок)
    chmod 755 ~/'${HELIOS_REMOTE_DIR}'
    chmod 755 ~/'${HELIOS_PUBLIC_HTML}'
"

# 3. Синхронизация файлов через rsync или scp
echo "📤 Копируем файлы Swagger UI на Helios..."
if command -v rsync &> /dev/null; then
    rsync -avz -e "ssh -p ${HELIOS_PORT} -o StrictHostKeyChecking=accept-new" \
        --delete \
        "${SWAGGER_DIR}/" "${HELIOS_USER}@${HELIOS_HOST}:~/${HELIOS_REMOTE_DIR}/"
else
    scp -P "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new -r \
        "${SWAGGER_DIR}"/* "${HELIOS_USER}@${HELIOS_HOST}:~/${HELIOS_REMOTE_DIR}/"
fi

# 4. Дублирование в public_html и строгая установка прав доступа (755 директории, 644 файлы)
echo "🔒 Настраиваем права доступа на удаленном сервере..."
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    cp -rf ~/'${HELIOS_REMOTE_DIR}'/* ~/'${HELIOS_PUBLIC_HTML}'/
    find ~/'${HELIOS_REMOTE_DIR}' ~/'${HELIOS_PUBLIC_HTML}' -type d -exec chmod 755 {} +
    find ~/'${HELIOS_REMOTE_DIR}' ~/'${HELIOS_PUBLIC_HTML}' -type f -exec chmod 644 {} +
"

# 5. Проверка целостности развертывания
echo "🔍 Проверяем целостность развертывания на сервере Helios..."
ssh -p "${HELIOS_PORT}" -o StrictHostKeyChecking=accept-new "${HELIOS_USER}@${HELIOS_HOST}" "
    set -e
    test -f ~/'${HELIOS_REMOTE_DIR}'/index.html
    test -f ~/'${HELIOS_REMOTE_DIR}'/openapi.yaml
    test -f ~/'${HELIOS_REMOTE_DIR}'/swagger-initializer.js
    test -f ~/'${HELIOS_REMOTE_DIR}'/swagger-ui-bundle.js
    test -f ~/'${HELIOS_PUBLIC_HTML}'/index.html
    echo '✅ Все файлы Swagger UI успешно проверены на Helios!'
"

echo "🎉 Деплой успешно завершен!"
echo "Документация доступна на Helios в каталогах:"
echo "  1) ~/${HELIOS_REMOTE_DIR}"
echo "  2) ~/${HELIOS_PUBLIC_HTML}"
