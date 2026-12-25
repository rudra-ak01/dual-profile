#!/usr/bin/env bash
# Gets a Let's Encrypt certificate for $DOMAIN and www.$DOMAIN, then switches Nginx to HTTPS.
# Run once, after both names resolve to this instance. Renewal is automatic (cron).
set -euo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf

for host in "$DOMAIN" "www.$DOMAIN"; do
  if ! curl -fsS -o /dev/null --max-time 10 "http://$host/robots.txt"; then
    echo "http://$host/robots.txt is not reachable yet. Check that DNS points here (nslookup $host)" >&2
    echo "and that the app is deployed (curl -I http://127.0.0.1:8080/), then try again." >&2
    exit 1
  fi
done

certbot certonly --webroot -w /var/www/letsencrypt \
  -d "$DOMAIN" -d "www.$DOMAIN" \
  --agree-tos -m "$LETSENCRYPT_EMAIL" --no-eff-email --non-interactive --keep-until-expiring

/opt/portfolio/bin/configure-nginx.sh
certbot renew --dry-run -q && echo "Automatic renewal test passed."
echo "HTTPS enabled: https://$DOMAIN"
