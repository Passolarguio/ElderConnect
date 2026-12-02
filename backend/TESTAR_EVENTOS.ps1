# Etapa 03G: executa EventIntegrationTest no PostgreSQL real com rollback de usuarios/eventos.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host 'Maven nao encontrado. Configure o PATH neste terminal.' -ForegroundColor Red
    exit 1
}
$secure = Read-Host 'Senha do usuario elderconnect_app' -AsSecureString
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
try {
    & mvn '-Dtest=EventIntegrationTest' test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue
}
