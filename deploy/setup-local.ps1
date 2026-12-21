
$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $Root

$identity = [Security.Principal.WindowsIdentity]::GetCurrent()
$principal = New-Object Security.Principal.WindowsPrincipal($identity)
$isAdmin = $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if (-not $isAdmin) {
    $exe = (Get-Process -Id $PID).Path
    Start-Process -FilePath $exe -Verb RunAs -ArgumentList @(
        "-NoProfile",
        "-ExecutionPolicy", "Bypass",
        "-File", "`"$PSCommandPath`""
    )
    exit
}

foreach ($tool in @("docker", "certutil.exe")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "Не найдена команда $tool."
    }
}

& docker info *> $null
if ($LASTEXITCODE -ne 0) {
    throw "Запусти Docker Desktop и убедись, что используются Linux containers."
}

& docker compose version
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose v2 не найден."
}

if (-not (Test-Path ".env.example")) {
    throw "Не найден .env.example."
}

$StateRoot = Join-Path $env:USERPROFILE ".benchcode-local"
New-Item -ItemType Directory -Force -Path $StateRoot | Out-Null

function Read-DotEnv([string]$Path) {
    $result = @{}

    if (Test-Path $Path) {
        foreach ($line in [IO.File]::ReadAllLines($Path)) {
            if ($line -match '^\s*([^#=\s]+)\s*=\s*(.*)$') {
                $result[$matches[1]] = $matches[2].Trim()
            }
        }
    }

    return $result
}

$PersistentEnv = Join-Path $StateRoot ".env"

if (Test-Path $PersistentEnv) {
    $OldValues = Read-DotEnv $PersistentEnv
}
elseif (Test-Path ".env") {
    $OldValues = Read-DotEnv ".env"
}
else {
    $OldValues = @{}
}

$TemplateValues = Read-DotEnv ".env.example"
$Values = [ordered]@{}

foreach ($key in $TemplateValues.Keys) {
    $value = $TemplateValues[$key]

    if (
    $key -notmatch "_IMAGE$" -and
            $OldValues.ContainsKey($key) -and
            $OldValues[$key] -notin @("", "CHANGE_ME")
    ) {
        $value = $OldValues[$key]
    }

    if (
    $key -match "(PASSWORD|_PASS|_SECRET|_TOKEN)$" -and
            $value -in @("", "CHANGE_ME")
    ) {
        $bytes = New-Object byte[] 32
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($bytes)
        $rng.Dispose()

        $value = ([BitConverter]::ToString($bytes)).Replace("-", "").ToLowerInvariant()
    }

    $Values[$key] = $value
}

$Values["PUBLIC_DOMAIN"] = "benchcode.test"
$Values["PUBLIC_URL"] = "https://benchcode.test/"
$Values["CADDY_TLS_DIRECTIVE"] = '"tls internal"'
$Values["COMPOSE_PROJECT_NAME"] = "benchcode-local"

$envLines = @(
foreach ($entry in $Values.GetEnumerator()) {
    "$($entry.Key)=$($entry.Value)"
}
)

$encoding = New-Object System.Text.UTF8Encoding($false)

[IO.File]::WriteAllLines(
        (Join-Path $Root ".env"),
        [string[]]$envLines,
        $encoding
)

[IO.File]::WriteAllLines(
        $PersistentEnv,
        [string[]]$envLines,
        $encoding
)

function Connect-StateDirectory([string]$Name) {
    $link = Join-Path $Root $Name
    $target = Join-Path $StateRoot $Name

    New-Item -ItemType Directory -Force -Path $target | Out-Null

    if (Test-Path -LiteralPath $link) {
        $item = Get-Item -LiteralPath $link -Force

        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            return
        }

        Get-ChildItem -LiteralPath $link -Force | ForEach-Object {
            $destination = Join-Path $target $_.Name

            if (-not (Test-Path $destination)) {
                Copy-Item -LiteralPath $_.FullName -Destination $target -Recurse -Force
            }
        }

        Remove-Item -LiteralPath $link -Recurse -Force
    }

    New-Item -ItemType Junction -Path $link -Target $target | Out-Null
}

Connect-StateDirectory "certs"
Connect-StateDirectory "caddy_data"
Connect-StateDirectory "caddy_config"

$HostsFile = Join-Path $env:SystemRoot "System32\drivers\etc\hosts"

$hostLines = @(
[IO.File]::ReadAllLines($HostsFile) |
        Where-Object { $_ -notmatch '(^|\s)benchcode\.test(\s|$)' }
)

$hostLines += "127.0.0.1 benchcode.test # BenchCode local"

[IO.File]::WriteAllLines(
        $HostsFile,
        [string[]]$hostLines,
        [Text.Encoding]::ASCII
)

$CertDirectory = (Resolve-Path ".\certs").Path
$DockerCertDirectory = $CertDirectory.Replace("\", "/")

if (-not (Test-Path ".\certs\ca-bundle.base.crt")) {
    Write-Host "Создаю базовый CA bundle..."

    $caScript = @'
apk add --no-cache ca-certificates
cp /etc/ssl/certs/ca-certificates.crt /certs/ca-bundle.base.crt
chmod 644 /certs/ca-bundle.base.crt
'@

    & docker run --rm `
        --mount "type=bind,source=$DockerCertDirectory,target=/certs" `
        alpine:3.21 sh -ec $caScript

    if ($LASTEXITCODE -ne 0) {
        throw "Не удалось создать CA bundle."
    }
}

if (
-not (Test-Path ".\certs\signing.pfx") -or
        -not (Test-Path ".\certs\encryption.pfx")
) {
    Write-Host "Создаю сертификаты OpenIddict..."

    $envValues = Read-DotEnv ".env"

    $SigningPassword = $envValues["OPENIDDICT_SIGNING_CERT_PASSWORD"]
    $EncryptionPassword = $envValues["OPENIDDICT_ENCRYPTION_CERT_PASSWORD"]

    $certificateScript = @'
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
'@

    & docker run --rm `
        --env "SIGNING_PASSWORD=$SigningPassword" `
        --env "ENCRYPTION_PASSWORD=$EncryptionPassword" `
        --mount "type=bind,source=$DockerCertDirectory,target=/certs" `
        alpine:3.21 sh -ec $certificateScript

    if ($LASTEXITCODE -ne 0) {
        throw "Не удалось создать сертификаты OpenIddict."
    }
}

Write-Host "Останавливаю предыдущий локальный BenchCode..."

& docker compose down --remove-orphans

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось остановить предыдущий Compose-проект."
}

foreach ($port in @(80, 443)) {
    $listeners = @(
        Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
    )

    if ($listeners.Count -gt 0) {
        $processes = $listeners |
                Select-Object -ExpandProperty OwningProcess -Unique |
                ForEach-Object {
                    Get-Process -Id $_ -ErrorAction SilentlyContinue
                }

        Write-Host "Порт $port уже занят:"
        $processes | Format-Table Id, ProcessName

        throw "Освободи порт $port и запусти скрипт снова."
    }
}

Write-Host "Проверяю Docker Compose..."

& docker compose config --quiet

if ($LASTEXITCODE -ne 0) {
    throw "Ошибка конфигурации Docker Compose."
}

Write-Host "Загружаю Docker-образы..."

& docker compose pull

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось загрузить Docker-образы."
}

Write-Host "Запускаю BenchCode..."

& docker compose up -d

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось запустить Docker Compose."
}

$RootCA = Join-Path $Root "caddy_data\caddy\pki\authorities\local\root.crt"

$attempt = 0

while (-not (Test-Path $RootCA) -and $attempt -lt 90) {
    Start-Sleep -Seconds 1
    $attempt++
}

if (-not (Test-Path $RootCA)) {
    & docker compose logs --tail=100 caddy
    throw "Caddy не создал локальный сертификат."
}

Write-Host "Добавляю сертификат Caddy в Windows..."

& certutil.exe -addstore -f Root "$RootCA"

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось установить корневой сертификат Caddy."
}

$BaseBundle = [IO.File]::ReadAllText(
        (Join-Path $Root "certs\ca-bundle.base.crt")
)

$CaddyBundle = [IO.File]::ReadAllText($RootCA)

$CombinedBundle = $BaseBundle.TrimEnd() +
        "`n" +
        $CaddyBundle.Trim() +
        "`n"

[IO.File]::WriteAllText(
        (Join-Path $Root "certs\ca-bundle.crt"),
        $CombinedBundle,
        [Text.Encoding]::ASCII
)

Write-Host "Перезапускаю Gateway..."

& docker compose up -d --force-recreate gateway

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось перезапустить Gateway."
}

$GatewayId = (& docker compose ps -q gateway).Trim()

if (-not $GatewayId) {
    throw "Gateway не запущен."
}

$BundlePath = (Resolve-Path ".\certs\ca-bundle.crt").Path.Replace("\", "/")

$probeScript = @'
i=0
while [ "$i" -lt 45 ]; do
    if curl -fsS --connect-timeout 3 --max-time 8 \
        https://benchcode.test/.well-known/openid-configuration >/dev/null \
        && curl -fsS --connect-timeout 3 --max-time 8 \
        https://benchcode.test/.well-known/jwks >/dev/null; then
        exit 0
    fi

    i=$((i+1))
    sleep 2
done

exit 1
'@

Write-Host "Проверяю OpenID Connect и JWKS..."

& docker run --rm `
    --network "container:$GatewayId" `
    --mount "type=bind,source=$BundlePath,target=/tmp/ca-bundle.crt,readonly" `
    --env "CURL_CA_BUNDLE=/tmp/ca-bundle.crt" `
    --entrypoint sh `
    curlimages/curl:8.12.1 `
    -ec $probeScript

if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "Состояние контейнеров:"
    & docker compose ps

    Write-Host ""
    Write-Host "Последние логи:"
    & docker compose logs --tail=100 auth caddy gateway

    throw "OpenID Connect не прошёл проверку."
}

Write-Host "Проверяю страницу приложения..."

& curl.exe -fsS https://benchcode.test/ -o NUL

if ($LASTEXITCODE -ne 0) {
    throw "Не удалось открыть локальную страницу."
}

Write-Host ""
Write-Host "BenchCode успешно запущен."
Write-Host "https://benchcode.test"
Write-Host ""
