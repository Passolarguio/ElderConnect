# Teste de integracao com PostgreSQL real, rollback dos dados ficticios.
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
  Write-Host 'Maven nao encontrado. Configure o PATH no terminal.' -ForegroundColor Red
  exit 1
}
$senha = Read-Host 'Senha do usuario elderconnect_app' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($senha)
try { $env:DB_PASSWORD=[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
try {
  & mvn '-Dtest=ProfileIntegrationTest' test
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
  Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue
}
