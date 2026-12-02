# 03K - use uma conta USER ja cadastrada. Nenhuma conta/evento e criado.
param(
    [string]$BaseUrl='http://localhost:8080',
    [string]$PythonUrl='http://127.0.0.1:8001'
)
$ErrorActionPreference='Stop'
$BaseUrl=$BaseUrl.TrimEnd('/')
$PythonUrl=$PythonUrl.TrimEnd('/')
Write-Host 'Validando servico Python...' -ForegroundColor Cyan
$ml=Invoke-RestMethod "$PythonUrl/health" -Method GET
if($ml.status -ne 'ready') {throw 'Modelo nao carregado. Na pasta machine-learning, execute python train_model.py.'}
Write-Host "OK: modelo Python pronto (versao $($ml.modelVersion); origem: $($ml.trainingData))." -ForegroundColor Green
$email=Read-Host 'E-mail da conta USER existente'
$password=Read-Host 'Senha da conta' -AsSecureString
$pointer=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
try {$clear=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)}
finally {[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)}
try {
    $body=@{email=$email;password=$clear} | ConvertTo-Json
    $session=Invoke-RestMethod "$BaseUrl/api/auth/login" -Method POST -ContentType 'application/json; charset=utf-8' -Body $body
} finally {
    $clear=$null
    $body=$null
}
if($session.user.role -ne 'USER') {throw 'Use uma conta de participante (USER), nao de organizador.'}
$headers=@{Authorization="Bearer $($session.token)"}
$response=Invoke-RestMethod "$BaseUrl/api/recommendations" -Method GET -Headers $headers
if($null -eq $response.items -or -not $response.modelVersion) {throw 'Resposta de recomendacoes fora do contrato.'}
if($response.modelVersion -eq 'unavailable') {throw 'Spring Boot nao conseguiu consultar o Python. Confira o terminal do backend e a URL ML_SERVICE_URL.'}
Write-Host "OK: Spring Boot consultou o modelo $($response.modelVersion)." -ForegroundColor Green
Write-Host "Eventos recomendados: $(@($response.items).Count)." -ForegroundColor Green
foreach($item in @($response.items) | Select-Object -First 5) {
    Write-Host ('- ' + $item.event.title + ' | pontuacao: ' + $item.score + ' | ' + $item.reason)
}
if(@($response.items).Count -eq 0) {
    Write-Host 'AVISO: sem eventos elegiveis (futuros, publicados e com vagas). Nao e falha.' -ForegroundColor Yellow
}
Write-Host 'SUCESSO: API de recomendacoes testada, sem criar registros ficticios.' -ForegroundColor Green
Write-Host 'AVISO: modelo experimental com dados sinteticos; nao interpretar score como chance real.' -ForegroundColor Yellow
