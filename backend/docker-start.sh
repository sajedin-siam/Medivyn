#!/bin/sh
set -eu
if [ -n "${RENDER_DATABASE_URL:-}" ] && [ -z "${DB_URL:-}" ]; then
  case "$RENDER_DATABASE_URL" in
    postgresql://*@*/*) export DB_URL="jdbc:postgresql://${RENDER_DATABASE_URL##*@}" ;;
    *) echo 'The API requires a Render PostgreSQL connection string' >&2; exit 1 ;;
  esac
fi

if [ "$(id -u)" -eq 0 ]; then
  if [ "${REPORTS_STORE:-local}" = local ]; then
    install -d -m 0700 -o app -g "$(id -gn app)" "$REPORTS_DIR"
  fi
  exec setpriv --reuid app --regid "$(id -gn app)" --init-groups -- "$@"
fi
exec "$@"
