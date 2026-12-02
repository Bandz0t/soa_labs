#!/usr/bin/env bash
# =============================================================================
# Управление стендом лабораторной №2 на Helios (выполняется НА СЕРВЕРЕ).
#   lab2.sh setup    - скачать Tomcat/Payara, сгенерировать сертификаты, настроить
#   lab2.sh deploy   - разложить WAR-файлы из ~/soa-lab2/dist и перезапустить
#   lab2.sh start | stop | restart | status
# Каталог стенда: $LAB2_HOME (по умолчанию ~/soa-lab2).
# =============================================================================
set -euo pipefail

LAB2_HOME="${LAB2_HOME:-$HOME/soa-lab2}"
export JAVA_HOME="${JAVA_HOME:-/usr/local/openjdk21}"
export PATH="$JAVA_HOME/bin:$PATH"

TOMCAT_VERSION="10.1.62"
PAYARA_VERSION="6.2025.11"

# Публичные порты (см. README): Tomcat - MusicBand + клиент, Payara - Grammy.
# Их слушает шлюз https-gate.py: TLS передаётся серверу, обычный HTTP получает 302 на https://
# (в том числе http:// на HTTPS-порт). Сами серверы слушают только 127.0.0.1 на внутренних портах.
TOMCAT_HTTPS_PORT="${TOMCAT_HTTPS_PORT:-40917}"
TOMCAT_HTTP_PORT="${TOMCAT_HTTP_PORT:-40918}"
PAYARA_PORTBASE="${PAYARA_PORTBASE:-42000}"
PAYARA_ADMIN_PORT=$((PAYARA_PORTBASE + 48))
PAYARA_HTTP_PORT=$((PAYARA_PORTBASE + 80))
PAYARA_HTTPS_PORT=$((PAYARA_PORTBASE + 81))
# Внутренние порты серверов приложений.
TOMCAT_TLS_INTERNAL="${TOMCAT_TLS_INTERNAL:-40919}"
TOMCAT_HTTP_INTERNAL="${TOMCAT_HTTP_INTERNAL:-40920}"
PAYARA_TLS_INTERNAL="${PAYARA_TLS_INTERNAL:-42091}"
PAYARA_HTTP_INTERNAL="${PAYARA_HTTP_INTERNAL:-42092}"
BIND_ADDRESS=127.0.0.1
PYTHON="${PYTHON:-$(command -v python3.11 || command -v python3 || true)}"
GATE_PID="$LAB2_HOME/gate.pid"

DB_URL="${DB_URL:-jdbc:postgresql://pg:5432/studs}"
DB_USER="${DB_USER:-$(id -un)}"
STORE_PASS="${STORE_PASS:-changeit}"

TOMCAT_DIR="$LAB2_HOME/apache-tomcat-$TOMCAT_VERSION"
PAYARA_DIR="$LAB2_HOME/payara6"
DOMAIN=lab2
CERTS="$LAB2_HOME/certs"
CONF="$LAB2_HOME/conf"
DIST="$LAB2_HOME/dist"

export AS_EXTRA_JAVA_OPTS="-Xmx128m"
ASADMIN="$PAYARA_DIR/bin/asadmin"
# Пароль администратора Payara (сервер общий: без пароля любой пользователь Helios мог бы
# управлять доменом через локальный admin-порт). Генерируется при первой настройке.
ADMIN_PASS_FILE="$CONF/payara-admin.pass"

adm() {
    "$ASADMIN" --user admin --passwordfile "$ADMIN_PASS_FILE" --port "$PAYARA_ADMIN_PORT" "$@"
}

ensure_admin_password() {
    [[ -f "$CONF/.payara-admin-password-set" ]] && return
    local pw tmp
    pw="$(head -c 32 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)"
    tmp="$(mktemp "$CONF/.chg.XXXXXX")"
    printf 'AS_ADMIN_PASSWORD=\nAS_ADMIN_NEWPASSWORD=%s\n' "$pw" > "$tmp"
    "$ASADMIN" --user admin --passwordfile "$tmp" --port "$PAYARA_ADMIN_PORT" change-admin-password
    rm -f "$tmp"
    (umask 077; printf 'AS_ADMIN_PASSWORD=%s\n' "$pw" > "$ADMIN_PASS_FILE")
    touch "$CONF/.payara-admin-password-set"
}

log() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }

