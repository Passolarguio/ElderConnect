# 03I: teste automatizado com PostgreSQL; registros de teste sofrem rollback.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host 'Maven nao encontrado. Configure PATH no terminal.' -ForegroundColor Red
    exit 1
}
$secure = Read-Host 'Senha do usuario elderconnect_app' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {$env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)}
finally {[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}
try {
    & mvn '-Dtest=EventFavoriteIntegrationTest' test
    if ($LASTEXITCODE -ne 0) {exit $LASTEXITCODE}
} finally {Remove-Item Env:\DB_PASSWORD -ErrorAction SilentlyContinue}
