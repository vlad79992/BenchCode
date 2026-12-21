#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")"

if [ ! -f .env ]; then
    echo ".env не найден."
    exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
    echo "Docker Compose v2 не найден."
    exit 1
fi

backup_dir="${1:-./backups}"
mkdir -p "$backup_dir"

timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
archive="$backup_dir/benchcode-$timestamp.tar.gz"
work="$(mktemp -d)"

cp .env "$work/env"

for directory in certs caddy_data caddy_config; do
    if [ -d "$directory" ]; then
        cp -a "$directory" "$work/"
    fi
done

docker compose exec -T postgres pg_dumpall -U postgres > "$work/postgres.sql"

tar -czf "$archive" -C "$work" .
rm -rf "$work"

echo "Резервная копия создана: $archive"
