#!/usr/bin/env bash
# Скачать образ браузера для Selenoid. Selenoid запускает скачанные образы
# Запуск: BROWSER=chrome selenoid/pull-browsers.sh (chrome по умолчанию)
set -euo pipefail
ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
BROWSER="${BROWSER:-chrome}"
image=$(jq -er --arg browser "$BROWSER" \
  '.[$browser] as $b | $b.versions[$b.default].image // empty' \
  "$ROOT_DIR/selenoid/browsers.json")
if ! docker image inspect "$image" >/dev/null 2>&1; then
  docker pull "$image"
fi
