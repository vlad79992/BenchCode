#!/bin/sh
set -eu

DOMAIN="${CERTBOT_DOMAIN:?CERTBOT_DOMAIN is required}"
EMAIL="${CERTBOT_EMAIL:?CERTBOT_EMAIL is required}"
PFX_PASSWORD="${PFX_PASSWORD:?PFX_PASSWORD is required}"
PFX_FILE_NAME="${PFX_FILE_NAME:?PFX_FILE_NAME is required}"
HTTP_PORT=8080
LINEAGE="/etc/letsencrypt/live/$DOMAIN"
PFX_PATH="/cert-output/$PFX_FILE_NAME"

export HOME="${CERTBOT_HOME:-/tmp/benchcode-certbot}"
mkdir -p "$HOME/letsencrypt-logs" /cert-output

write_pfx() {
    temporary_pfx="$PFX_PATH.tmp.$$"
    rm -f "$temporary_pfx"
    umask 077
    openssl pkcs12 -export \
        -out "$temporary_pfx" \
        -inkey "$LINEAGE/privkey.pem" \
        -in "$LINEAGE/cert.pem" \
        -certfile "$LINEAGE/chain.pem" \
        -name "$DOMAIN" \
        -passout env:PFX_PASSWORD
    mv -f "$temporary_pfx" "$PFX_PATH"
}

case "${1:-}" in
    issue)
        if [ -s "$LINEAGE/fullchain.pem" ]; then
            certbot renew --cert-name "$DOMAIN" --http-01-port "$HTTP_PORT" --logs-dir "$HOME/letsencrypt-logs" --non-interactive
        else
            certbot certonly --standalone \
                --domain "$DOMAIN" \
                --cert-name "$DOMAIN" \
                --http-01-port "$HTTP_PORT" \
                --logs-dir "$HOME/letsencrypt-logs" \
                --preferred-challenges http \
                --email "$EMAIL" \
                --agree-tos \
                --no-eff-email \
                --non-interactive
        fi
        write_pfx
        ;;
    renew)
        while :; do
            if certbot renew --cert-name "$DOMAIN" --http-01-port "$HTTP_PORT" --logs-dir "$HOME/letsencrypt-logs" --non-interactive --quiet; then
                if ! write_pfx; then
                    echo "Failed to create a renewed PFX certificate." >&2
                fi
            else
                echo "Certbot renewal failed; it will retry in 12 hours." >&2
            fi
            sleep "${CERTBOT_RENEW_INTERVAL:-12h}"
        done
        ;;
    *)
        echo "Usage: benchcode-certbot {issue|renew}" >&2
        exit 2
        ;;
esac
