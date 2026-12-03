# ElderConnect - Etapa 03L: verificacao HTTP de autenticacao e permissoes.
# Usa DUAS contas existentes. Nunca cria eventos, inscricoes, favoritos ou usuarios.
# Login cria sessoes temporarias; o finally revoga os refresh tokens.
# Para executar: powershell -File .\TESTAR_SEGURANCA_03L_HTTP.ps1
$ErrorActionPreference = 'Stop'
$BaseUrl = 'http://localhost:8080'
$script:Ok = 0
$script:Falhas = 0
$script:FinalExitCode = 0
$participanteSessao = $null
$organizadorSessao = $null

function Get-HttpStatus {
    param([string]$Path, [string]$Method = 'GET', [string]$Token = '', [string]$Body = '')
    $requestParams = @{
        Uri = "$BaseUrl$Path"
        Method = $Method
        UseBasicParsing = $true
        TimeoutSec = 15
        ErrorAction = 'Stop'
    }
    if ($Token) { $requestParams.Headers = @{ Authorization = "Bearer $Token" } }
    if ($Body -ne '') {
        $requestParams.Body = $Body
        $requestParams.ContentType = 'application/json'
    }
    try {
        $res = Invoke-WebRequest @requestParams
        return [int]$res.StatusCode
    } catch {
        if ($null -ne $_.Exception.Response) {
            $codigo = [int]$_.Exception.Response.StatusCode
            if ($codigo -eq 400) {
                # Nao imprimir headers, JWTs, refresh tokens, emails ou senhas.
                Write-Host "DIAGNOSTICO: HTTP 400 em $Method $Path (verifique UUID e formato da rota)." -ForegroundColor Yellow
            }
            return $codigo
        }
        throw "Sem resposta de $BaseUrl$Path. Confira se o backend e o PostgreSQL estao ativos."
    }
}

function Confirmar {
    param([string]$Nome, [int]$Obtido, [int]$Esperado)
    if ($Obtido -eq $Esperado) {
        $script:Ok++
        Write-Host "OK: $Nome (HTTP $Obtido)" -ForegroundColor Green
    } else {
        $script:Falhas++
        Write-Host "FALHOU: $Nome. Esperado HTTP $Esperado; obtido HTTP $Obtido." -ForegroundColor Red
    }
}

function Ler-Senha {
    param([string]$Rotulo)
    $segura = Read-Host $Rotulo -AsSecureString
    $cred = New-Object System.Management.Automation.PSCredential('temporario', $segura)
    return $cred.GetNetworkCredential().Password
}

function Entrar {
    param([string]$Email, [string]$Password, [string]$PapelEsperado)
    $corpo = @{email = $Email; password = $Password} | ConvertTo-Json -Compress
    try {
        $res = Invoke-RestMethod -Uri "$BaseUrl/api/auth/mobile/login" -Method Post `
            -Body $corpo -ContentType 'application/json' -TimeoutSec 15 -ErrorAction Stop
    } catch {
        throw "Nao foi possivel entrar com a conta $PapelEsperado. Confira as credenciais, sem envia-las ao chat."
    }
    if (-not $res.token -or -not $res.refreshToken -or -not $res.user) {
        throw "API devolveu uma sessao incompleta para $PapelEsperado."
    }
    if ($res.user.role -ne $PapelEsperado) {
        # O token recebido sera revogado antes de interromper o teste.
        $corpoSaida = @{refreshToken = $res.refreshToken} | ConvertTo-Json -Compress
        try {
            Invoke-RestMethod -Uri "$BaseUrl/api/auth/mobile/logout" -Method Post `
                -Body $corpoSaida -ContentType 'application/json' -TimeoutSec 10 -ErrorAction Stop | Out-Null
        } catch {}
        throw "Esta conta nao tem papel $PapelEsperado. Nenhum dado foi alterado."
    }
    return $res
}

