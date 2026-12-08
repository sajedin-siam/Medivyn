#!/usr/bin/env bash
# Back up the database and encrypted reports together, keeping completed backups for 14 days.
# Cron: 0 3 * * * /home/ubuntu/Medivyn/deploy/backup.sh >> /home/ubuntu/backup.log 2>&1
set -euo pipefail
umask 077
cd "$(dirname "$0")"
out="${BACKUP_DIR:-$HOME/backups}"
mkdir -p -- "$out"
stamp=$(date -u +%Y-%m-%dT%H%M%SZ)
stage=$(mktemp -d "$out/.partial-$stamp-XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT
docker compose exec -T db pg_dumpall --clean --if-exists -U mediconnect | gzip > "$stage/db.sql.gz"
docker compose exec -T backend tar czf - -C /data reports > "$stage/reports.tar.gz"
destination="$out/backup-$stamp-${stage##*-}"
mv -T -- "$stage" "$destination"
find "$out" -mindepth 1 -maxdepth 1 -type d -name 'backup-20??-??-??T??????Z-????????' -mtime +14 -exec rm -rf -- {} +
echo "$(date) backup written to $destination"
