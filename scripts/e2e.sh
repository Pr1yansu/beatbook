#!/bin/sh
# Builds everything, tests it in a real browser, then removes it.
# Has its own ports and database, so it never touches your local data.
set -e
cd "$(dirname "$0")/.."

export DB_PORT=5545 API_PORT=8081 WEB_PORT=3001 PRETEND_PORT=9401
stack="docker compose -p beatbook-e2e -f compose.yaml -f apps/web/e2e/compose.yaml --profile app"

trap '$stack down -v --remove-orphans' EXIT
$stack up -d --build --wait || { $stack logs api web; exit 1; }

# In brackets, because the clean-up needs this folder again.
(cd apps/web && BASE_URL="http://localhost:$WEB_PORT" API_URL="http://localhost:$API_PORT" \
  PRETEND_URL="http://localhost:$PRETEND_PORT" npx playwright test "$@")
