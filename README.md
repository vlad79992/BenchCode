# BenchCode

# Документация

Документация находится по этой ссылке

https://vlad79992.github.io/BenchCode

> [!IMPORTANT]
> Перед использованием ендпоинтов для компиляции и запуска кода необходимо скачать образы контейнеров.
> [Подробнее в пункте "компиляция запуск кода"](#компиляция-и-запуск-кода-в-сервисе)

## Скрипты

### Генерация документации:

*открывает статические файлы в браузере*
```bash
dotnet pwsh ./scripts/generate-docs.ps1
```

### или 
*поднимает сервер для просмотра документации*
```bash
dotnet pwsh ./scripts/generate-docs.ps1 -Serve
```

### Генерация отчета о тестах:
```bash
dotnet pwsh ./scripts/generate-test-report.ps1
```

### Сквозная проверка запущенной системы:
```bash
dotnet pwsh ./scripts/check-system.ps1
```

Скрипт создаёт тестового пользователя, проверяет неверный и правильный пароль,
создаёт соревнование с задачей и запускает решение на публичном тесте.
Созданные данные остаются в базе. Для проверки запуска кода нужны работающий
Docker и образы GCC/BusyBox из раздела ниже.

Для другого адреса шлюза укажите `-BaseUrl`, например:
```bash
dotnet pwsh ./scripts/check-system.ps1 -BaseUrl https://localhost:7102
```

## Если Powershell не установился автоматически
Нужно выполнить команду
```bash
dotnet tool restore
```

## Компиляция и запуск кода в сервисе

Для запуска кода предварительно нужно установить образ докера для GCC и запуска.

### GCC
```bash
docker pull n0madic/alpine-gcc:14.3.0
```
### Контейнер для запуска

```bash
docker pull busybox:1.38.0-glibc
```

### Java
```bash
docker pull eclipse-temurin:21-jdk-alpine
```
### Контейнер для запуска

```bash
docker pull eclipse-temurin:21-jre-alpine
```

### C#
```bash
docker pull mcr.microsoft.com/dotnet/sdk:11.0-alpine
```
### Контейнер для запуска

```bash
docker pull mcr.microsoft.com/dotnet/runtime:11.0-alpine
```

## Веб-тест по публичному IPv4

Только для кратковременного тестирования: AppHost запускает backend в `Development`, а Compose WASM можно собрать в release-варианте. Публичный HTTPS endpoint — Gateway на TCP `7443`; для клиентов используется `https://<PUBLIC_IP>`. Сертификат для IP действует 160 часов, автоматического обновления нет. Не выставляйте порты PostgreSQL, RabbitMQ, сервисов или Aspire Dashboard.

Certbot 5.4 или новее можно запустить в Docker. TCP 80 нужен снаружи только во время выпуска сертификата:

```powershell
New-Item -ItemType Directory -Force C:\BenchCodeCerts\etc, C:\BenchCodeCerts\var

docker run --rm -it -p 80:80 `
  -v "C:\BenchCodeCerts\etc:/etc/letsencrypt" `
  -v "C:\BenchCodeCerts\var:/var/lib/letsencrypt" `
  certbot/certbot certonly --standalone `
  --ip-address <PUBLIC_IP> --preferred-profile shortlived `
  --email <EMAIL> --agree-tos
```

Замените `<PUBLIC_IP>` и `<EMAIL>` своими значениями. Сертификат и ключ появятся в `C:\BenchCodeCerts\etc\live\<PUBLIC_IP>`. Создайте PFX (нужен Docker):

```powershell
docker run --rm -it `
  -v "C:\BenchCodeCerts\etc:/etc/letsencrypt:ro" `
  -v "C:\BenchCodeCerts:/out" `
  alpine:latest sh -c 'apk add --no-cache openssl >/dev/null && openssl pkcs12 -export -out /out/gateway.pfx -inkey /etc/letsencrypt/live/<PUBLIC_IP>/privkey.pem -in /etc/letsencrypt/live/<PUBLIC_IP>/fullchain.pem'
```

Из корня репозитория сохраните путь и пароль PFX в локальных User Secrets — не добавляйте их в Git:

```powershell
dotnet user-secrets set "Gateway:Certificate:Path" "C:\BenchCodeCerts\gateway.pfx" --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
$pfxPassword = Read-Host "PFX password" -AsSecureString
$plainPassword = [System.Net.NetworkCredential]::new("", $pfxPassword).Password
dotnet user-secrets set "Parameters:gateway-certificate-password" $plainPassword --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
Remove-Variable pfxPassword, plainPassword
```

Запуск из корня репозитория:

```powershell
dotnet run --project .\BenchCode.AppHost\BenchCode.AppHost.csproj -- --Compose:Variant=release
```

После теста удалите проброс TCP 80; TCP 443 должен вести на локальный порт `7443`. Сертификат нужно вручную переиздать до истечения, пересоздать PFX и перезапустить AppHost. Для постоянного сервиса этот сценарий не предназначен.
