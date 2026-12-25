#!/usr/bin/env bash
# Daily self-check (cron, 06:00 UTC). Emails an alert for anything that needs attention:
#   - the app is not answering locally
#   - the TLS certificate expires within 14 days (Let's Encrypt no longer sends expiry emails)
#   - the last successful backup is older than 36 hours
#   - the root disk is more than 85% full
#   - a reboot is pending for a new kernel
set -uo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
PROBLEMS=()

curl -fsS -o /dev/null --max-time 10 http://127.0.0.1:8080/robots.txt \
  || PROBLEMS+=("The application is not answering on 127.0.0.1:8080 (systemctl status portfolio).")

CERT="/etc/letsencrypt/live/$DOMAIN/fullchain.pem"
if [ -f "$CERT" ] && ! openssl x509 -checkend $((14*24*3600)) -noout -in "$CERT" >/dev/null; then
  PROBLEMS+=("The TLS certificate expires on $(openssl x509 -enddate -noout -in "$CERT" | cut -d= -f2). Run: certbot renew; journalctl -t certbot")
fi

LAST=$(cat /var/lib/portfolio-ops/last-backup 2>/dev/null || echo 0)
if [ $(( $(date +%s) - LAST )) -gt $((36*3600)) ]; then
  PROBLEMS+=("No successful backup in the last 36 hours (journalctl -t portfolio-backup).")
fi

USED=$(df --output=pcent / | tail -n 1 | tr -dc '0-9')
[ "${USED:-0}" -gt 85 ] && PROBLEMS+=("Root disk is ${USED}% full (sudo du -xh / --max-depth=2 | sort -h | tail).")

RUNNING=$(uname -r)
NEWEST=$(rpm -q --last kernel 2>/dev/null | head -n 1 | awk '{print $1}' | sed 's/^kernel-//')
if [ -n "$NEWEST" ] && [ "$NEWEST" != "$RUNNING" ]; then
  PROBLEMS+=("Kernel $NEWEST is installed but $RUNNING is running: reboot at a quiet time (sudo reboot).")
fi

if [ ${#PROBLEMS[@]} -gt 0 ]; then
  /opt/portfolio/bin/notify.sh "Daily check: ${#PROBLEMS[@]} issue(s)" "$(printf -- '- %s\n' "${PROBLEMS[@]}")"
  exit 1
fi
logger -t portfolio-healthcheck "All checks passed"
