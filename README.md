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

## Let's Encrypt / Certbot в Aspire

AppHost может выпустить сертификат для `benchcode.ru`, преобразовать его в PFX и поддерживать продление через Certbot sidecar. Сертификат выпускается только для `benchcode.ru`, без `www`. Aspire собирает локальный образ Certbot, запускает первоначальный выпуск, затем периодически выполняет `certbot renew`. Gateway подхватывает атомарно заменённый PFX для новых HTTPS-соединений без перезапуска процесса.

Для HTTP-01 challenge пробросьте внешний TCP `80` на машину с AppHost и оставьте его доступным для последующих продлений. Внешний TCP `443` должен вести на порт Gateway `7443`. Убедитесь, что DNS-запись `A` для `benchcode.ru` указывает на этот публичный IP. Не выставляйте порты PostgreSQL, RabbitMQ, внутренних сервисов или Aspire Dashboard.

Включите Certbot в локальных User Secrets. Если Certbot уже запускался ранее и каталоги находятся в `C:\BenchCodeCerts`, укажите эту директорию, чтобы использовать существующее состояние; иначе можно не задавать `Certbot:DataDirectory`:

```powershell
dotnet user-secrets set "Certbot:Enabled" "true" --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
dotnet user-secrets set "Certbot:Email" "you@example.com" --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
dotnet user-secrets set "Certbot:DataDirectory" "C:\BenchCodeCerts" --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
dotnet user-secrets set "Gateway:Certificate:Path" "C:\BenchCodeCerts\gateway.pfx" --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
```

`Parameters:gateway-certificate-password` должен содержать пароль PFX. Если он ещё не задан, сохраните его без добавления в Git:

```powershell
$pfxPassword = Read-Host "PFX password" -AsSecureString
$plainPassword = [System.Net.NetworkCredential]::new("", $pfxPassword).Password
dotnet user-secrets set "Parameters:gateway-certificate-password" $plainPassword --project .\BenchCode.AppHost\BenchCode.AppHost.csproj
Remove-Variable pfxPassword, plainPassword
```

Первое выполнение создаст Docker-образ и выпустит доменный сертификат; прежний сертификат для IP `79.120.12.4` для этого не подходит. При первом запуске Certbot должен получить входящие подключения к TCP `80`.

Запуск из корня репозитория:

```powershell
dotnet run --project .\BenchCode.AppHost\BenchCode.AppHost.csproj -- --Compose:Variant=release
```

Не добавляйте `-c Release`: в Aspire 17 CLI всё равно запускает Debug-сборку с `--no-build`, поэтому при `-c Release` он возьмёт старый билд из `bin\Debug` и изменения в AppHost не применятся. Для разработки используйте команду выше; при необходимости принудительной пересборки — `dotnet build .\BenchCode.AppHost\BenchCode.AppHost.csproj -c Debug`.

В Aspire появятся ресурсы сборки Certbot, первоначального выпуска и фонового продления. Certbot проверяет необходимость продления каждые 12 часов. Данные и аккаунт Let's Encrypt хранятся в `Certbot:DataDirectory`; после продления PFX записывается во временный файл и атомарно заменяет рабочий. На Linux контейнер запускается с UID/GID пользователя AppHost, чтобы Gateway мог читать созданный PFX. Пока нужен автоматический renew, AppHost и Docker должны оставаться запущенными.
