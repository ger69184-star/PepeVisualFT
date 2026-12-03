#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if ! command -v java >/dev/null 2>&1; then
    echo 'Нужен JDK 21. Установите Java и добавьте её в PATH.' >&2
    exit 1
fi
sh ./gradlew clean build --console=plain "$@"
printf '\nГотовый мод: build/distribution/ (только игровой JAR, без исходников).\n'
