#!/usr/bin/env bash
# Генерация самоподписанных сертификатов для сервисов лабораторной №2.
#   musicband.p12 - ключ HTTPS-коннектора Tomcat (MusicBand Service + клиент)
#   grammy.p12    - ключ HTTPS-листенера Payara (Grammy Service)
#   grammy-trust.p12 - доверенные сертификаты для Grammy (вызывает MusicBand)
#   client-trust.p12 - доверенные сертификаты для клиента (вызывает оба сервиса)
# Использование: deploy/gen-certs.sh <каталог> [пароль]
set -euo pipefail

OUT="${1:?Укажите каталог для ключей}"
PASS="${2:-changeit}"
KEYTOOL="${KEYTOOL:-keytool}"
JOPT="-J-Xmx64m"
SAN="SAN=dns:localhost,dns:helios.cs.ifmo.ru,dns:helios.se.ifmo.ru,dns:se.ifmo.ru,ip:127.0.0.1"
DAYS=825

mkdir -p "$OUT"
cd "$OUT"

gen() {
    local name="$1"
    if [[ -f "$name.p12" ]]; then
        echo "  $name.p12 уже существует - пропуск"
    else
        "$KEYTOOL" $JOPT -genkeypair -alias "$name" -keyalg RSA -keysize 2048 -validity "$DAYS" \
            -dname "CN=$name.soa-lab2.localhost, OU=SOA Lab2, O=ITMO, C=RU" -ext "$SAN" \
            -storetype PKCS12 -keystore "$name.p12" -storepass "$PASS" -keypass "$PASS" -noprompt
    fi
    "$KEYTOOL" $JOPT -exportcert -alias "$name" -keystore "$name.p12" -storepass "$PASS" -rfc -file "$name.crt" >/dev/null
}

trust() {
    local store="$1"; shift
    rm -f "$store.p12"
    for cert in "$@"; do
        "$KEYTOOL" $JOPT -importcert -noprompt -alias "$cert" -file "$cert.crt" \
            -storetype PKCS12 -keystore "$store.p12" -storepass "$PASS" >/dev/null
    done
}

gen musicband
gen grammy
trust grammy-trust musicband
trust client-trust musicband grammy
chmod 600 ./*.p12
echo "Сертификаты готовы в $(pwd): $(ls)"
