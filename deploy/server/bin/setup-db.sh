#!/usr/bin/env bash
# One-time database setup, safe to re-run:
#   - replaces MySQL's temporary root password with a generated one, kept in /root/.my.cnf (root-only)
#   - creates the app database and the app user 'portfolio'@'127.0.0.1'
#   - stores the app password directly in Parameter Store (/portfolio/prod/DB_PASSWORD); it is never printed
#
#   sudo /opt/portfolio/bin/setup-db.sh            # first time
#   sudo /opt/portfolio/bin/setup-db.sh --rotate   # new app password, then restarts the app
set -euo pipefail
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf

DB_NAME=rudra_portfolio
DB_USER=portfolio
ROTATE=0; [ "${1:-}" = "--rotate" ] && ROTATE=1

# 30 random characters plus a fixed tail, so MySQL's validate_password policy
# (upper case, lower case, digit, special character) is always satisfied.
gen() { printf '%s_Aa9' "$(openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | cut -c1-30)"; }

# ---- root password
if [ ! -f /root/.my.cnf ]; then
  TEMP=$(grep 'temporary password' /var/log/mysqld.log | tail -n 1 | awk '{print $NF}')
  [ -n "$TEMP" ] || { echo "No temporary root password in /var/log/mysqld.log. Is MySQL running?" >&2; exit 1; }
  ROOT_PW=$(gen)
  mysql --connect-expired-password -u root -p"$TEMP" \
        -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$ROOT_PW';" 2>/dev/null
  ( umask 077; printf '[client]\nuser=root\npassword="%s"\n' "$ROOT_PW" > /root/.my.cnf )
  echo "MySQL root password set and stored in /root/.my.cnf (readable by root only)."
fi
M=(mysql --defaults-extra-file=/root/.my.cnf)

# ---- remove what mysql_secure_installation would remove
"${M[@]}" -e "DELETE FROM mysql.user WHERE user=''; DROP DATABASE IF EXISTS test; FLUSH PRIVILEGES;"

# ---- database and app user
"${M[@]}" -e "CREATE DATABASE IF NOT EXISTS \`$DB_NAME\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
EXISTS=$("${M[@]}" -Nse "SELECT COUNT(*) FROM mysql.user WHERE user='$DB_USER' AND host='127.0.0.1';")

if [ "$EXISTS" = "1" ] && [ "$ROTATE" -eq 0 ]; then
  echo "App user already exists. Nothing to change (use --rotate for a new password)."
  exit 0
fi

APP_PW=$(gen)
if [ "$EXISTS" = "1" ]; then
  "${M[@]}" -e "ALTER USER '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$APP_PW';"
else
  "${M[@]}" <<SQL
CREATE USER '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$APP_PW';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
  ON \`$DB_NAME\`.* TO '$DB_USER'@'127.0.0.1';
SQL
fi

# ---- store in Parameter Store without ever printing it
PWFILE=$(mktemp); trap 'rm -f "$PWFILE"' EXIT
printf '%s' "$APP_PW" > "$PWFILE"
aws ssm put-parameter --region "$REGION" --name /portfolio/prod/DB_PASSWORD \
    --type SecureString --overwrite --value "file://$PWFILE" >/dev/null
echo "App database '$DB_NAME' and user '$DB_USER'@'127.0.0.1' ready; password stored in /portfolio/prod/DB_PASSWORD."

if [ "$ROTATE" -eq 1 ] && systemctl is-active --quiet portfolio; then
  systemctl restart portfolio && echo "Application restarted with the new password."
fi
