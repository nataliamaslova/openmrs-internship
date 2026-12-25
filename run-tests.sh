#!/usr/bin/env bash
# Запуск автотестов локально.
# Использование: ./run-tests.sh [api|ui|all]   (без аргумента — all)
set -e

case "${1:-all}" in
  api)
    echo "== Запускаю API-тесты =="
    mvn clean test -Dtest="org.openmrs.testing.api.**"
    ;;
  ui)
    echo "== Запускаю UI-тесты =="
    mvn clean test -Dtest="org.openmrs.testing.ui.**"
    ;;
  all)
    echo "== Запускаю все тесты =="
    mvn clean test
    ;;
  *)
    echo "Использование: $0 [api|ui|all]"
    exit 1
    ;;
esac