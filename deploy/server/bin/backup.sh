#!/usr/bin/env bash
# Daily backup (cron, 02:30 UTC): MySQL dump + uploads → s3://$BACKUP_BUCKET/daily/
# Verifies the dump before uploading and emails an alert if anything fails.
set -Eeuo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
export AWS_DEFAULT_REGION="$REGION"

trap '/opt/portfolio/bin/notify.sh "Backup FAILED" "backup.sh failed at line $LINENO. Details: journalctl -t portfolio-backup"' ERR

DB_NAME=$(sed -n 's/^DB_NAME=//p' /etc/portfolio/portfolio.env 2>/dev/null || true)
DB_NAME=${DB_NAME:-rudra_portfolio}
STAMP=$(date -u +%Y%m%dT%H%M%SZ)
DIR=$(mktemp -d)
trap 'rm -rf "$DIR"' EXIT

DB_FILE="$DIR/db-$STAMP.sql.gz"
UP_FILE="$DIR/uploads-$STAMP.tar.gz"

mysqldump --defaults-extra-file=/root/.my.cnf --single-transaction --no-tablespaces \
          --routines --triggers --set-gtid-purged=OFF "$DB_NAME" | gzip > "$DB_FILE"
# A complete dump ends with "-- Dump completed"; anything else means it was cut short.
LAST_LINE=$(gzip -dc "$DB_FILE" | tail -n 1)
[[ "$LAST_LINE" == *"Dump completed"* ]] || { echo "Dump is incomplete: $DB_FILE" >&2; false; }

tar -czf "$UP_FILE" -C /var/lib/portfolio uploads
tar -tzf "$UP_FILE" >/dev/null

aws s3 cp --only-show-errors "$DB_FILE" "s3://$BACKUP_BUCKET/daily/"
aws s3 cp --only-show-errors "$UP_FILE" "s3://$BACKUP_BUCKET/daily/"

date -u +%s > /var/lib/portfolio-ops/last-backup
echo "Backup $STAMP OK: db $(du -h "$DB_FILE" | cut -f1), uploads $(du -h "$UP_FILE" | cut -f1)"
