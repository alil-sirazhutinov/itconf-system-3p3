#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -e .env ]]; then
    echo "Файл .env уже существует"
    exit 0
fi
umask 077
set -C
password=$(openssl rand -hex 24)
sed "s/^DB_PASSWORD=$/DB_PASSWORD=$password/" .env.example > .env
echo "Создан .env с правами 600"
