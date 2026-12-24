#!/bin/sh
# The user the API connects as. It owns no tables, so row-level security applies to it.
# psql quotes the password itself, so any character in it is safe.
set -e
psql -v ON_ERROR_STOP=1 -v password="$DATABASE_APP_PASSWORD" -U "$POSTGRES_USER" -d "$POSTGRES_DB" <<'SQL'
create role beatbook_app login password :'password';
SQL
