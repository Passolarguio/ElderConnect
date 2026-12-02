# Etapa 03G: exige o Spring Boot rodando em outro terminal na porta 8080.
# Cria duas contas ficticias e um evento; esses registros ficam no PostgreSQL.
# Nenhuma senha nem JWT e exibido no terminal.
param([string]$BaseUrl = 'http://localhost:8080')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$stamp = [guid]::NewGuid().ToString('N').Substring(0, 12)

$organizerEmail = "03g-org-$stamp@example.test"
$participantEmail = "03g-user-$stamp@example.test"
$password = 'SenhaTeste123!'

function CreateAccount([string]$email, [string]$role) {
    $body = @{
        fullName = "Pessoa Teste $role"
        email = $email
        password = $password
        role = $role
    } | ConvertTo-Json
    return Invoke-RestMethod -Uri "$BaseUrl/api/auth/register" -Method POST `
        -ContentType 'application/json; charset=utf-8' -Body $body
}

$org = CreateAccount $organizerEmail 'ORGANIZER'
$normal = CreateAccount $participantEmail 'USER'
if (-not $org.token -or -not $normal.token) { throw 'Cadastro nao retornou JWT.' }

$eventBody = @{
    title = "Oficina de jardinagem 03G $stamp"
    description = 'Encontro para aprender a cuidar de plantas e conhecer pessoas.'
    categoryId = 'jardinagem'
    startsAt = (Get-Date).ToUniversalTime().AddDays(10).ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
    city = 'Aracaju'
    neighborhood = 'Centro'
    state = 'SE'
    address = 'Rua de Exemplo, 100 - Centro, Aracaju/SE'
    capacity = 25
    price = 0
    image = ''
} | ConvertTo-Json

$created = Invoke-RestMethod -Uri "$BaseUrl/api/events" -Method POST `
    -Headers @{ Authorization = "Bearer $($org.token)" } `
    -ContentType 'application/json; charset=utf-8' -Body $eventBody
if (-not $created.id -or $created.organizerId -ne $org.user.id -or $created.status -ne 'PUBLISHED') {
    throw 'Evento publicado nao corresponde ao organizador autenticado.'
}
Write-Host 'OK: organizador publicou evento no PostgreSQL.' -ForegroundColor Green

$all = @(Invoke-RestMethod -Uri "$BaseUrl/api/events" -Method GET)
if (-not ($all | Where-Object { $_.id -eq $created.id })) {
    throw 'Evento nao apareceu na lista publica.'
}
$one = Invoke-RestMethod -Uri "$BaseUrl/api/events/$($created.id)" -Method GET
if ($one.id -ne $created.id -or $one.categoryId -ne 'jardinagem') {
    throw 'Consulta publica por ID retornou evento incorreto.'
}
Write-Host 'OK: participante pode consultar a lista e os detalhes do evento.' -ForegroundColor Green

$denied = $false
try {
    Invoke-RestMethod -Uri "$BaseUrl/api/events" -Method POST `
        -Headers @{ Authorization = "Bearer $($normal.token)" } `
        -ContentType 'application/json; charset=utf-8' -Body $eventBody | Out-Null
} catch {
    $status = [int]$_.Exception.Response.StatusCode
    if ($status -eq 403) { $denied = $true }
    else { throw "Participante recebeu status $status (esperado 403)." }
}
if (-not $denied) { throw 'ERRO DE SEGURANCA: participante conseguiu publicar evento.' }
Write-Host 'OK: participante nao pode publicar evento (403).' -ForegroundColor Green
Write-Host 'SUCESSO: publicacao e consulta de eventos reais (03G).' -ForegroundColor Green
Write-Host 'AVISO: duas contas e um evento ficticio permanecem no PostgreSQL.' -ForegroundColor Yellow
Write-Host 'Nenhuma senha nem JWT foram exibidos.' -ForegroundColor Yellow
