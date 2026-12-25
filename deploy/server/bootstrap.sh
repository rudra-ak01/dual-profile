#!/usr/bin/env bash
# Sets up (or updates) the portfolio server on Amazon Linux 2023. Safe to re-run.
#
#   sudo bash bootstrap.sh --domain example.com --email you@example.com
#   sudo bash bootstrap.sh --scripts-only      # after changing deploy/server: refresh scripts and configs only
#
# What it does: OS updates and hardening, swap, Java 25, MySQL 8.4 (localhost only), Nginx,
# certbot, the systemd service, log shipping, cron jobs and the CloudWatch agent.
# It never touches the database contents, uploads or releases.
set -Eeuo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DOMAIN="" EMAIL="" SCRIPTS_ONLY=0
while [ $# -gt 0 ]; do
  case "$1" in
    --domain)       DOMAIN="${2:-}"; shift 2 ;;
    --email)        EMAIL="${2:-}"; shift 2 ;;
    --scripts-only) SCRIPTS_ONLY=1; shift ;;
    -h|--help)      sed -n '2,10p' "$0"; exit 0 ;;
    *) echo "Unknown option: $1" >&2; exit 2 ;;
  esac
done

[ "$(id -u)" -eq 0 ] || { echo "Run with sudo." >&2; exit 1; }
log() { printf '\n\033[1m==> %s\033[0m\n' "$*"; }
trap 'echo "bootstrap.sh failed at line $LINENO" >&2' ERR

# Strip Windows line endings in case the bundle was packed on Windows.
find "$HERE" -type f -exec sed -i 's/\r$//' {} +

# ---------------------------------------------------------------- settings
if [ "$SCRIPTS_ONLY" -eq 1 ]; then
  [ -f /etc/portfolio/deploy.conf ] || { echo "Run a full bootstrap first." >&2; exit 1; }
else
  [[ "$DOMAIN" =~ ^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$ ]] \
    || { echo "--domain is required, lower case, without www (e.g. example.com)" >&2; exit 2; }
  [[ "$EMAIL" =~ ^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$ ]] \
    || { echo "--email is required (used for Let's Encrypt registration)" >&2; exit 2; }

  log "Discovering region and account"
  TOKEN=$(curl -fsS -X PUT http://169.254.169.254/latest/api/token -H 'X-aws-ec2-metadata-token-ttl-seconds: 300')
  REGION=$(curl -fsS -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/placement/region)
  ACCOUNT_ID=$(aws sts get-caller-identity --region "$REGION" --query Account --output text)
  echo "Region $REGION, account $ACCOUNT_ID"

  install -d -m 750 /etc/portfolio
  cat > /etc/portfolio/deploy.conf <<EOF
# Written by bootstrap.sh. Read by the scripts in /opt/portfolio/bin.
REGION=$REGION
ACCOUNT_ID=$ACCOUNT_ID
ARTIFACT_BUCKET=portfolio-artifacts-$ACCOUNT_ID
BACKUP_BUCKET=portfolio-backups-$ACCOUNT_ID
ALERT_TOPIC_ARN=arn:aws:sns:$REGION:$ACCOUNT_ID:portfolio-alerts
DOMAIN=$DOMAIN
LETSENCRYPT_EMAIL=$EMAIL
EOF
  chmod 600 /etc/portfolio/deploy.conf
fi
# shellcheck source=/dev/null
. /etc/portfolio/deploy.conf

# ---------------------------------------------------------------- OS
if [ "$SCRIPTS_ONLY" -eq 0 ]; then
  log "Updating the OS and installing packages"
  dnf -y upgrade --releasever=latest
  dnf -y install cronie logrotate rsyslog nginx python3 dnf-automatic tar gzip unzip \
                 amazon-cloudwatch-agent
  timedatectl set-timezone UTC
  hostnamectl set-hostname portfolio-web

  log "Automatic security updates"
  sed -i 's/^upgrade_type.*/upgrade_type = security/; s/^apply_updates.*/apply_updates = yes/' /etc/dnf/automatic.conf
  systemctl enable --now dnf-automatic.timer

  log "Hardening"
  # No inbound SSH is ever used (Session Manager instead), so the daemon is not needed at all.
  systemctl disable --now sshd.service sshd.socket 2>/dev/null || true
  cat > /etc/sysctl.d/90-portfolio.conf <<'EOF'
vm.swappiness = 10
net.ipv4.tcp_syncookies = 1
net.ipv4.conf.all.rp_filter = 1
net.ipv4.conf.all.accept_redirects = 0
net.ipv4.conf.all.send_redirects = 0
net.ipv4.conf.all.accept_source_route = 0
kernel.kptr_restrict = 2
kernel.dmesg_restrict = 1
EOF
  sysctl --system >/dev/null

  log "Swap (2 GiB)"
  if ! grep -qx /swapfile <<< "$(swapon --show=NAME --noheadings)"; then
    if [ ! -f /swapfile ]; then
      dd if=/dev/zero of=/swapfile bs=1M count=2048 status=none
      chmod 600 /swapfile
      mkswap /swapfile >/dev/null
    fi
    swapon /swapfile
  fi
  grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab

  log "Java 25 (Amazon Corretto)"
  if ! grep -q 'version "25' <<< "$(java -version 2>&1 || true)"; then
    if ! dnf -y install java-25-amazon-corretto-headless; then
      case "$(uname -m)" in aarch64) J=aarch64 ;; x86_64) J=x64 ;; *) echo "Unsupported CPU" >&2; exit 1 ;; esac
      dnf -y install "https://corretto.aws/downloads/latest/amazon-corretto-25-$J-linux-jdk.rpm"
    fi
  fi
  java -version 2>&1 | head -n 1

  log "MySQL 8.4 (localhost only)"
  if ! rpm -q mysql-community-server >/dev/null 2>&1; then
    rpm --import https://repo.mysql.com/RPM-GPG-KEY-mysql-2023
    rpm -q mysql84-community-release >/dev/null 2>&1 \
      || dnf -y install https://dev.mysql.com/get/mysql84-community-release-el9-1.noarch.rpm
    dnf -y install mysql-community-server
  fi

  log "Certbot"
  if [ ! -x /opt/certbot/bin/certbot ]; then
    python3 -m venv /opt/certbot
    /opt/certbot/bin/pip install --quiet --upgrade pip
  fi
  /opt/certbot/bin/pip install --quiet --upgrade certbot
  ln -sf /opt/certbot/bin/certbot /usr/bin/certbot
