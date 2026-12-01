# Requer Spring Boot iniciado em outro terminal. Cria UMA conta ficticia no PostgreSQL.
param([string]$BaseUrl='http://localhost:8080')
$ErrorActionPreference='Stop'
$BaseUrl=$BaseUrl.TrimEnd('/')
$id=[guid]::NewGuid().ToString('N').Substring(0,12)
$email="perfil-$id@example.test"
$body=@{fullName='Pessoa Teste Perfil';email=$email;password='SenhaDeTeste123!';role='USER'} | ConvertTo-Json
$registration=Invoke-RestMethod -Uri "$BaseUrl/api/auth/register" -Method POST -ContentType 'application/json' -Body $body
if (-not $registration.token -or $registration.user.role -ne 'USER') { throw 'Falha no cadastro com JWT.' }
$headers=@{Authorization="Bearer $($registration.token)"}
$data=@{age=60;city='Aracaju';state='SE'} | ConvertTo-Json
$updated=Invoke-RestMethod -Uri "$BaseUrl/api/users/me" -Method PUT -Headers $headers -ContentType 'application/json' -Body $data
if ($updated.age -ne 60 -or $updated.city -ne 'Aracaju') { throw 'O perfil nao foi salvo.' }
Write-Host 'OK: idade e cidade salvas pelo HTTP.' -ForegroundColor Green
$interests=@{interestIds=@('musica','caminhada')} | ConvertTo-Json -Depth 3
$updated=Invoke-RestMethod -Uri "$BaseUrl/api/users/me/interests" -Method PUT -Headers $headers -ContentType 'application/json' -Body $interests
if ($updated.interests.Count -ne 2) { throw 'Os interesses nao foram salvos.' }
Write-Host 'OK: interesses foram salvos pelo HTTP.' -ForegroundColor Green
$current=Invoke-RestMethod -Uri "$BaseUrl/api/users/me" -Headers $headers
if ($current.age -ne 60 -or $current.city -ne 'Aracaju' -or $current.interests.Count -ne 2) {
  throw 'Os dados nao persistiram na consulta do perfil.'
}
Write-Host 'OK: GET /users/me confirmou a persistencia.' -ForegroundColor Green
Write-Host 'SUCESSO: cadastro e onboarding API concluido.' -ForegroundColor Green
Write-Host 'AVISO: conta ficticia mantida no banco. Nenhum JWT nem senha foram impressos.' -ForegroundColor Yellow
