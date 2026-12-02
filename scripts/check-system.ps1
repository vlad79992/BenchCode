param(
    [string]$BaseUrl = "https://localhost:7102"
)

$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd('/')
$step = 0
$stepName = ""

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [object]$Body = $null,
        [string]$Token = "",
        [switch]$Form
    )

    $request = @{
        Uri                  = "$BaseUrl$Path"
        Method               = $Method
        TimeoutSec           = 60
        SkipCertificateCheck = $true
        SkipHttpErrorCheck   = $true
        ErrorAction          = "Stop"
    }

    if ($Token) {
        $request.Headers = @{ Authorization = "Bearer $Token" }
    }

    if ($Form) {
        $request.ContentType = "application/x-www-form-urlencoded"
        $request.Body = $Body
    }
    elseif ($null -ne $Body) {
        $request.ContentType = "application/json"
        $request.Body = $Body | ConvertTo-Json -Compress -Depth 10
    }

    $response = Invoke-WebRequest @request
    $content = $null
    if (-not [string]::IsNullOrWhiteSpace($response.Content)) {
        try {
            $content = $response.Content | ConvertFrom-Json
        }
        catch {
            $content = $response.Content
        }
    }

    return [PSCustomObject]@{
        StatusCode = [int]$response.StatusCode
        Content    = $content
    }
}

function Assert-Status {
    param($Response, [int]$Expected)

    if ($Response.StatusCode -ne $Expected) {
        throw "Ожидался HTTP $Expected, получен HTTP $($Response.StatusCode)."
    }
}

function Show-Step {
    param([string]$Name)

    $script:step++
    $script:stepName = $Name
}

try {
    $runId = [Guid]::NewGuid().ToString("N").Substring(0, 12)
    $userName = "hc-$runId"
    $email = "hc-$runId@example.invalid"
    $password = "HealthCheck!2026"

    Show-Step "Создание тестового пользователя"
    $response = Invoke-Api -Method Post -Path "/auth/users/register" -Body @{
        userName  = $userName
        email     = $email
        password  = $password
        firstName = "Health"
        lastName  = "Check"
    }
    Assert-Status $response 201
    Write-Host "$step. $stepName`: OK"

    Show-Step "Отклонение неправильного пароля"
    $badPassword = [System.Net.WebUtility]::UrlEncode("Wrong!Password2026")
    $encodedEmail = [System.Net.WebUtility]::UrlEncode($email)
    $form = "grant_type=password&client_id=compose-web-app&scope=benchcode-api&username=$encodedEmail&password=$badPassword"
    $response = Invoke-Api -Method Post -Path "/auth/authorization/token" -Body $form -Form
    if ($response.StatusCode -lt 400 -or $response.Content.error -ne "invalid_grant") {
        throw "Неверный пароль не был отклонён как invalid_grant."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Вход с правильным паролем"
    $encodedPassword = [System.Net.WebUtility]::UrlEncode($password)
    $form = "grant_type=password&client_id=compose-web-app&scope=benchcode-api&username=$encodedEmail&password=$encodedPassword"
    $response = Invoke-Api -Method Post -Path "/auth/authorization/token" -Body $form -Form
    Assert-Status $response 200
    $accessToken = $response.Content.access_token
    if ([string]::IsNullOrWhiteSpace($accessToken)) {
        throw "Сервер не вернул access_token."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Проверка авторизованного пользователя"
    $response = Invoke-Api -Method Get -Path "/auth/users/me" -Token $accessToken
    Assert-Status $response 200
    if ($response.Content.email -ne $email) {
        throw "В профиле вернулся неожиданный email."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Создание соревнования"
    $response = Invoke-Api -Method Post -Path "/api/competitions" -Token $accessToken -Body @{
        name        = "Health check $runId"
        description = "Автоматическая проверка работоспособности"
    }
    Assert-Status $response 201
    $competitionId = $response.Content.id
    if ([string]::IsNullOrWhiteSpace($competitionId)) {
        throw "Сервер не вернул ID соревнования."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Создание задачи"
    $response = Invoke-Api -Method Post -Path "/api/competitions/$competitionId/tasks" -Token $accessToken -Body @{
        name         = "Сложение чисел"
        orderNo      = 0
        description  = "Сложить два целых числа"
        timeLimitMs  = 5000
        memoryLimitMb = 256
    }
    Assert-Status $response 201
    $taskId = $response.Content.id
    if ([string]::IsNullOrWhiteSpace($taskId)) {
        throw "Сервер не вернул ID задачи."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Добавление публичного теста"
    $response = Invoke-Api -Method Post -Path "/api/tasks/$taskId/tests" -Token $accessToken -Body @{
        orderNo  = 0
        isPublic = $true
        input    = "19 23"
        expected = "42"
    }
    Assert-Status $response 201
    $taskId = $response.Content.taskId
    if ([string]::IsNullOrWhiteSpace($taskId)) {
        throw "Сервер не вернул актуальный ID задачи после создания версии."
    }
    Write-Host "$step. $stepName`: OK"

    Show-Step "Компиляция и проверка решения"
    $code = @'
#include <iostream>
int main() {
    long long a, b;
    if (!(std::cin >> a >> b)) return 1;
    std::cout << a + b;
    return 0;
}
'@
    $response = Invoke-Api -Method Post -Path "/api/tasks/$taskId/submissions" -Token $accessToken -Body @{
        mode     = "PublicCheck"
        language = "Cpp"
        code     = $code
    }
    Assert-Status $response 200
    if (-not $response.Content.completed -or
        -not $response.Content.built -or
        $response.Content.finalVerdict -notin @("OK", 0) -or
        $response.Content.runs.Count -ne 1 -or
        $response.Content.runs[0].outcome.verdict -notin @("OK", 0)) {
        throw "Решение не собрано или не прошло тест."
    }
    Write-Host "$step. $stepName`: OK"

    Write-Host "Проверка завершена: все шаги пройдены."
    Write-Host "Созданы пользователь $userName и соревнование $competitionId."
}
catch {
    Write-Host "$step. $stepName`: ОШИБКА — $($_.Exception.Message)"
    Write-Host "Проверка остановлена."
    exit 1
}
