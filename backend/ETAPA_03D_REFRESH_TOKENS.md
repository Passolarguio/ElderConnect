# ElderConnect - Etapa 03D: refresh tokens e logout

## Resultado

- `POST /api/auth/register` e `/login` continuam retornando JSON `{ "token": "JWT", "user": {...} }`, preservando a API do React.
- Agora esses endpoints tambem enviam o `Set-Cookie: elderconnect_refresh=...; HttpOnly; Path=/api/auth; SameSite=Lax`.
- `POST /api/auth/refresh` usa somente o cookie, revoga o refresh antigo em transacao e devolve novo JWT + novo refresh cookie.
- `POST /api/auth/logout` revoga a sessao renovavel no banco e apaga o cookie (HTTP 204). E idempotente.
- O refresh token e aleatorio e opaco (32 bytes / 256 bits). Apenas seu SHA-256 hexadecimal e salvo no PostgreSQL; hash SHA-256 e adequado para tokens ALEATORIOS fortes, diferente de senhas humanas, para as quais seguimos com BCrypt.
- JWT de acesso: por padrao 15 minutos. Refresh: por padrao 7 dias.
- Token expirado ou revogado retorna `401 INVALID_REFRESH_TOKEN`. Reutilizacao do token anterior e rejeitada. Nao ha deteccao/revogacao de toda a familia de tokens em caso de replay; isso pode ser acrescentado futuramente.
- Logout revoga o refresh token, mas nao invalida imediatamente JWTs de acesso ja emitidos; eles continuam validos ate expirar (padrao 15 minutos). Uma blacklist poderia mudar isso futuramente.

## Integracao com banco do Lucas

Este pacote usa a migration `V2__create_refresh_sessions.sql` por Flyway, sem alterar `V1__create_users.sql` nem os arquivos originais `database/*.sql` do Lucas.
ATENCAO: reserve o numero V2 para esta migration. O Lucas deve usar V3+ nas proximas migrations apos a equipe coordenar a sequencia.
Nao execute `database/01_schema.sql` ou `02_seed.sql` no banco existente.

## Arquivos

Atualizados: `AuthController.java`, `SecurityConfig.java`, `JwtService.java`, `AuthControllerTest.java`.
Novos: `RefreshSession.java`, `RefreshSessionRepository.java`, `RefreshSessionService.java`, `RefreshCookieManager.java`, `AuthOriginGuard.java`, migration V2, testes e scripts desta etapa.
Nao sobrescrever `pom.xml`, V1 ou outros arquivos da 03C.

## Instalacao no Windows

1. Fazer BACKUP do PostgreSQL `elderconnect` (pgAdmin Backup; formato Custom recomendado) antes de iniciar o backend com a V2.
2. Extraia o ZIP na RAIZ do repositorio ElderConnect, mesclando a pasta `backend` e permitindo substituir os quatro arquivos alterados.
3. Na pasta `backend`, configure Maven no PATH e execute `mvn test`.
4. `.\TESTAR_REFRESH.ps1` solicita a senha DB_PASSWORD e testa no banco real. O Flyway aplicara V2 automaticamente na inicializacao do contexto do teste.
5. Inicie o servidor com `.\postgre_start.ps1` (outro terminal com Maven no PATH).
6. Em outro terminal execute `.\TESTAR_REFRESH_HTTP.ps1` para testar cookies, rotacao, rejeicao de replay e logout. Este teste cria uma conta ficticia permanente.
7. Se tudo passar, use `git add backend`, confira `git diff --cached --stat`, commit e push. Nunca versione segredos.

## Configuracao / seguranca

- `JWT_SECRET`: base64 de exatamente 32 bytes aleatorios. RECOMENDADO fixar em ambiente seguro para nao invalidar os access tokens em cada reinicio.
- `JWT_TTL_MINUTES`: duracao do access token, padrao 15, minimo 1 e maximo 1440. Substitui `JWT_TTL_HOURS` da 03C.
- `AUTH_REFRESH_DAYS`: duracao de cada refresh token, padrao 7, permitido 1-30.
- `AUTH_COOKIE_SECURE`: `false` apenas no localhost HTTP. DEFINIR `true` em ambiente HTTPS real.
- `AUTH_COOKIE_SAMESITE`: `Lax` (padrao), `Strict`, ou `None` (exige Secure=true). Para frontend e API em sitios diferentes, `SameSite=None; Secure` pode ser necessario, mas navegadores podem bloquear cookies de terceiros. Preferir frontend/API no mesmo site quando possivel.
- `ELDERCONNECT_CORS_ORIGINS`: origens liberadas, separadas por virgula, sem wildcard. Nesta etapa CORS passa a permitir credenciais apenas nas origens explicitas.
- `AuthOriginGuard` compara `Origin` nas rotas auth e rejeita Origins nao permitidas, inclusive para reduzir CSRF de cookies. Requisicoes cross-site sem Origin sinalizadas com `Sec-Fetch-Site: cross-site` tambem sao rejeitadas. Configuracao de deploy HTTPS/domino confiavel e obrigatoria antes de producao.
- Refresh token nao deve ser colocado no JSON, localStorage, sessionStorage ou em logs.
- O React atual AINDA NAO solicita refresh automaticamente; isso e parte da etapa 03E. Na 03E o fetch da API precisara usar `credentials: 'include'` e lidar com 401 e renovacao.
- Outros endpoints ainda necessitam controles de perfil e negocio quando forem implementados. JWT nao substitui autorizacao por papel.

## Observacao sobre GitHub Pages

O site GitHub Pages remoto nao consegue acessar o localhost da sua maquina. A API precisara de endereco HTTPS acessivel para teste remoto, com origens e cookies compativeis. `SameSite=None` pode enfrentar bloqueio de cookies de terceiros em alguns navegadores.

## Commit sugerido

`feat(auth): implementar refresh tokens e logout com Flyway`
