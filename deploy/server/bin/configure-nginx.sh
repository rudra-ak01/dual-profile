#!/usr/bin/env bash
# Renders the Nginx configuration for $DOMAIN: HTTPS if a certificate exists, otherwise HTTP only
# (enough for the Let's Encrypt challenge). Called by bootstrap.sh and enable-https.sh.
set -euo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf
CFG=/opt/portfolio/config
render() { sed "s/__DOMAIN__/$DOMAIN/g" "$1" > "$2"; chmod 644 "$2"; }

install -d -m 755 /etc/nginx/snippets /var/www/letsencrypt
install -m 644 "$CFG/nginx.conf" /etc/nginx/nginx.conf
install -m 644 "$CFG/nginx-proxy.conf" /etc/nginx/snippets/portfolio-proxy.conf
rm -f /etc/nginx/conf.d/default.conf

if [ -f "/etc/letsencrypt/live/$DOMAIN/fullchain.pem" ]; then
  render "$CFG/nginx-tls.conf"   /etc/nginx/snippets/portfolio-tls.conf
  render "$CFG/nginx-https.conf" /etc/nginx/conf.d/portfolio.conf
  MODE=HTTPS
else
  render "$CFG/nginx-http.conf"  /etc/nginx/conf.d/portfolio.conf
  MODE="HTTP only (run enable-https.sh once DNS points here)"
fi

# "http2 on;" needs Nginx 1.25.1+; older versions use "listen 443 ssl http2;".
VERSION=$(nginx -v 2>&1 | sed -n 's|.*nginx/\([0-9.]*\).*|\1|p')
if [ "$(printf '%s\n' 1.25.1 "$VERSION" | sort -V | head -n 1)" != "1.25.1" ]; then
  sed -i '/http2 on;/d; s/listen 443 ssl;/listen 443 ssl http2;/' /etc/nginx/conf.d/portfolio.conf
fi

nginx -t -q
systemctl enable --quiet nginx
systemctl reload-or-restart nginx
echo "Nginx $VERSION configured for $DOMAIN: $MODE"
