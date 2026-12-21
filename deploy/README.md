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

3. Откройте `.env` и измените два значения:

   ```dotenv
   PUBLIC_DOMAIN=benchcode.example.com
   PUBLIC_URL=https://benchcode.example.com/
   ```

   `PUBLIC_URL` должен быть HTTPS URL с завершающим `/` и тем же доменом, что `PUBLIC_DOMAIN`. Он используется как issuer OpenIddict и должен оставаться неизменным после создания пользователей/токенов.

4. Подготовьте сертификаты и случайные пароли:

   ```bash
   chmod +x setup.sh
   ./setup.sh
   ```

   Скрипт заполняет пустые парольные параметры случайными значениями, создаёт два PFX-сертификата OpenIddict с помощью временного контейнера OpenSSL и проверяет итоговый Compose-файл. На сервер не требуется устанавливать .NET, Java, Kotlin или OpenSSL.

5. Скачайте образы и запустите систему:

   ```bash
   docker compose pull
   docker compose up -d
   ```

6. Проверьте состояние:

   ```bash
   docker compose ps
   docker compose logs -f
   ```

Приложение будет доступно по `https://<PUBLIC_DOMAIN>`.

## Обновление

Для установки новой версии скачайте архив нового релиза и обновите `docker-compose.yaml` и файлы Compose из него. Сохраните существующие `.env`, `certs/`, `caddy_data/` и `caddy_config/`, затем выполните:

```bash
docker compose pull
docker compose up -d
```

Не запускайте `setup.sh` поверх существующих сертификатов, если не планируете их менять. Не удаляйте данные Postgres/Caddy.

## Состав системы

Aspire генерирует Compose-сервисы Auth, Competition, ProgramRunner, Gateway, PostgreSQL и RabbitMQ. В Publish mode WASM уже собран в CI и включён в опубликованный образ Gateway. Caddy — единственный сервис с опубликованными портами; он завершает HTTPS и проксирует запросы в Gateway/Auth.

## Важное предупреждение по безопасности

ProgramRunner получает `/var/run/docker.sock`, чтобы создавать отдельные контейнеры компиляции и запуска кода. Доступ к Docker socket фактически даёт почти root-доступ к Docker-хосту. Поэтому:

- не публикуйте порт ProgramRunner наружу;
- не публикуйте напрямую порты Auth, Competition, Gateway, PostgreSQL или RabbitMQ;
- запускайте BenchCode на отдельном сервере/VM, не используемом для других критичных сервисов;
- не запускайте произвольные чужие workload-ы на том же Docker-хосте без дополнительной изоляции.

Docker Compose и Aspire не превращают Docker socket в безопасную границу изоляции. Для публичной платформы с недоверенным кодом лучше вынести ProgramRunner на отдельные worker-машины.

## Локальный запуск релиза

Локальный запуск использует тот же домен и OpenID Connect issuer,
что и production: https://benchcode.ru.

Локальная машина переопределяет разрешение домена через /etc/hosts.
Публичная DNS-запись при этом не меняется.

После распаковки архива выполните:

```bash
chmod +x setup-local.sh
./setup-local.sh