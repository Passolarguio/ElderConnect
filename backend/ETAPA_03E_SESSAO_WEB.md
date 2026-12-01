# 03E - Sessao Web com Refresh Token

## Escopo
- Nova rota autenticada `GET /api/users/me`, que retorna `UserResponse` sem senha/hash.
- React Web: JWT guardado somente em memoria; refresh cookie HttpOnly da 03D restaura a sessao no carregamento da pagina.
- `credentials: 'include'` nas requisicoes para que navegador use o cookie da API.
- HTTP 401 com JWT expirado gera **uma** renovacao compartilhada entre as requisicoes simultaneas; cada pedido e repetido uma unica vez.
- Logout chama `POST /api/auth/logout`, revogando o refresh token no PostgreSQL.
- Testes frontend automatizados em `httpApi.test.js` e teste HTTP em `TESTAR_SESSAO_WEB_HTTP.ps1`.

## Arquivos para copiar na raiz do repositorio
- NOVO: `backend/src/main/java/br/com/elderconnect/controller/MeController.java`
- NOVO: `backend/src/test/java/br/com/elderconnect/controller/MeControllerTest.java`
- NOVO: `backend/TESTAR_SESSAO_WEB_HTTP.ps1`
- NOVO: `backend/ETAPA_03E_SESSAO_WEB.md`
- SUBSTITUI: `frontend-web/src/services/httpApi.js`
- SUBSTITUI: `frontend-web/src/app/AppContext.jsx`
- NOVO: `frontend-web/src/services/httpApi.test.js`

Nao altera Flyway V1/V2, `users`, SQL de Lucas ou codigo de 03D. Nao introduz dependencia npm extra.

## Testes
1. Salve trabalho local e crie a branch `feature/web-session` a partir da main atualizada.
2. Copie os arquivos do ZIP preservando pastas, com backend parado.
3. Em `backend/`, execute `mvn test` e depois `./postgre_start.ps1` (PowerShell: `.\\postgre_start.ps1`).
4. Em outro terminal, `backend/`: `.\\TESTAR_SESSAO_WEB_HTTP.ps1`.
5. Em `frontend-web/`: `npm install`, `npm test`, `npm run build`.
6. Para testar no navegador, crie `frontend-web/.env.local` com:

```
VITE_API_MODE=api
VITE_API_URL=http://localhost:8080
```

No terminal de `frontend-web/`: `npm run dev`. Acesse `http://localhost:5173` (use **localhost** em ambos; evite alternar com `127.0.0.1`). Cadastre um usuario, recarregue a pagina e confirme que volta a `/criar-perfil` sem solicitar nova senha. O fluxo de onboarding ainda nao oferece logout visivel antes de completar o perfil: valide a revogacao pelo script HTTP da etapa e, apos a implementacao do perfil, teste tambem o botao Sair da interface.

## Limitacoes atuais (intencionais)
- Apenas recuperacao da conta. `PUT /users/me` (perfil), interesses, eventos, favoritos e recomendacoes **ainda nao estao implementados** no backend. Por isso, o usuario continua no fluxo de cadastro de perfil, que sera implementado na proxima etapa. O aviso de recurso indisponivel e esperado.
- Testes unitarios Node verificam chamadas HTTP simuladas. Teste manual real no navegador + `TESTAR_SESSAO_WEB_HTTP.ps1` completam a validacao local.
- GitHub Pages esta em modo demo. Uma pagina publicada via HTTPS nao pode conectar ao `localhost` do computador de outra pessoa. Para disponibilizar a API, ela precisa ser hospedada com HTTPS e CORS seguro.
- Em producao com frontend e backend em sites diferentes, use `AUTH_COOKIE_SECURE=true` e `AUTH_COOKIE_SAMESITE=None`, com HTTPS em ambos. Alguns navegadores restringem cookies de terceiros; prefira backend no mesmo site via proxy/reverse proxy quando possivel.
- React Native tem fluxo separado de armazenamento seguro (`expo-secure-store`) e sera integrado posteriormente.

## Seguranca
- Nao copiar JWT em storage nem exibir tokens nos logs. Refresh cookie e HttpOnly, path `/api/auth`.
- Access JWT permanece valido ate sua expiracao mesmo apos logout; a revogacao aqui e do refresh token.
- `OriginGuard` da 03D continua protegendo login, refresh e logout; CORS foi configurado com credenciais naquela etapa.
- `GET /users/me` so pode ser acessado com Bearer JWT valido.

## Commit
`feat(web): integrar sessao persistente com refresh JWT`
