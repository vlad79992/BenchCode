# BenchCode — запуск Docker Compose

Этот каталог попадает в архив каждого GitHub Release. Docker Compose-файл и Dockerfile-ы генерирует .NET Aspire из `BenchCode.AppHost`; вручную поддерживать второй compose-файл не нужно.

## Требования к серверу

- Linux-сервер с Docker Engine и Docker Compose v2.
- DNS A-запись `PUBLIC_DOMAIN`, указывающая на публичный IPv4 сервера (и корректная AAAA-запись, если она есть).
- Открытые входящие TCP-порты 80 и 443. Caddy самостоятельно получает и продлевает TLS-сертификат.
- Для ProgramRunner должен быть доступен `/var/run/docker.sock`.

## Установка

1. Распакуйте архив релиза.
2. Создайте конфигурацию:

   ```bash
   cp .env.example .env
   ```

## Локальный запуск релиза

Локальный запуск использует тот же домен и OpenID Connect issuer,
что и production: https://benchcode.ru.

Локальная машина переопределяет разрешение домена через /etc/hosts.
Публичная DNS-запись при этом не меняется.

После распаковки архива выполните:

```bash
chmod +x setup-local.sh
./setup-local.sh
```

## На Windows
```pwsh
Set-ExecutionPolicy -Scope Process Bypass
.\setup-local.ps1
```