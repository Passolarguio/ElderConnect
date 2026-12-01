# Etapa 03D - teste no PostgreSQL real; JUnit faz rollback das contas temporarias.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host 'ERRO: Maven nao encontrado. Adicione-o ao PATH antes.' -ForegroundColor Red
    exit 1
}
$senhaSegura = Read-Host 'Senha do usuario elderconnect_app (PostgreSQL)' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($senhaSegura)
try { $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
try {
    Write-Host 'Testando refresh token, rotacao, replay e revogacao no PostgreSQL...' -ForegroundColor Cyan
    & mvn '-Dtest=RefreshSessionIntegrationTest' test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue
}
