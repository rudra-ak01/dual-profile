#!/usr/bin/env bash
# Writes /etc/portfolio/portfolio.env from SSM Parameter Store (/portfolio/prod/*).
# Run by systemd (ExecStartPre=+) before every start of portfolio.service.
set -euo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf

OUT=/etc/portfolio/portfolio.env
TMP=$(mktemp /etc/portfolio/.env.XXXXXX)
trap 'rm -f "$TMP"' EXIT

aws ssm get-parameters-by-path --region "$REGION" --path /portfolio/prod --recursive --with-decryption \
    --query 'Parameters[].[Name,Value]' --output text \
  | while IFS=$'\t' read -r name value; do
      key="${name##*/}"
      [[ "$key" =~ ^[A-Z][A-Z0-9_]*$ ]] || { echo "Skipping invalid parameter name: $name" >&2; continue; }
      printf '%s=%s\n' "$key" "$value"
    done > "$TMP"

for required in SPRING_PROFILES_ACTIVE DB_HOST DB_NAME DB_USERNAME DB_PASSWORD PORTFOLIO_MEDIA_DIR; do
  grep -q "^$required=" "$TMP" || { echo "Missing parameter /portfolio/prod/$required" >&2; exit 1; }
done

chown root:portfolio "$TMP"
chmod 640 "$TMP"
mv -f "$TMP" "$OUT"
trap - EXIT
