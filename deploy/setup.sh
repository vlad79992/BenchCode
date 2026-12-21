
#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"

ENV_FILE="${ENV_FILE:-.env}"

if [ ! -f "$ENV_FILE" ]; then
    echo "Не найден .env. Сначала выполните cp .env.example .env"
    exit 1
fi

get_env() {
    sed -n "s/^$1=//p" "$ENV_FILE" | tail -n 1
}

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

PUBLIC_DOMAIN="$(get_env PUBLIC_DOMAIN)"
PUBLIC_URL="$(get_env PUBLIC_URL)"

if [ -z "$PUBLIC_DOMAIN" ]; then
    echo "PUBLIC_DOMAIN не задан."
    exit 1
fi

if [ "$PUBLIC_URL" != "https://${PUBLIC_DOMAIN}/" ]; then
    echo "PUBLIC_URL должен быть https://${PUBLIC_DOMAIN}/"
    exit 1
fi

if ! command -v docker >/dev/null 2>&1; then
    echo "Docker не найден."
    exit 1
fi

docker compose version >/dev/null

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
    echo "Не заданы пароли OpenIddict."
    exit 1
fi

mkdir -p certs caddy_data caddy_config
chmod 700 certs

if [ ! -s certs/ca-bundle.base.crt ]; then
    docker run --rm \
        -v "$(pwd)/certs:/certs" \
        alpine:3.21 sh -ec '
            apk add --no-cache ca-certificates
            cp /etc/ssl/certs/ca-certificates.crt /certs/ca-bundle.base.crt
            chmod 644 /certs/ca-bundle.base.crt
        '
fi

cp certs/ca-bundle.base.crt certs/ca-bundle.crt
chmod 644 certs/ca-bundle.crt

if [ ! -s certs/signing.pfx ] || [ ! -s certs/encryption.pfx ]; then
    docker run --rm \
        -e SIGNING_PASSWORD="$SIGNING_PASSWORD" \
        -e ENCRYPTION_PASSWORD="$ENCRYPTION_PASSWORD" \
        -v "$(pwd)/certs:/certs" \
        alpine:3.21 sh -ec '
            apk add --no-cache openssl

            work="$(mktemp -d)"

            openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 3650 \
                -keyout "$work/signing.key" \
                -out "$work/signing.crt" \
                -subj "/CN=BenchCode OpenIddict Signing"

            SIGNING_PASSWORD="$SIGNING_PASSWORD" openssl pkcs12 -export \
                -out /certs/signing.pfx \
                -inkey "$work/signing.key" \
                -in "$work/signing.crt" \
                -passout env:SIGNING_PASSWORD

            openssl req -x509 -newkey rsa:3072 -sha256 -nodes -days 3650 \
                -keyout "$work/encryption.key" \
                -out "$work/encryption.crt" \
                -subj "/CN=BenchCode OpenIddict Encryption"

            ENCRYPTION_PASSWORD="$ENCRYPTION_PASSWORD" openssl pkcs12 -export \
                -out /certs/encryption.pfx \
                -inkey "$work/encryption.key" \
                -in "$work/encryption.crt" \
                -passout env:ENCRYPTION_PASSWORD

            rm -rf "$work"
            chmod 644 /certs/signing.pfx /certs/encryption.pfx
        '
fi

chmod 600 "$ENV_FILE"

docker compose --env-file "$ENV_FILE" config >/dev/null

echo "Конфигурация и сертификаты готовы."