# Квота домашнего каталога на Helios ~1 ГБ: архивы качаются во временный каталог
# вне квоты (/var/tmp) и удаляются сразу после распаковки.
fetch_and_extract() {
    local url="$1" dest="$2" tmp
    tmp="$(mktemp -d "${DOWNLOAD_TMP:-/var/tmp}/$(id -un)-lab2.XXXXXX")"
    if curl -fsSL --retry 3 -o "$tmp/archive" "$url"; then
        case "$url" in
            *.zip) unzip -q "$tmp/archive" -d "$dest" ;;
            *) tar -xzf "$tmp/archive" -C "$dest" ;;
        esac
        rm -rf "$tmp"
    else
        rm -rf "$tmp"
        echo "Не удалось скачать $url" >&2
        return 1
    fi
}

setup_certs() {
    log "Сертификаты ($CERTS)"
    KEYTOOL="$JAVA_HOME/bin/keytool" "$LAB2_HOME/bin/gen-certs.sh" "$CERTS" "$STORE_PASS"
}

write_conf() {
    log "Конфигурация приложений ($CONF)"
    mkdir -p "$CONF" && chmod 700 "$CONF"
    # Пароль БД не хранится: драйвер PostgreSQL читает ~/.pgpass.
    cat > "$CONF/musicband.properties" <<CONF_EOF
db.url=$DB_URL
db.user=$DB_USER
CONF_EOF
    cat > "$CONF/grammy.properties" <<CONF_EOF
db.url=$DB_URL
db.user=$DB_USER
musicband.url=https://localhost:$TOMCAT_TLS_INTERNAL/api/v1
musicband.truststore=$CERTS/grammy-trust.p12
musicband.truststore.password=$STORE_PASS
CONF_EOF
    cat > "$CONF/client.properties" <<CONF_EOF
musicband.url=https://localhost:$TOMCAT_TLS_INTERNAL/api/v1
grammy.url=https://localhost:$PAYARA_TLS_INTERNAL/api/v1
truststore=$CERTS/client-trust.p12
truststore.password=$STORE_PASS
CONF_EOF
    chmod 600 "$CONF"/*.properties
}

setup_tomcat() {
    log "Tomcat $TOMCAT_VERSION"
    if [[ ! -d "$TOMCAT_DIR" ]]; then
        fetch_and_extract "https://archive.apache.org/dist/tomcat/tomcat-10/v$TOMCAT_VERSION/bin/apache-tomcat-$TOMCAT_VERSION.tar.gz" "$LAB2_HOME"
        rm -rf "$TOMCAT_DIR/webapps/"* "$TOMCAT_DIR/webapps/".??* 2>/dev/null || true
    fi
    sed -e "s|@HTTP_PORT@|$TOMCAT_HTTP_INTERNAL|g; s|@HTTPS_PORT@|$TOMCAT_TLS_INTERNAL|g; s|@BIND_ADDRESS@|$BIND_ADDRESS|g" \
        -e "s|@REDIRECT_PORT@|$TOMCAT_HTTPS_PORT|g" \
        -e "s|@KEYSTORE@|$CERTS/musicband.p12|; s|@KEYSTORE_PASSWORD@|$STORE_PASS|" \
        "$LAB2_HOME/tomcat/server.xml" > "$TOMCAT_DIR/conf/server.xml"
    cat > "$TOMCAT_DIR/bin/setenv.sh" <<ENV_EOF
JAVA_HOME="$JAVA_HOME"
CATALINA_PID="$LAB2_HOME/tomcat.pid"
CATALINA_OPTS="-Xms64m -Xmx256m -XX:MaxMetaspaceSize=192m -Dfile.encoding=UTF-8 \
 -Dsoa.config=$CONF/musicband.properties -Dsoa.client.config=$CONF/client.properties"
ENV_EOF
}

payara_running() {
    "$ASADMIN" list-domains 2>/dev/null | grep -q "^$DOMAIN running"
}

setup_payara() {
    log "Payara $PAYARA_VERSION"
    if [[ ! -d "$PAYARA_DIR" ]]; then
        fetch_and_extract "https://repo1.maven.org/maven2/fish/payara/distributions/payara/$PAYARA_VERSION/payara-$PAYARA_VERSION.zip" "$LAB2_HOME"
        # Домен по умолчанию не нужен: его порты 4848/8080/8181 на общем сервере заняты.
        rm -rf "$PAYARA_DIR/glassfish/domains/domain1"
    fi
    local cfg="$PAYARA_DIR/glassfish/domains/$DOMAIN/config"
    if [[ ! -d "$cfg" ]]; then
        # create-domain запускает keytool отдельным процессом без -Xmx, а на Helios JVM
        # без лимита кучи не стартует. Подменяем keytool обёрткой через com.sun.aas.javaRoot.
        local shim="$LAB2_HOME/jdk-shim"
        mkdir -p "$shim/bin"
        printf '#!/bin/sh\nexec "%s/bin/keytool" -J-Xmx64m "$@"\n' "$JAVA_HOME" > "$shim/bin/keytool"
        chmod 700 "$shim/bin/keytool"
        AS_EXTRA_JAVA_OPTS="$AS_EXTRA_JAVA_OPTS -Dcom.sun.aas.javaRoot=$shim" \
            "$ASADMIN" create-domain --nopassword --portbase "$PAYARA_PORTBASE" "$DOMAIN"
    fi
    # Ключ Grammy -> keystore домена (мастер-пароль домена по умолчанию: changeit).
    "$JAVA_HOME/bin/keytool" -J-Xmx64m -importkeystore -noprompt \
        -srckeystore "$CERTS/grammy.p12" -srcstoretype PKCS12 -srcstorepass "$STORE_PASS" -srcalias grammy \
        -destkeystore "$cfg/keystore.p12" -deststoretype PKCS12 -deststorepass changeit \
        -destalias soa-lab2 -destkeypass changeit >/dev/null

    start_payara
    ensure_admin_password
    local A=(adm)
    "${A[@]}" set configs.config.server-config.network-config.protocols.protocol.http-listener-2.ssl.cert-nickname=soa-lab2
    "${A[@]}" set configs.config.server-config.network-config.network-listeners.network-listener.admin-listener.address=127.0.0.1
    "${A[@]}" set configs.config.server-config.network-config.network-listeners.network-listener.http-listener-1.address="$BIND_ADDRESS"
    "${A[@]}" set configs.config.server-config.network-config.network-listeners.network-listener.http-listener-2.address="$BIND_ADDRESS"
    "${A[@]}" set configs.config.server-config.network-config.network-listeners.network-listener.http-listener-1.port="$PAYARA_HTTP_INTERNAL"
    "${A[@]}" set configs.config.server-config.network-config.network-listeners.network-listener.http-listener-2.port="$PAYARA_TLS_INTERNAL"
    "${A[@]}" set-hazelcast-configuration --enabled=false --dynamic=true
    # Память: на Helios JVM без явного -Xmx пытается занять ~30 ГБ и падает.
    local opts
    opts="$("${A[@]}" list-jvm-options)"
    grep -q -- '-Xmx512m' <<<"$opts" && "${A[@]}" delete-jvm-options -Xmx512m
    grep -q -- '-Xmx384m' <<<"$opts" || "${A[@]}" create-jvm-options -Xmx384m
    grep -q -- '-Dsoa.config=' <<<"$opts" || "${A[@]}" create-jvm-options "-Dsoa.config=$CONF/grammy.properties"
    adm stop-domain "$DOMAIN"
    relocate_osgi_cache
}

# Кэш OSGi-бандлов Payara (~125 МБ) пересоздаётся при старте и не помещается в квоту:
# каталог домена osgi-cache - символическая ссылка на каталог вне домашнего (/var/tmp).
OSGI_CACHE_DIR="${OSGI_CACHE_DIR:-/var/tmp/$(id -un)-lab2-osgi-cache}"

relocate_osgi_cache() {
    local link="$PAYARA_DIR/glassfish/domains/$DOMAIN/osgi-cache"
    mkdir -p "$OSGI_CACHE_DIR" && chmod 700 "$OSGI_CACHE_DIR"
    if [[ ! -L "$link" ]]; then
        rm -rf "$link"
        ln -s "$OSGI_CACHE_DIR" "$link"
    fi
}

start_payara() {
    payara_running && return
    relocate_osgi_cache
    "$ASADMIN" start-domain "$DOMAIN"
}

deploy_wars() {
    log "Развёртывание WAR"
    [[ -f "$DIST/musicband.war" && -f "$DIST/grammy.war" && -f "$DIST/root.war" ]] || { echo "Нет WAR в $DIST" >&2; exit 1; }
    stop_tomcat
    rm -rf "$TOMCAT_DIR/webapps/"*
    cp "$DIST/musicband.war" "$TOMCAT_DIR/webapps/api#v1.war"
    # Корневой контекст: любой http-запрос вне приложений тоже перенаправляется на HTTPS.
    cp "$DIST/root.war" "$TOMCAT_DIR/webapps/ROOT.war"
    [[ -f "$DIST/client.war" ]] && cp "$DIST/client.war" "$TOMCAT_DIR/webapps/client.war"
    start_tomcat
    start_payara
    # Первый deploy после пересоздания OSGi-кэша иногда падает ("ServiceLocatorImpl ... shut down"):
    # повторяем один раз.
    adm deploy --force=true --name grammy "$DIST/grammy.war" \
        || adm deploy --force=true --name grammy "$DIST/grammy.war"
    adm deploy --force=true --name root "$DIST/root.war"
    # Квота: исходные WAR больше не нужны (Tomcat и Payara держат свои копии).
    rm -f "$DIST"/*.war
}

start_tomcat() {
    if [[ -f "$LAB2_HOME/tomcat.pid" ]] && kill -0 "$(cat "$LAB2_HOME/tomcat.pid")" 2>/dev/null; then
        return
    fi
    "$TOMCAT_DIR/bin/startup.sh"
}

stop_tomcat() {
    if [[ -f "$LAB2_HOME/tomcat.pid" ]]; then
        "$TOMCAT_DIR/bin/shutdown.sh" 10 -force >/dev/null 2>&1 || true
        rm -f "$LAB2_HOME/tomcat.pid"
    fi
}

gate_running() {
    [[ -f "$GATE_PID" ]] && kill -0 "$(cat "$GATE_PID")" 2>/dev/null
}

start_gate() {
    gate_running && return
    [[ -n "$PYTHON" ]] || { echo "Не найден python3 для https-gate.py" >&2; exit 1; }
    mkdir -p "$LAB2_HOME/logs"
    nohup "$PYTHON" "$LAB2_HOME/bin/https-gate.py" \
        "$TOMCAT_HTTPS_PORT:$TOMCAT_HTTPS_PORT:$TOMCAT_TLS_INTERNAL" "$TOMCAT_HTTP_PORT:$TOMCAT_HTTPS_PORT" \
        "$PAYARA_HTTPS_PORT:$PAYARA_HTTPS_PORT:$PAYARA_TLS_INTERNAL" "$PAYARA_HTTP_PORT:$PAYARA_HTTPS_PORT" \
        >> "$LAB2_HOME/logs/gate.log" 2>&1 < /dev/null &
    echo $! > "$GATE_PID"
    sleep 1
    gate_running || { echo "https-gate не запустился, см. $LAB2_HOME/logs/gate.log" >&2; exit 1; }
}

stop_gate() {
    gate_running && kill "$(cat "$GATE_PID")" || true
    rm -f "$GATE_PID"
}

wait_tomcat() {
    local i
    for i in $(seq 1 90); do
        curl -sk -o /dev/null --max-time 5 "https://localhost:$TOMCAT_HTTPS_PORT/api/v1/bands?size=1" && return
        sleep 2
    done
}

status() {
    wait_tomcat
    local url code
    for url in "https://localhost:$TOMCAT_HTTPS_PORT/api/v1/bands?size=1" \
               "https://localhost:$PAYARA_HTTPS_PORT/api/v1/grammy/band/0/participants/remove" \
               "https://localhost:$TOMCAT_HTTPS_PORT/client/" \
               "http://localhost:$TOMCAT_HTTP_PORT/api/v1/bands" \
               "http://localhost:$TOMCAT_HTTP_PORT/" \
               "http://localhost:$PAYARA_HTTP_PORT/api/v1/grammy/band/0/participants/remove" \
               "http://localhost:$PAYARA_HTTP_PORT/" \
               "http://localhost:$TOMCAT_HTTPS_PORT/client/" \
               "http://localhost:$PAYARA_HTTPS_PORT/api/v1/grammy/band/0/participants/remove"; do
        code=$(curl -sk -o /dev/null -X "$([[ $url == *grammy* ]] && echo POST || echo GET)" \
            -w '%{http_code} %{redirect_url}' --max-time 10 "$url" || true)
        printf '  %-80s %s\n' "$url" "$code"
    done
}

cmd="${1:-status}"
mkdir -p "$LAB2_HOME"
case "$cmd" in
    setup) setup_certs; write_conf; setup_tomcat; setup_payara ;;
    deploy) deploy_wars; start_gate; status ;;
    start) start_tomcat; start_payara; start_gate; status ;;
    stop) stop_gate; stop_tomcat; payara_running && adm stop-domain "$DOMAIN" || true ;;
    restart) "$0" stop; "$0" start ;;
    status) status ;;
    *) echo "Использование: $0 setup|deploy|start|stop|restart|status" >&2; exit 2 ;;
esac
