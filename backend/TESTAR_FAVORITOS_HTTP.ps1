# 03I: manter Spring Boot executando em outro terminal, na porta 8080.
# Este teste cria 2 contas e 1 evento de teste que permanecem no banco.
param([string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$password = 'SenhaTeste123!'
function Register([string]$role) {
    $suffix = [guid]::NewGuid().ToString('N').Substring(0,12)
    $body = @{fullName="Conta Teste 03I $role";email="03i-$role-$suffix@example.test";
        password=$password;role=$role} | ConvertTo-Json
    return Invoke-RestMethod "$BaseUrl/api/auth/register" -Method POST -ContentType 'application/json' -Body $body
}
function ExpectStatus([int]$expected, [scriptblock]$call) {
    try { & $call | Out-Null; throw "API aceitou requisicao que deveria retornar HTTP $expected." }
    catch {
        if ($null -eq $_.Exception.Response) {throw}
        $actual = [int]$_.Exception.Response.StatusCode
        if ($actual -ne $expected) {throw "HTTP $actual recebido, mas esperado $expected."}
    }
}
$org = Register 'ORGANIZER'
$user = Register 'USER'
$orgHeaders = @{Authorization="Bearer $($org.token)"}
$userHeaders = @{Authorization="Bearer $($user.token)"}
$body = @{
    title='Oficina de jardinagem 03I'
    description='Encontro de jardinagem para a comunidade.'
    categoryId='jardinagem'
    startsAt=(Get-Date).ToUniversalTime().AddDays(12).ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
    city='Aracaju';neighborhood='Centro';state='SE'
    address='Rua Exemplo, 100 - Centro, Aracaju/SE';capacity=25;price=0;image=''
} | ConvertTo-Json
$event = Invoke-RestMethod "$BaseUrl/api/events" -Method POST -Headers $orgHeaders -ContentType 'application/json' -Body $body
if (-not $event.id) {throw 'Evento de teste nao foi criado.'}
$favoritesUrl = "$BaseUrl/api/users/me/favorites"
$favoriteUrl = "$favoritesUrl/$($event.id)"
$before = Invoke-RestMethod $favoritesUrl -Headers $userHeaders
if ($event.id -in @($before.eventIds)) {throw 'Novo usuario ja possui favorito inesperado.'}
Invoke-RestMethod $favoriteUrl -Method POST -Headers $userHeaders | Out-Null
$after = Invoke-RestMethod $favoritesUrl -Headers $userHeaders
if ($event.id -notin @($after.eventIds)) {throw 'Evento nao apareceu nos favoritos.'}
Write-Host 'OK: favoritar e listar favoritos persistidos no PostgreSQL.' -ForegroundColor Green
Invoke-RestMethod $favoriteUrl -Method POST -Headers $userHeaders | Out-Null
$repeat = Invoke-RestMethod $favoritesUrl -Headers $userHeaders
if (@($repeat.eventIds | Where-Object {$_ -eq $event.id}).Count -ne 1) {
    throw 'Favorito duplicado apos dois cliques.'
}
Write-Host 'OK: clique duplicado nao cria dois favoritos.' -ForegroundColor Green
ExpectStatus 403 {Invoke-RestMethod $favoriteUrl -Method POST -Headers $orgHeaders}
ExpectStatus 401 {Invoke-RestMethod $favoritesUrl -Method GET}
ExpectStatus 404 {Invoke-RestMethod "$favoritesUrl/$([guid]::NewGuid())" -Method POST -Headers $userHeaders}
Write-Host 'OK: permissao de participante, autenticacao e evento inexistente protegidos.' -ForegroundColor Green
Invoke-RestMethod $favoriteUrl -Method DELETE -Headers $userHeaders | Out-Null
Invoke-RestMethod $favoriteUrl -Method DELETE -Headers $userHeaders | Out-Null
$removed = Invoke-RestMethod $favoritesUrl -Headers $userHeaders
if ($event.id -in @($removed.eventIds)) {throw 'Evento permaneceu nos favoritos depois de remover.'}
Write-Host 'OK: remover favorito e repetir remocao sem erro.' -ForegroundColor Green
Write-Host 'SUCESSO: 03I testada pela API HTTP com PostgreSQL.' -ForegroundColor Green
Write-Host 'AVISO: 2 contas e 1 evento de teste permanecem no banco.' -ForegroundColor Yellow
