#!/usr/bin/env bash
# notify.sh "<subject>" "<message>"
# Logs the alert and emails it through the SNS topic portfolio-alerts (if it exists).
# Never fails, so callers can use it inside error handlers.
set -uo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
SUBJECT="[portfolio] ${1:-alert}"
MESSAGE="${2:-(no details)}"$'\n\n'"Host: $(hostname)  Time: $(date -u +%FT%TZ)"
logger -t portfolio-alert -- "$SUBJECT: ${2:-}"
if [ -n "${ALERT_TOPIC_ARN:-}" ]; then
  aws sns publish --region "$REGION" --topic-arn "$ALERT_TOPIC_ARN" \
      --subject "${SUBJECT:0:99}" --message "$MESSAGE" >/dev/null 2>&1 \
    || logger -t portfolio-alert "SNS publish failed (does the topic exist?)"
fi
exit 0
