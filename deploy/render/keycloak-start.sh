#!/bin/bash
set -eu
: "${RENDER_DATABASE_URL:?Render must supply the Keycloak database URL}"
: "${RENDER_EXTERNAL_URL:?Render must supply the public Keycloak URL}"
: "${APP_URL:?Set APP_URL to the production Vercel origin}"
case "$RENDER_DATABASE_URL" in
  postgresql://*@*/*) export KC_DB_URL="jdbc:postgresql://${RENDER_DATABASE_URL##*@}" ;;
  *) echo 'Keycloak requires a Render PostgreSQL connection string' >&2; exit 1 ;;
esac
if [ -n "${KC_DB_SCHEMA:-}" ]; then
  export KC_DB_URL="${KC_DB_URL}?currentSchema=${KC_DB_SCHEMA}"
fi
export GOOGLE_CLIENT_ID="${GOOGLE_CLIENT_ID:-unconfigured}"
export GOOGLE_CLIENT_SECRET="${GOOGLE_CLIENT_SECRET:-unconfigured}"
exec /opt/keycloak/bin/kc.sh start --optimized --import-realm \
  --hostname="$RENDER_EXTERNAL_URL" --proxy-headers=xforwarded --http-enabled=true --http-port="${PORT:-10000}"
