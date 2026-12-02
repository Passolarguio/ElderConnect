# 03J: exige o backend rodando em http://localhost:8080.
# Usa uma conta JA EXISTENTE; nao cria contas, eventos ou inscricoes ficticias.
param([string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

function Expect401([scriptblock]$Call) {
    try { & $Call | Out-Null; throw 'Era esperado HTTP 401, mas a requisicao foi aceita.' }
    catch {
        if ($null -eq $_.Exception.Response) { throw }
        if ([int]$_.Exception.Response.StatusCode -ne 401) { throw }
    }
}

try {
    $health = Invoke-RestMethod "$BaseUrl/api/health" -TimeoutSec 12
} catch {
    throw 'A API nao respondeu. Inicie .\postgre_start.ps1 em outro terminal.'
}
$email = Read-Host 'Email de uma conta ElderConnect ja cadastrada'
$secure = Read-Host 'Senha dessa conta' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
try {
    $json = @{email=$email; password=$plain} | ConvertTo-Json -Compress
} finally {
    $plain=$null
    Remove-Variable secure -ErrorAction SilentlyContinue
}
$session = Invoke-RestMethod "$BaseUrl/api/auth/mobile/login" -Method POST -ContentType 'application/json' -Body $json
$json=$null
if (!$session.token -or !$session.refreshToken -or !$session.user.id) { throw 'Login mobile nao devolveu sessao completa.' }
Write-Host 'OK: login mobile em conta existente.' -ForegroundColor Green

$headers = @{Authorization="Bearer $($session.token)"}
$me = Invoke-RestMethod "$BaseUrl/api/users/me" -Headers $headers
if ($me.id -ne $session.user.id) { throw 'JWT nao aponta para a conta autenticada.' }
Write-Host 'OK: /users/me usando o JWT do mobile.' -ForegroundColor Green

$old = $session.refreshToken
$body = @{refreshToken=$old} | ConvertTo-Json -Compress
$rotated = Invoke-RestMethod "$BaseUrl/api/auth/mobile/refresh" -Method POST -ContentType 'application/json' -Body $body
if (!$rotated.token -or !$rotated.refreshToken -or $rotated.refreshToken -eq $old) { throw 'Rotacao de refresh invalida.' }
Write-Host 'OK: renovacao gera novo access token e refresh token.' -ForegroundColor Green
Expect401 { Invoke-RestMethod "$BaseUrl/api/auth/mobile/refresh" -Method POST -ContentType 'application/json' -Body $body }
Write-Host 'OK: refresh antigo recusado (401).' -ForegroundColor Green

$new = @{refreshToken=$rotated.refreshToken} | ConvertTo-Json -Compress
Invoke-RestMethod "$BaseUrl/api/auth/mobile/logout" -Method POST -ContentType 'application/json' -Body $new | Out-Null
Expect401 { Invoke-RestMethod "$BaseUrl/api/auth/mobile/refresh" -Method POST -ContentType 'application/json' -Body $new }
Write-Host 'OK: logout revoga a sessao renovavel (401).' -ForegroundColor Green
Write-Host 'SUCESSO 03J: API Mobile testada. Nenhuma conta nem evento de teste foi criado.' -ForegroundColor Green
Write-Host 'AVISO: access JWT ja emitido pode continuar valido ate expirar (15 min).' -ForegroundColor Yellow
