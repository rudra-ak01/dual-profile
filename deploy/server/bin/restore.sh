#!/usr/bin/env bash
# restore.sh --list                 list the backups in S3
# restore.sh <STAMP>                restore db-<STAMP>.sql.gz and uploads-<STAMP>.tar.gz from S3
# restore.sh --predeploy <FILE>     restore the database from a local pre-deploy dump
#
# Takes a safety backup of the current state first, then replaces the database (and uploads).
set -euo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
export AWS_DEFAULT_REGION="$REGION"

DB_NAME=$(sed -n 's/^DB_NAME=//p' /etc/portfolio/portfolio.env 2>/dev/null || true)
DB_NAME=${DB_NAME:-rudra_portfolio}
M=(mysql --defaults-extra-file=/root/.my.cnf)

confirm() {
  read -r -p "$1 Type RESTORE to continue: " answer
  [ "$answer" = "RESTORE" ] || { echo "Cancelled."; exit 1; }
}

case "${1:-}" in
  ""|--list)
    echo "Backups in s3://$BACKUP_BUCKET/daily/ (use the stamp):"
    aws s3 ls "s3://$BACKUP_BUCKET/daily/" | awk '{print $4}' | sed -n 's/^db-\(.*\)\.sql\.gz$/  \1/p' | sort
    echo "Local pre-deploy dumps:"
    ls -1t /var/lib/portfolio-ops/predeploy/ 2>/dev/null | sed 's/^/  /' || true
    exit 0 ;;
  --predeploy)
    FILE="${2:-}"
    [ -f "$FILE" ] || FILE="/var/lib/portfolio-ops/predeploy/$FILE"
    [ -f "$FILE" ] || { echo "No such dump: ${2:-}" >&2; exit 2; }
    confirm "This REPLACES the live database with $(basename "$FILE") (uploads are not touched)."
    /opt/portfolio/bin/backup.sh || echo "Warning: safety backup failed; continuing." >&2
    systemctl stop portfolio
    gzip -dc "$FILE" | "${M[@]}" "$DB_NAME"
    systemctl start portfolio
    echo "Database restored from $(basename "$FILE")."
    exit 0 ;;
esac

STAMP="$1"
[[ "$STAMP" =~ ^[0-9]{8}T[0-9]{6}Z$ ]] || { echo "Stamp must look like 20261224T023000Z (see --list)." >&2; exit 2; }

DIR=$(mktemp -d); trap 'rm -rf "$DIR"' EXIT
aws s3 cp --only-show-errors "s3://$BACKUP_BUCKET/daily/db-$STAMP.sql.gz" "$DIR/"
aws s3 cp --only-show-errors "s3://$BACKUP_BUCKET/daily/uploads-$STAMP.tar.gz" "$DIR/"
gzip -t "$DIR/db-$STAMP.sql.gz"
tar -tzf "$DIR/uploads-$STAMP.tar.gz" >/dev/null

confirm "This REPLACES the live database and uploads with the $STAMP backup."
/opt/portfolio/bin/backup.sh || echo "Warning: safety backup failed; continuing." >&2

systemctl stop portfolio
gzip -dc "$DIR/db-$STAMP.sql.gz" | "${M[@]}" "$DB_NAME"
rm -rf /var/lib/portfolio/uploads.previous
mv /var/lib/portfolio/uploads /var/lib/portfolio/uploads.previous
tar -xzf "$DIR/uploads-$STAMP.tar.gz" -C /var/lib/portfolio
chown -R portfolio:portfolio /var/lib/portfolio/uploads
chmod 750 /var/lib/portfolio/uploads
systemctl start portfolio
echo "Restored $STAMP. The replaced uploads are in /var/lib/portfolio/uploads.previous (delete when satisfied)."
