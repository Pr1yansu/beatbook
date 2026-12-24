#!/bin/sh
# Works through a day without signal on the connected phone or emulator, against a real API.
# Has its own port and database, so it never touches your local data.
set -e
cd "$(dirname "$0")/.."

export DB_PORT=5546 API_PORT=8082
stack="docker compose -p beatbook-phone --profile app"

trap '$stack down -v --remove-orphans' EXIT
$stack up -d --build --wait api || { $stack logs api; exit 1; }

# Lets the phone reach this computer's API at its own localhost.
adb reverse "tcp:$API_PORT" "tcp:$API_PORT"

cd apps/mobile
flutter test integration_test --dart-define="API_URL=http://localhost:$API_PORT" "$@"