fi

# ---------------------------------------------------------------- users and folders
log "Service user and folders"
id portfolio >/dev/null 2>&1 || useradd --system --home-dir /opt/portfolio --shell /sbin/nologin portfolio
install -d -m 755 -o root -g root      /opt/portfolio /opt/portfolio/releases /opt/portfolio/config
install -d -m 750 -o root -g root      /opt/portfolio/bin
install -d -m 700 -o root -g root      /opt/portfolio/incoming /var/lib/portfolio-ops /var/lib/portfolio-ops/predeploy
install -d -m 750 -o portfolio -g portfolio /var/lib/portfolio /var/lib/portfolio/uploads
install -d -m 755 -o root -g root      /var/log/portfolio /var/www/letsencrypt
chown root:portfolio /etc/portfolio && chmod 750 /etc/portfolio

# ---------------------------------------------------------------- scripts and configs
log "Installing scripts and configuration"
install -m 750 -o root -g root "$HERE"/bin/*.sh /opt/portfolio/bin/
cp -f "$HERE"/config/* /opt/portfolio/config/
chmod 644 /opt/portfolio/config/*

MYSQL_CHANGED=0 APP_UNIT_CHANGED=0
if ! cmp -s /opt/portfolio/config/my.cnf /etc/my.cnf; then
  install -m 644 /opt/portfolio/config/my.cnf /etc/my.cnf; MYSQL_CHANGED=1
fi
if ! cmp -s /opt/portfolio/config/portfolio.service /etc/systemd/system/portfolio.service; then
  install -m 644 /opt/portfolio/config/portfolio.service /etc/systemd/system/portfolio.service; APP_UNIT_CHANGED=1
fi
install -m 644 /opt/portfolio/config/rsyslog-portfolio.conf /etc/rsyslog.d/portfolio.conf
install -m 644 /opt/portfolio/config/logrotate-portfolio /etc/logrotate.d/portfolio
install -m 644 /opt/portfolio/config/cron-portfolio /etc/cron.d/portfolio
install -d -m 755 /etc/systemd/journald.conf.d
install -m 644 /opt/portfolio/config/journald-portfolio.conf /etc/systemd/journald.conf.d/portfolio.conf

systemctl daemon-reload
systemctl restart systemd-journald
systemctl enable --now crond rsyslog
systemctl restart rsyslog
systemctl enable mysqld
if [ "$MYSQL_CHANGED" -eq 1 ] || ! systemctl is-active --quiet mysqld; then
  systemctl restart mysqld
fi
# The app starts with the first deploy (deploy.sh); just make sure it starts on boot.
systemctl enable portfolio
if { [ "$MYSQL_CHANGED" -eq 1 ] || [ "$APP_UNIT_CHANGED" -eq 1 ]; } && systemctl is-active --quiet portfolio; then
  systemctl restart portfolio
fi

log "Nginx"
/opt/portfolio/bin/configure-nginx.sh

log "CloudWatch agent (memory, disk, swap, logs)"
/opt/aws/amazon-cloudwatch-agent/bin/amazon-cloudwatch-agent-ctl -a fetch-config -m ec2 -s \
  -c file:/opt/portfolio/config/cloudwatch-agent.json >/dev/null
systemctl is-active --quiet amazon-cloudwatch-agent && echo "CloudWatch agent running"

# ---------------------------------------------------------------- summary
log "Done"
ss -ltn | awk 'NR==1 || /:(80|443|3306|8080) /'
cat <<EOF

Next steps (see AWS-DEPLOYMENT.md):
  1. sudo /opt/portfolio/bin/setup-db.sh               # once: MySQL root password, app database and user
  2. Create the remaining /portfolio/prod/* parameters  # §10, in CloudShell
  3. sudo /opt/portfolio/bin/deploy.sh portfolio-initial.jar
  4. Point DNS at this instance, then: sudo /opt/portfolio/bin/enable-https.sh
EOF
