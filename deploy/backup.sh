#!/usr/bin/env bash
# Daily backup of the database and the encrypted report files, keeping the last 14 days.
# Add to cron on the server:  0 3 * * * /home/ubuntu/Medivyn/deploy/backup.sh >> /home/ubuntu/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
out="${BACKUP_DIR:-$HOME/backups}"
mkdir -p "$out"
stamp=$(date +%F)
docker compose exec -T db pg_dumpall --clean --if-exists -U mediconnect | gzip > "$out/db-$stamp.sql.gz"
docker compose exec -T backend tar czf - -C /data reports > "$out/reports-$stamp.tar.gz"
find "$out" -name '*.gz' -mtime +14 -delete
echo "$(date) backup written to $out"
