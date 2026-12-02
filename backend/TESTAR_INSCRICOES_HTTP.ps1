# 03H: execute com Spring Boot ligado na porta 8080 em outro terminal.
# Cria 3 contas e 1 evento ficticios, mantidos no PostgreSQL.
# Nao imprime senhas, JWTs, nem nomes reais.
param([string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$stamp = [guid]::NewGuid().ToString('N').Substring(0,12)
$password = 'SenhaTeste123!'
function Register([string]$role) {
    $input = @{fullName = "Pessoa Teste $role";email="03h-$role-$([guid]::NewGuid().ToString('N').Substring(0,8))@example.test";
        password=$password;role=$role} | ConvertTo-Json
    return Invoke-RestMethod "$BaseUrl/api/auth/register" -Method POST -ContentType 'application/json' -Body $input
}
function ExpectStatus([int]$wanted,[scriptblock]$action) {
    try { & $action | Out-Null; throw "Era esperado HTTP $wanted, mas a API aceitou a chamada." }
    catch {
        if ($_.Exception.Response -eq $null) {throw}
        $actual = [int]$_.Exception.Response.StatusCode
        if ($actual -ne $wanted) {throw "HTTP $actual (esperado $wanted)."}
    }
}
$org = Register 'ORGANIZER'
$person = Register 'USER'
$person2 = Register 'USER'
$orgHeaders = @{Authorization = "Bearer $($org.token)"}
$userHeaders = @{Authorization = "Bearer $($person.token)"}
$user2Headers = @{Authorization = "Bearer $($person2.token)"}
$eventInput = @{
    title="Oficina de artesanato 03H $stamp"
    description='Encontro para aprender e conversar na comunidade.'
    categoryId='arte'
    startsAt=(Get-Date).ToUniversalTime().AddDays(10).ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
    city='Aracaju';neighborhood='Centro';state='SE'
    address='Rua de Exemplo, 100 - Centro, Aracaju/SE';capacity=1;price=0;image=''
} | ConvertTo-Json
$event = Invoke-RestMethod "$BaseUrl/api/events" -Method POST -Headers $orgHeaders -ContentType 'application/json' -Body $eventInput
if (!$event.id) {throw 'Evento de teste nao criado.'}
$id = $event.id
$eventUrl="$BaseUrl/api/events/$id"
$registrationUrl="$eventUrl/registrations"
Invoke-RestMethod $registrationUrl -Method POST -Headers $userHeaders | Out-Null
$read = Invoke-RestMethod $eventUrl -Method GET
if ($read.registeredCount -ne 1) {throw 'registeredCount nao foi atualizado.'}
Write-Host 'OK: participante inscreveu-se e vagas foram atualizadas.' -ForegroundColor Green
ExpectStatus 409 { Invoke-RestMethod $registrationUrl -Method POST -Headers $userHeaders }
ExpectStatus 409 { Invoke-RestMethod $registrationUrl -Method POST -Headers $user2Headers }
Write-Host 'OK: duplicidade e capacidade esgotada bloqueadas (409).' -ForegroundColor Green
$mine = Invoke-RestMethod "$BaseUrl/api/users/me/registrations" -Headers $userHeaders
if ($id -notin $mine.eventIds) {throw 'Inscricao nao apareceu em Minhas inscricoes.'}
$names = @(Invoke-RestMethod $registrationUrl -Headers $orgHeaders)
if ($names.Count -ne 1 -or $names[0].name -ne $person.user.name) {throw 'Organizador nao recebeu o participante esperado.'}
ExpectStatus 403 { Invoke-RestMethod $registrationUrl -Headers $userHeaders }
Write-Host 'OK: nomes visiveis apenas ao organizador (403 para participante).' -ForegroundColor Green
Invoke-RestMethod "$registrationUrl/me" -Method DELETE -Headers $userHeaders | Out-Null
if ((Invoke-RestMethod $eventUrl).registeredCount -ne 0) {throw 'Cancelamento nao liberou vaga.'}
Invoke-RestMethod $registrationUrl -Method POST -Headers $user2Headers | Out-Null
if ((Invoke-RestMethod $eventUrl).registeredCount -ne 1) {throw 'Vaga liberada nao foi reutilizada.'}
Write-Host 'OK: cancelamento libera vaga para outra pessoa.' -ForegroundColor Green
Write-Host 'SUCESSO: 03H testada pela API HTTP com PostgreSQL.' -ForegroundColor Green
Write-Host 'AVISO: 3 contas e 1 evento de teste permanecem no banco.' -ForegroundColor Yellow
