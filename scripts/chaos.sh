#!/bin/sh
# Runs the Chaos lab: hundreds of unreliable phones against the real API, which gets killed on the way.
# Has its own port and database, so it never touches your local data.
#
#   sh scripts/chaos.sh                                        a small run, as in CI
#   sh scripts/chaos.sh --phones=1000 --orders=20000 --kills=2 --seconds=60
#   sh scripts/chaos.sh --record --seed=42                     also shows the result on the admin screen
set -e
cd "$(dirname "$0")/.."

record=
if [ "$1" = "--record" ]; then record=yes; shift; fi

stack="docker compose -p beatbook-chaos -f compose.yaml -f infra/chaos/compose.yaml"
trap '$stack down -v --remove-orphans' EXIT

(cd apps/api && sh ./mvnw -q -B package -DskipTests)
(cd apps/chaos && sh ./mvnw -q -B package)
DB_PORT=5547 $stack up -d --wait postgres

run=apps/chaos/target/run
mkdir -p $run
(
  cd $run
  "${JAVA_HOME:+$JAVA_HOME/bin/}java" -jar ../chaos-0.1.0-SNAPSHOT.jar \
    --api-jar=../../../api/target/api-0.1.0-SNAPSHOT.jar --out=report.json "$@"
)

if [ -n "$record" ]; then
  { printf "insert into chaos_run (ran_at, report) values (now(), \$report\$"
    cat $run/report.json
    printf "\$report\$);"
  } | docker compose exec -T postgres psql -q -U beatbook_owner -d beatbook
  echo "Recorded. Sign in as an admin and open Chaos lab."
fi
