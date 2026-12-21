
#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

if [[ "$(uname -s)" != "Darwin" ]]; then
    echo "Этот скрипт предназначен для macOS."
    exit 1
fi

command -v docker >/dev/null
command -v python3 >/dev/null
command -v security >/dev/null

if [[ ! -f .env ]]; then
    cp .env.example .env
fi

python3 <<'PY'
from pathlib import Path

path = Path(".env")
lines = path.read_text().splitlines()

values = {
    "PUBLIC_DOMAIN": "benchcode.test",
    "PUBLIC_URL": "https://benchcode.test/",
    "CADDY_TLS_DIRECTIVE": '"tls internal"',
    "COMPOSE_PROJECT_NAME": "benchcode-local",
}

result = []
seen = set()

for line in lines:
    key = line.split("=", 1)[0] if "=" in line else None

    if key in values:
        if key not in seen:
            result.append(f"{key}={values[key]}")
            seen.add(key)
    else:
        result.append(line)

for key, value in values.items():
    if key not in seen:
        result.append(f"{key}={value}")

path.write_text("\n".join(result) + "\n")
PY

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

cat certs/ca-bundle.base.crt "$ROOT_CA" > certs/ca-bundle.crt.tmp

mv certs/ca-bundle.crt.tmp certs/ca-bundle.crt

chmod 644 certs/ca-bundle.crt

docker compose up -d --force-recreate gateway

GW_ID="$(docker compose ps -q gateway)"

if [[ -z "$GW_ID" ]]; then
    echo "Gateway не запущен."
    exit 1
fi

docker run --rm \
    --network "container:${GW_ID}" \
    -v "$PWD/certs/ca-bundle.crt:/tmp/ca-bundle.crt:ro" \
    -e CURL_CA_BUNDLE=/tmp/ca-bundle.crt \
    curlimages/curl:8.12.1 \
    -fsS --connect-timeout 5 --max-time 20 \
    https://benchcode.test/.well-known/openid-configuration \
    >/dev/null

docker run --rm \
    --network "container:${GW_ID}" \
    -v "$PWD/certs/ca-bundle.crt:/tmp/ca-bundle.crt:ro" \
    -e CURL_CA_BUNDLE=/tmp/ca-bundle.crt \
    curlimages/curl:8.12.1 \
    -fsS --connect-timeout 5 --max-time 20 \
    https://benchcode.test/.well-known/jwks \
    >/dev/null

curl -fsS https://benchcode.test/ -o /dev/null

echo ""
echo "BenchCode запущен."
echo "https://benchcode.test"
echo ""
