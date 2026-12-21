#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"
ENV_FILE="${ENV_FILE:-.env}"

if [ ! -f "$ENV_FILE" ]; then
    echo "Не найден $ENV_FILE. Сначала выполните: cp .env.example .env" >&2
    exit 1
fi

get_env() {
    key="$1"
    sed -n "s/^${key}=//p" "$ENV_FILE" | tail -n 1
}

set_env() {
    key="$1"
    value="$2"
    tmp="${ENV_FILE}.tmp"
    if grep -q "^${key}=" "$ENV_FILE"; then
        awk -v key="$key" -v value="$value" 'BEGIN { FS = "="; OFS = "=" } $1 == key { $0 = key OFS value; found = 1 } { print } END { if (!found) print key, value }' "$ENV_FILE" > "$tmp"
    else
        cat "$ENV_FILE" > "$tmp"
        printf '%s=%s\n' "$key" "$value" >> "$tmp"
    fi
    mv "$tmp" "$ENV_FILE"
}

PUBLIC_DOMAIN="$(get_env PUBLIC_DOMAIN)"
PUBLIC_URL="$(get_env PUBLIC_URL)"

if [ -z "$PUBLIC_DOMAIN" ] || [ "$PUBLIC_DOMAIN" = "benchcode.example.com" ]; then
    echo "Откройте $ENV_FILE и укажите свой реальный домен в PUBLIC_DOMAIN." >&2
    exit 1
fi

if [ "$PUBLIC_URL" != "https://${PUBLIC_DOMAIN}/" ]; then
    echo "PUBLIC_URL должен точно совпадать с https://${PUBLIC_DOMAIN}/ (включая завершающий /)." >&2
    exit 1
fi

if ! command -v docker >/dev/null 2>&1; then
    echo "Docker не найден. Установите Docker Engine и Docker Compose v2." >&2
    exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
    echo "Не найден Docker Compose v2 (команда docker compose)." >&2
    exit 1
fi

# Replace empty or placeholder passwords with random hex values. Hex characters
# are safe in dotenv files and can be passed to OpenSSL without shell escaping.
while IFS='=' read -r key value; do
    case "$key" in
        *PASSWORD|*_PASS|*_SECRET|*_TOKEN)
            if [ -z "${value:-}" ] || [ "$value" = "CHANGE_ME" ]; then
                random_value="$(od -An -N32 -tx1 /dev/urandom | tr -d ' \n')"
                set_env "$key" "$random_value"
            fi
            ;;
    esac
done < "$ENV_FILE"

SIGNING_PASSWORD="$(get_env OPENIDDICT_SIGNING_CERT_PASSWORD)"
ENCRYPTION_PASSWORD="$(get_env OPENIDDICT_ENCRYPTION_CERT_PASSWORD)"
if [ -z "$SIGNING_PASSWORD" ] || [ -z "$ENCRYPTION_PASSWORD" ]; then
    echo "В .env отсутствуют OPENIDDICT_SIGNING_CERT_PASSWORD или OPENIDDICT_ENCRYPTION_CERT_PASSWORD." >&2
    exit 1
fi

mkdir -p certs caddy_data caddy_config
chmod 700 certs
chmod 600 "$ENV_FILE"

if [ ! -s certs/signing.pfx ] || [ ! -s certs/encryption.pfx ]; then
    echo "Создаю сертификаты OpenIddict внутри временного контейнера..."
    docker run --rm \
        -e SIGNING_PASSWORD="$SIGNING_PASSWORD" \
        -e ENCRYPTION_PASSWORD="$ENCRYPTION_PASSWORD" \
        -v "$(pwd)/certs:/certs" \
        alpine:3.21 sh -ec '
            apk add --no-cache openssl >/dev/null
            work="$(mktemp -d)"

            openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 3650 \
                -keyout "$work/signing.key" -out "$work/signing.crt" \
                -subj "/CN=BenchCode OpenIddict Signing"
            SIGNING_PASSWORD="$SIGNING_PASSWORD" openssl pkcs12 -export \
                -out /certs/signing.pfx \
                -inkey "$work/signing.key" -in "$work/signing.crt" \
                -passout env:SIGNING_PASSWORD

            openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 3650 \
                -keyout "$work/encryption.key" -out "$work/encryption.crt" \
                -subj "/CN=BenchCode OpenIddict Encryption"
            ENCRYPTION_PASSWORD="$ENCRYPTION_PASSWORD" openssl pkcs12 -export \
                -out /certs/encryption.pfx \
                -inkey "$work/encryption.key" -in "$work/encryption.crt" \
                -passout env:ENCRYPTION_PASSWORD

            rm -rf "$work"
            chmod 644 /certs/signing.pfx /certs/encryption.pfx
        '
fi

if [ ! -s certs/signing.pfx ] || [ ! -s certs/encryption.pfx ]; then
    echo "Не удалось создать сертификаты OpenIddict." >&2
    exit 1
fi

# Validate the generated Compose file before the first start.
docker compose --env-file "$ENV_FILE" config >/dev/null

echo "Готово. Сертификаты созданы, переменные окружения заполнены."
echo "Теперь выполните: docker compose --env-file $ENV_FILE pull"
echo "Затем: docker compose --env-file $ENV_FILE up -d"
