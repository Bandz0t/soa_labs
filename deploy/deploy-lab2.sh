#!/usr/bin/env bash
# =============================================================================
# Сборка и развёртывание лабораторной №2 на Helios (запускается ЛОКАЛЬНО).
#   deploy/deploy-lab2.sh            - сборка, загрузка, setup (идемпотентно) и deploy
#   deploy/deploy-lab2.sh status     - любая команда передаётся в ~/soa-lab2/bin/lab2.sh
# SSH-хост берётся из ~/.ssh/config (по умолчанию helios.se.ifmo.ru, порт 2222).
# =============================================================================
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
HELIOS="${HELIOS:-helios.se.ifmo.ru}"
SSH_OPTS=(-o BatchMode=yes -o ConnectTimeout=20)
REMOTE_HOME="soa-lab2"

if [[ $# -gt 0 ]]; then
    exec ssh "${SSH_OPTS[@]}" "$HELIOS" "~/$REMOTE_HOME/bin/lab2.sh $*"
fi

echo "==> Сборка (mvn package)"
(cd "$REPO_ROOT/services" && mvn -q -B package -DskipTests)

STAGE="$(mktemp -d)"
trap 'rm -rf "$STAGE"' EXIT
mkdir -p "$STAGE/dist" "$STAGE/bin" "$STAGE/tomcat"
cp "$REPO_ROOT/services/musicband-service/target/musicband.war" "$STAGE/dist/"
cp "$REPO_ROOT/services/grammy-service/target/grammy.war" "$STAGE/dist/"
cp "$REPO_ROOT/services/root-redirect/target/root.war" "$STAGE/dist/"
if [[ -f "$REPO_ROOT/services/client/target/client.war" ]]; then
    cp "$REPO_ROOT/services/client/target/client.war" "$STAGE/dist/"
fi
cp "$REPO_ROOT/deploy/helios/lab2.sh" "$REPO_ROOT/deploy/helios/https-gate.py" "$REPO_ROOT/deploy/gen-certs.sh" "$STAGE/bin/"
cp "$REPO_ROOT/deploy/tomcat/server.xml" "$STAGE/tomcat/"

echo "==> Загрузка на $HELIOS:~/$REMOTE_HOME"
ssh "${SSH_OPTS[@]}" "$HELIOS" "mkdir -p ~/$REMOTE_HOME && chmod 700 ~/$REMOTE_HOME"
rsync -rlt --chmod=Du=rwx,Dgo=,Fu=rw,Fgo= -e "ssh ${SSH_OPTS[*]}" "$STAGE/" "$HELIOS:$REMOTE_HOME/"
ssh "${SSH_OPTS[@]}" "$HELIOS" "chmod 700 ~/$REMOTE_HOME/bin/*.sh && ~/$REMOTE_HOME/bin/lab2.sh setup && ~/$REMOTE_HOME/bin/lab2.sh deploy"
