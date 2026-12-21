# BenchCode: развёртывание Docker Compose

Архив релиза содержит сгенерированный `docker-compose.yaml`, шаблон `.env.example` и файлы запуска. Compose-файл генерируется из Aspire и не поддерживается вручную.

## Требования

- Linux-сервер с Docker Engine и Docker Compose v2.
- DNS A-запись для `PUBLIC_DOMAIN`, указывающая на публичный IPv4 сервера.
- Если настроена AAAA-запись, она должна вести на доступный сервер или быть удалена.
- Входящие TCP 80 и 443 должны быть доступны с сервера Caddy.
- `/var/run/docker.sock` должен быть доступен контейнеру ProgramRunner.
- Для private GHCR packages нужен `docker login ghcr.io` с PAT, имеющим `read:packages`.

Наружу публиковать только порты 80/443. Не публиковать PostgreSQL/RabbitMQ/внутренние сервисы и не оставлять Aspire dashboard доступным извне.

## Установка релиза

Рекомендуемый каталог:

```bash
sudo mkdir -p /opt/benchcode
cd /opt/benchcode
tar -xzf BenchCode-*.tar.gz
```

Создайте рабочую конфигурацию:

```bash
cp .env.example .env
nano .env
```

Минимально заполните:

```env
PUBLIC_DOMAIN=your-domain.example
PUBLIC_URL=https://your-domain.example/
CADDY_TLS_DIRECTIVE=
COMPOSE_PROJECT_NAME=benchcode
```

`PUBLIC_URL` должен быть ровно `https://<PUBLIC_DOMAIN>/`. Не меняйте `COMPOSE_PROJECT_NAME=benchcode` при обновлении того же сервера: это сохраняет именованные volumes.

Пустые или специальные секретные ключи с суффиксом `PASSWORD`, `_PASS`, `_SECRET` или `_TOKEN` заполнит [setup.sh](./setup.sh):

```bash
chmod +x setup.sh backup.sh
./setup.sh
docker compose pull
docker compose up -d
docker compose ps
docker compose logs -f caddy
```

Проверки:

```bash
curl -fsS "https://${PUBLIC_DOMAIN}/.well-known/openid-configuration"
docker compose ps
```

Затем проверьте через UI регистрацию, вход и отправку решения.

## Обновление

Перед обновлением сделайте резервную копию:

```bash
./backup.sh
cp .env .env.bak
```

Распакуйте новый bundle поверх каталога, не заменяя:

- `.env`;
- `certs/`;
- `caddy_data/`;
- `caddy_config/`.

Обновите теги `*_IMAGE` из нового `.env.example`, запустите:

```bash
./setup.sh
docker compose pull
docker compose up -d
docker compose ps
```

Перед релизами с миграциями БД сделайте дамп PostgreSQL отдельно.

## Откат

Верните прежние `*_IMAGE` в `.env` и выполните:

```bash
docker compose pull
docker compose up -d
```

Если новый release изменил схему БД, откат приложения может потребовать обратной миграции или восстановления dump.

## Резервное копирование

[backup.sh](./backup.sh) сохраняет `.env`, каталоги cert/Caddy и SQL dump PostgreSQL:

```bash
./backup.sh /opt/benchcode/backups
```

Критичные данные:

- `.env`;
- `certs/`;
- `caddy_data/`;
- `caddy_config/`;
- данные PostgreSQL.

Потеря signing PFX влияет на access-токены, encryption PFX — на refresh-токены. Потеря Caddy state может повлиять на выпуск/продление и rate limits.

`POSTGRES_PASSWORD` применяется только при первой инициализации PostgreSQL volume. Смена `.env` без смены роли БД не меняет пароль в БД. Ротацию выполняйте через PostgreSQL (`ALTER ROLE`) и затем синхронно обновите `.env`.

## Локальный запуск

macOS:

```bash
chmod +x setup-local.sh
./setup-local.sh
```

Windows:

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\setup-local.ps1
```

Локальные scripts устанавливают домен `benchcode.test`, внутренний Caddy TLS и state в профиль пользователя. Не используйте production `.env` или production secrets в локальном запуске.
