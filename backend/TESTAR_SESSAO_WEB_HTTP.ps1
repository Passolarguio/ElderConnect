# 03E: exige Spring Boot ja rodando em outro terminal.
# Cria uma conta ficticia que permanece no banco. Nao registra tokens/senhas.
param([string]$BaseUrl='http://localhost:8080')
$ErrorActionPreference='Stop'
$BaseUrl=$BaseUrl.TrimEnd('/')
$session=New-Object Microsoft.PowerShell.Commands.WebRequestSession
$email='sessao-web-'+[guid]::NewGuid().ToString('N').Substring(0,12)+'@example.test'
$payload=@{fullName='Teste de Sessao Web';email=$email;password='SenhaDeTeste123!';role='USER'} | ConvertTo-Json

$created=Invoke-RestMethod -Uri "$BaseUrl/api/auth/register" -Method POST -ContentType 'application/json' -Body $payload -WebSession $session
if(-not $created.token){throw 'Cadastro nao retornou JWT'}
$headers=@{Authorization='Bearer '+$created.token}
$me=Invoke-RestMethod -Uri "$BaseUrl/api/users/me" -Headers $headers -Method GET
if($me.id -ne $created.user.id -or $me.email -ne $email){throw 'GET /users/me nao retornou o usuario autenticado'}
if($me.PSObject.Properties.Name -contains 'passwordHash'){throw 'Perfil expos hash de senha'}
Write-Host 'OK: /users/me retorna a conta do JWT sem hash da senha.' -ForegroundColor Green

$renew=Invoke-RestMethod -Uri "$BaseUrl/api/auth/refresh" -Method POST -WebSession $session
if(-not $renew.token){throw 'Refresh nao retornou JWT'}
$next=Invoke-RestMethod -Uri "$BaseUrl/api/users/me" -Headers @{Authorization='Bearer '+$renew.token} -Method GET
if($next.id -ne $me.id){throw 'Usuario mudou depois do refresh'}
Write-Host 'OK: refresh permite recuperar /users/me sem novo login.' -ForegroundColor Green

$preflight=Invoke-WebRequest -Uri "$BaseUrl/api/auth/refresh" -Method OPTIONS -Headers @{
 Origin='http://localhost:5173'
 'Access-Control-Request-Method'='POST'
 'Access-Control-Request-Headers'='content-type'
} -UseBasicParsing
if($preflight.Headers['Access-Control-Allow-Credentials'] -ne 'true'){
 throw 'CORS nao permitiu credenciais do React Web.'
}
Write-Host 'OK: CORS permite credenciais da origem localhost:5173.' -ForegroundColor Green

Invoke-RestMethod -Uri "$BaseUrl/api/auth/logout" -Method POST -WebSession $session | Out-Null
$revoked=$false
try{Invoke-RestMethod -Uri "$BaseUrl/api/auth/refresh" -Method POST -WebSession $session | Out-Null}
catch { if($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401){$revoked=$true}else{throw} }
if(-not $revoked){throw 'Logout nao revogou a sessao'}
Write-Host 'OK: logout revogou refresh token.' -ForegroundColor Green
Write-Host 'SUCESSO: sessao Web 03E preparada na API.' -ForegroundColor Green
Write-Host 'AVISO: conta ficticia de teste permanece no banco.' -ForegroundColor Yellow
