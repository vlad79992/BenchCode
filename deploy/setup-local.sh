
#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if [[ "$(uname -s)" != "Darwin" ]]; then
    echo "Этот скрипт предназначен для macOS."
    exit 1
fi

command -v docker >/dev/null
command -v security >/dev/null

if [[ ! -f .env ]]; then
    cp .env.example .env
fi

set_env() {
    key="$1"
    value="$2"
    tmp=".env.tmp"

    if grep -q "^${key}=" .env; then
        awk -v key="$key" -v value="$value" '
            BEGIN { FS = "="; OFS = "=" }
            $1 == key { $0 = key OFS value; found = 1 }
            { print }
            END { if (!found) print key, value }
        ' .env > "$tmp"
    else
        cat .env > "$tmp"
        printf '%s=%s\n' "$key" "$value" >> "$tmp"
    fi
    mv "$tmp" .env
}

set_env PUBLIC_DOMAIN benchcode.test
set_env PUBLIC_URL https://benchcode.test/
set_env CADDY_TLS_DIRECTIVE '"tls internal"'
set_env COMPOSE_PROJECT_NAME benchcode-local

HOSTS_TMP="$(mktemp)"

awk '!/(^|[[:space:]])benchcode\.test([[:space:]]|$)/' /etc/hosts \
    > "$HOSTS_TMP"

printf '127.0.0.1 benchcode.test\n' >> "$HOSTS_TMP"

sudo install -m 644 "$HOSTS_TMP" /etc/hosts
rm -f "$HOSTS_TMP"

sudo dscacheutil -flushcache
sudo killall -HUP mDNSResponder 2>/dev/null || true

STATE_DIR="$HOME/.benchcode-local"

mkdir -p \
    "$STATE_DIR/certs" \
    "$STATE_DIR/caddy_data" \
    "$STATE_DIR/caddy_config"

for directory in certs caddy_data caddy_config; do
    if [[ -L "$directory" ]]; then
        continue
    fi

    if [[ -d "$directory" ]]; then
        cp -a "$directory/." "$STATE_DIR/$directory/" 2>/dev/null || true
        rm -rf "$directory"
    fi

    ln -s "$STATE_DIR/$directory" "$directory"
done

chmod +x setup.sh

docker compose down --remove-orphans

for port in 80 443; do
    if lsof -nP -iTCP:"$port" -sTCP:LISTEN >/dev/null 2>&1; then
        echo "Порт $port уже занят:"
        lsof -nP -iTCP:"$port" -sTCP:LISTEN
        echo "Останови предыдущий локальный Compose-проект и запусти скрипт снова."
        exit 1
    fi
done

./setup.sh

docker compose pull
docker compose up -d

ROOT_CA="caddy_data/caddy/pki/authorities/local/root.crt"

attempt=0

while [[ ! -s "$ROOT_CA" && "$attempt" -lt 90 ]]; do
    sleep 1
    attempt=$((attempt + 1))
done

if [[ ! -s "$ROOT_CA" ]]; then
    docker compose logs --tail=100 caddy
    echo "Caddy не создал локальный сертификат."
    exit 1
fi

sudo security add-trusted-cert \
    -d \
    -r trustRoot \
    -k /Library/Keychains/System.keychain \
    "$ROOT_CA"

curl -fsS https://benchcode.test/ -o /dev/null

echo ""
echo "BenchCode запущен."
echo "https://benchcode.test"
echo ""
