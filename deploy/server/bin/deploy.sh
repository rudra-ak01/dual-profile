#!/usr/bin/env bash
# deploy.sh portfolio-<name>.jar
# Activates a release from s3://$ARTIFACT_BUCKET/releases/: dumps the database, switches the
# symlink, restarts, checks health and rolls back automatically if the new version is unhealthy.
# Used by the pipeline (through the SSM document Portfolio-Deploy) and for manual deploys.
set -Eeuo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
export AWS_DEFAULT_REGION="$REGION"

NAME="${1:-}"
[[ "$NAME" =~ ^portfolio-[A-Za-z0-9-]{1,40}\.jar$ ]] || { echo "Refusing unexpected release name: '$NAME'" >&2; exit 2; }

# One deploy at a time.
exec 9>/run/portfolio-deploy.lock
flock -n 9 || { echo "Another deploy is already running." >&2; exit 3; }

RELEASES=/opt/portfolio/releases
LINK=/opt/portfolio/app.jar
OPS=/var/lib/portfolio-ops
DB_NAME=$(sed -n 's/^DB_NAME=//p' /etc/portfolio/portfolio.env 2>/dev/null || true)
DB_NAME=${DB_NAME:-rudra_portfolio}

TMP=$(mktemp /opt/portfolio/incoming/XXXXXX.jar)
trap 'rm -f "$TMP"' EXIT

echo "Downloading $NAME"
aws s3 cp --only-show-errors "s3://$ARTIFACT_BUCKET/releases/$NAME" "$TMP"
unzip -tq "$TMP" >/dev/null || { echo "$NAME is not a valid JAR." >&2; exit 4; }

# A quick local dump before every deploy: migrations cannot be rolled back, data can be restored.
if [ -f /root/.my.cnf ]; then
  DUMP="$OPS/predeploy/db-$(date -u +%Y%m%dT%H%M%SZ).sql.gz"
  mysqldump --defaults-extra-file=/root/.my.cnf --single-transaction --no-tablespaces \
            --routines --triggers --set-gtid-purged=OFF "$DB_NAME" | gzip > "$DUMP"
  chmod 600 "$DUMP"
  ls -1t "$OPS"/predeploy/db-*.sql.gz 2>/dev/null | tail -n +6 | xargs -r rm -f
  echo "Pre-deploy database dump: $DUMP"
else
  echo "Warning: /root/.my.cnf missing (setup-db.sh not run?); skipping pre-deploy dump." >&2
fi

install -o root -g portfolio -m 0640 "$TMP" "$RELEASES/$NAME"
PREVIOUS=$(readlink -f "$LINK" 2>/dev/null || true)

healthy() {
  curl -fsS -o /dev/null --max-time 5  http://127.0.0.1:8080/robots.txt &&
  curl -fsS -o /dev/null --max-time 10 http://127.0.0.1:8080/
}

ln -sfn "$RELEASES/$NAME" "$LINK"
echo "Restarting portfolio with $NAME"
systemctl restart portfolio

for _ in $(seq 1 75); do                          # up to ~2.5 minutes
  if healthy; then
    echo "$NAME" > "$OPS/current-release"
    # Keep the five newest releases, never the live or previous one.
    ls -1t "$RELEASES"/portfolio-*.jar | tail -n +6 \
      | grep -vxF -e "$RELEASES/$NAME" -e "${PREVIOUS:-/nonexistent}" | xargs -r rm -f
    echo "Deployed $NAME"
    exit 0
  fi
  sleep 2
done

echo "Health check failed for $NAME; rolling back to ${PREVIOUS:-nothing}" >&2
journalctl -u portfolio -n 80 --no-pager >&2 || true
if [ -n "$PREVIOUS" ] && [ -f "$PREVIOUS" ] && [ "$PREVIOUS" != "$RELEASES/$NAME" ]; then
  ln -sfn "$PREVIOUS" "$LINK"
  systemctl restart portfolio
  for _ in $(seq 1 75); do healthy && break; sleep 2; done
  if healthy; then
    /opt/portfolio/bin/notify.sh "Deploy of $NAME failed, rolled back" \
      "The new release did not become healthy. $(basename "$PREVIOUS") is live again. Check the pipeline log or: journalctl -u portfolio"
  else
    /opt/portfolio/bin/notify.sh "SITE DOWN: deploy and rollback both failed" \
      "Neither $NAME nor $(basename "$PREVIOUS") became healthy. Investigate now: journalctl -u portfolio"
  fi
else
  /opt/portfolio/bin/notify.sh "Deploy of $NAME failed" "No previous release to roll back to. journalctl -u portfolio"
fi
exit 1
