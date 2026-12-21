
#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"

if [ "$(uname -s)" != "Darwin" ]; then
    echo "Этот скрипт предназначен для macOS." >&2
    exit 1
fi

ENV_FILE=".env"

if [ ! -f "$ENV_FILE" ]; then
    if [ ! -f ".env.example" ]; then
        echo "Не найден .env.example." >&2
        exit 1
    fi

    cp .env.example .env
fi

set_env() {
    key="$1"
    value="$2"
    tmp="${ENV_FILE}.tmp"

    if grep -q "^${key}=" "$ENV_FILE"; then
        awk -v key="$key" -v value="$value" '
            BEGIN { FS = "="; OFS = "=" }
            $1 == key {
                $0 = key OFS value
                found = 1
            }
            { print }
            END {
                if (!found) print key, value
            }
        ' "$ENV_FILE" > "$tmp"
    else
        cat "$ENV_FILE" > "$tmp"
        printf '%s=%s\n' "$key" "$value" >> "$tmp"
    fi

    mv "$tmp" "$ENV_FILE"
}

# Use exactly the same issuer as production.
set_env PUBLIC_DOMAIN "benchcode.ru"
set_env PUBLIC_URL "https://benchcode.ru/"
set_env CADDY_TLS_DIRECTIVE "tls internal"

echo "Настраиваю локальное разрешение домена..."

HOSTS_TMP="$(mktemp)"

grep -vE '(^|[[:space:]])benchcode\.ru([[:space:]]|$)' \
    /etc/hosts > "$HOSTS_TMP" || true

printf '127.0.0.1 benchcode.ru # BenchCode local\n' >> "$HOSTS_TMP"

chmod 644 "$HOSTS_TMP"
sudo cp "$HOSTS_TMP" /etc/hosts
rm -f "$HOSTS_TMP"

sudo dscacheutil -flushcache
sudo killall -HUP mDNSResponder 2>/dev/null || true

echo "Подготавливаю сертификаты..."

chmod +x ./setup.sh
./setup.sh

echo "Загружаю Docker-образы..."
docker compose pull

echo "Запускаю локальный BenchCode..."
docker compose up -d

ROOT_CA="caddy_data/caddy/pki/authorities/local/root.crt"

echo "Ожидаю локальный корневой сертификат Caddy..."

attempt=0

while [ ! -s "$ROOT_CA" ] && [ "$attempt" -lt 60 ]; do
    sleep 1
    attempt=$((attempt + 1))
done

if [ ! -s "$ROOT_CA" ]; then
    echo "Caddy не создал локальный сертификат." >&2
    docker compose logs --tail=100 caddy || true
    exit 1
fi

echo "Добавляю сертификат Caddy в macOS Keychain..."

sudo security add-trusted-cert \
    -d \
    -r trustRoot \
    -k /Library/Keychains/System.keychain \
    "$ROOT_CA"

echo "Добавляю CA Caddy в доверенные сертификаты Gateway..."

cat certs/ca-bundle.base.crt "$ROOT_CA" \
    > certs/ca-bundle.crt.tmp

mv certs/ca-bundle.crt.tmp certs/ca-bundle.crt
chmod 644 certs/ca-bundle.crt

# Gateway must reload the updated CA bundle.
docker compose restart gateway

echo "Проверяю OpenID Connect discovery из Docker-сети..."

GW_ID="$(docker compose ps -q gateway)"

if [ -z "$GW_ID" ]; then
    echo "Gateway не запущен." >&2
    exit 1
fi

docker run --rm \
    --network "container:${GW_ID}" \
    -v "$(pwd)/certs/ca-bundle.crt:/tmp/ca-bundle.crt:ro" \
    -e SSL_CERT_FILE=/tmp/ca-bundle.crt \
    curlimages/curl:8.12.1 \
    -fsS --connect-timeout 5 --max-time 15 \
    https://benchcode.ru/.well-known/openid-configuration \
    >/dev/null

echo "Проверяю JWKS..."

docker run --rm \
    --network "container:${GW_ID}" \
    -v "$(pwd)/certs/ca-bundle.crt:/tmp/ca-bundle.crt:ro" \
    -e SSL_CERT_FILE=/tmp/ca-bundle.crt \
    curlimages/curl:8.12.1 \
    -fsS --connect-timeout 5 --max-time 15 \
    https://benchcode.ru/.well-known/jwks \
    >/dev/null

echo ""
echo "BenchCode успешно запущен локально."
echo "Адрес: https://benchcode.ru"
echo ""
echo "Сертификат Caddy установлен в macOS Keychain."
echo "Gateway доверяет локальному сертификату."
