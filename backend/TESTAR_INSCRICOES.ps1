# Teste de integracao 03H com PostgreSQL, rollback de dados ficticios.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {Write-Host 'Configure o Maven no PATH.' -ForegroundColor Red;exit 1}
$secure = Read-Host 'Senha do usuario elderconnect_app' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {$env:DB_PASSWORD=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)}
finally {[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}
try {
  & mvn '-Dtest=EventRegistrationIntegrationTest' test
  if ($LASTEXITCODE -ne 0) {exit $LASTEXITCODE}
} finally {Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue}
