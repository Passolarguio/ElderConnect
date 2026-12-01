# Etapa 03D - teste HTTP real. Exige backend rodando em OUTRO terminal.
# Cria uma conta ficticia no PostgreSQL (ela permanece salva).
param([string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$email = 'refresh-video-' + [guid]::NewGuid().ToString('N').Substring(0,12) + '@example.test'
$payload = @{
    fullName='Pessoa Teste Refresh'; email=$email; password='SenhaDeTeste123!'; role='USER'
} | ConvertTo-Json

$created = Invoke-RestMethod -Uri "$BaseUrl/api/auth/register" -Method POST `
    -WebSession $session -ContentType 'application/json' -Body $payload
if (-not $created.token -or -not $created.user.id) { throw 'Cadastro nao retornou JWT e usuario.' }
Write-Host 'OK: cadastro emite access token.' -ForegroundColor Green

$cookies = $session.Cookies.GetCookies("$BaseUrl/api/auth/refresh")
$oldCookie = $cookies['elderconnect_refresh']
if (-not $oldCookie -or -not $oldCookie.HttpOnly) { throw 'Refresh cookie HttpOnly ausente.' }
$oldValue = $oldCookie.Value
Write-Host 'OK: refresh token armazenado em cookie HttpOnly.' -ForegroundColor Green

$rotated = Invoke-RestMethod -Uri "$BaseUrl/api/auth/refresh" -Method POST -WebSession $session
if (-not $rotated.token -or $rotated.user.id -ne $created.user.id) {
    throw 'Refresh nao gerou novo access token para o usuario correto.'
}
$newCookie = $session.Cookies.GetCookies("$BaseUrl/api/auth/refresh")['elderconnect_refresh']
if (-not $newCookie -or $newCookie.Value -eq $oldValue) { throw 'Refresh token nao foi rotacionado.' }
Write-Host 'OK: renovacao gera novo JWT e rotaciona o cookie.' -ForegroundColor Green

$oldSession = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$oldSession.Cookies.Add([System.Net.Cookie]::new('elderconnect_refresh', $oldValue, '/api/auth', ([uri]$BaseUrl).Host))
$replayRejected = $false
try {
    Invoke-RestMethod -Uri "$BaseUrl/api/auth/refresh" -Method POST -WebSession $oldSession | Out-Null
} catch {
    if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) {
        $replayRejected = $true
    } else { throw }
}
if (-not $replayRejected) { throw 'Token antigo foi aceito novamente!' }
Write-Host 'OK: reutilizacao de token antigo bloqueada (401).' -ForegroundColor Green

$newValue = $newCookie.Value
Invoke-RestMethod -Uri "$BaseUrl/api/auth/logout" -Method POST -WebSession $session | Out-Null
$logoutRejected = $false
try {
    $revokedSession = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $revokedSession.Cookies.Add([System.Net.Cookie]::new('elderconnect_refresh', $newValue, '/api/auth', ([uri]$BaseUrl).Host))
    Invoke-RestMethod -Uri "$BaseUrl/api/auth/refresh" -Method POST -WebSession $revokedSession | Out-Null
} catch {
    if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401) {
        $logoutRejected = $true
    } else { throw }
}
if (-not $logoutRejected) { throw 'Refresh token revogado pelo logout ainda foi aceito!' }
Write-Host 'OK: logout revoga refresh token (401 na tentativa de reutilizacao).' -ForegroundColor Green
Write-Host 'SUCESSO: refresh, rotacao, replay e logout pela API real.' -ForegroundColor Green
Write-Host 'AVISO: a conta ficticia criada por este teste permanece no banco.' -ForegroundColor Yellow
Write-Host 'Nenhum token nem senha foi exibido.' -ForegroundColor Yellow