function Sair {
    param($Sessao, [string]$Papel)
    if ($null -eq $Sessao -or -not $Sessao.refreshToken) { return }
    try {
        $corpo = @{refreshToken = $Sessao.refreshToken} | ConvertTo-Json -Compress
        Invoke-RestMethod -Uri "$BaseUrl/api/auth/mobile/logout" -Method Post `
            -Body $corpo -ContentType 'application/json' -TimeoutSec 10 -ErrorAction Stop | Out-Null
        Write-Host "OK: sessao temporaria $Papel revogada." -ForegroundColor DarkGreen
    } catch {
        Write-Host "ATENCAO: nao foi possivel confirmar o logout da sessao temporaria $Papel." -ForegroundColor Yellow
    }
}

Write-Host '=== ELDERCONNECT 03L | SEGURANCA E PERMISSOES ===' -ForegroundColor Cyan
Write-Host 'Somente contas existentes. Nenhum evento/inscricao/favorito sera criado ou removido.'
Write-Host 'Nao envie senhas ou tokens em capturas de tela.'
try {
    Confirmar 'Lista publica de eventos' (Get-HttpStatus '/api/events') 200
    Confirmar 'Perfil sem JWT bloqueado' (Get-HttpStatus '/api/users/me') 401
    Confirmar 'Favoritos sem JWT bloqueados' (Get-HttpStatus '/api/users/me/favorites') 401
    Confirmar 'Recomendacoes sem JWT bloqueadas' (Get-HttpStatus '/api/recommendations') 401
    Confirmar 'JWT falso nao autentica' (Get-HttpStatus '/api/users/me' -Token 'token-invalido') 401

    $emailParticipante = (Read-Host 'E-mail de uma conta PARTICIPANTE existente').Trim()
    $senhaParticipante = Ler-Senha 'Senha da conta participante (oculta)'
    $participanteSessao = Entrar -Email $emailParticipante -Password $senhaParticipante -PapelEsperado 'USER'
    $senhaParticipante = $null

    $emailOrganizador = (Read-Host 'E-mail de uma conta ORGANIZADOR existente').Trim()
    $senhaOrganizador = Ler-Senha 'Senha da conta organizador (oculta)'
    $organizadorSessao = Entrar -Email $emailOrganizador -Password $senhaOrganizador -PapelEsperado 'ORGANIZER'
    $senhaOrganizador = $null

    $userJwt = [string]$participanteSessao.token
    $orgJwt = [string]$organizadorSessao.token
    Confirmar 'Perfil do participante autenticado' (Get-HttpStatus '/api/users/me' -Token $userJwt) 200
    Confirmar 'Perfil do organizador autenticado' (Get-HttpStatus '/api/users/me' -Token $orgJwt) 200
    Confirmar 'Participante visualiza apenas seus favoritos' (Get-HttpStatus '/api/users/me/favorites' -Token $userJwt) 200
    Confirmar 'Participante visualiza suas inscricoes' (Get-HttpStatus '/api/users/me/registrations' -Token $userJwt) 200
    Confirmar 'Organizador nao acessa favoritos de participante' (Get-HttpStatus '/api/users/me/favorites' -Token $orgJwt) 403
    Confirmar 'Organizador nao acessa recomendacoes' (Get-HttpStatus '/api/recommendations' -Token $orgJwt) 403
    Confirmar 'Organizador nao acessa inscricoes de participante' (Get-HttpStatus '/api/users/me/registrations' -Token $orgJwt) 403
    Confirmar 'Participante nao publica evento' (Get-HttpStatus '/api/events' -Method 'POST' -Token $userJwt -Body '{}') 403

    # O PowerShell pode retornar um array JSON como UM unico item do pipeline.
    # Normalizar/achatar a lista explicitamente evita montar URLs com varios UUIDs.
    $respostaEventos = Invoke-RestMethod -Uri "$BaseUrl/api/events" -Method Get -TimeoutSec 15 -ErrorAction Stop
    $eventos = @()
    foreach ($item in $respostaEventos) {
        if ($item -is [System.Array]) {
            foreach ($evento in $item) { $eventos += $evento }
        } else {
            $eventos += $item
        }
    }
    Write-Host "INFO: $($eventos.Count) evento(s) futuros encontrados para verificar permissoes." -ForegroundColor Cyan

    # Para estes dois testes o UUID nao precisa apontar para evento real:
    # o backend verifica Role.USER/ORGANIZER ANTES de consultar o evento.
    # Assim o teste nao cria nem altera registros.
    $idInexistente = ([guid]::NewGuid()).ToString('D')
    $pathReg = "/api/events/$idInexistente/registrations"
    Confirmar 'Organizador nao pode se inscrever' (Get-HttpStatus $pathReg -Method 'POST' -Token $orgJwt) 403
    Confirmar 'Participante nao pode consultar nomes dos inscritos' (Get-HttpStatus $pathReg -Token $userJwt) 403

    $meus = @($eventos | Where-Object { [string]$_.organizerId -eq [string]$organizadorSessao.user.id })
    $meuId = [guid]::Empty
    if ($meus.Count -gt 0 -and [guid]::TryParse([string]$meus[0].id, [ref]$meuId)) {
        Confirmar 'Organizador consulta participantes do proprio evento' `
            (Get-HttpStatus "/api/events/$meuId/registrations" -Token $orgJwt) 200
    } else {
        Write-Host 'INFO: teste de lista do proprio evento ignorado (nenhum evento futuro valido desta conta).' -ForegroundColor Yellow
    }

    $outro = @($eventos | Where-Object { [string]$_.organizerId -ne [string]$organizadorSessao.user.id })
    $outroId = [guid]::Empty
    if ($outro.Count -gt 0 -and [guid]::TryParse([string]$outro[0].id, [ref]$outroId)) {
        Confirmar 'Organizador nao consulta participantes de outro organizador' `
            (Get-HttpStatus "/api/events/$outroId/registrations" -Token $orgJwt) 404
    } else {
        Write-Host 'INFO: teste entre organizadores ignorado (nenhum evento futuro valido de outro organizador).' -ForegroundColor Yellow
    }

    Write-Host "RESULTADO: $script:Ok verificacoes aprovadas; $script:Falhas falharam." -ForegroundColor Cyan
    if ($script:Falhas -gt 0) { $script:FinalExitCode = 1 }
} catch {
    Write-Host "ERRO: $($_.Exception.Message)" -ForegroundColor Red
    $script:FinalExitCode = 1
} finally {
    $senhaParticipante = $null
    $senhaOrganizador = $null
    Sair $participanteSessao 'participante'
    Sair $organizadorSessao 'organizador'
    $participanteSessao = $null
    $organizadorSessao = $null
}

if ($script:FinalExitCode -ne 0) { exit $script:FinalExitCode }
