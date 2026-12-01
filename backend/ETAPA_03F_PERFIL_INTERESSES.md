# 03F — Salvar perfil e interesses no Spring Boot

## Problema corrigido
A etapa 03E implementou JWT, recuperacao da sessao e `GET /api/users/me`, mas nao implementou `PUT /api/users/me`, `POST /api/users/me/avatar` e `PUT /api/users/me/interests`.
O React chamava endpoints inexistentes e mostrava `Autenticacao necessaria` de forma enganosa.

## Arquivos
- `V3__profiles_interests.sql`: adiciona campos de perfil e cria `interests`, `categories` e `user_interests` no PostgreSQL. Nao executa nem altera SQL original do Lucas.
- `User` + `UserResponse`: idade, cidade, avatar, coordenadas opcionais e interesses.
- `ProfileController`, `ProfileService`, DTOs e `InterestRepository`: rotas reais.
- Upload: somente JPG/PNG ate 2MB; formato e dimensoes sao validados; imagem regravada como JPEG ate 256px, sem EXIF, e armazenada no campo TEXT `avatar_url` como data URI. Escolha pragmatica de MVP: antes de disponibilizar em producao, considerar armazenamento separado para fotos e regras de retencao LGPD.
- `SecurityConfig`: erros de rotas inexistentes nao viram aviso de autenticacao por causa do dispatch `/error`.
- `OnboardingPages.jsx`: texto intuitivo, foto opcional, erro de sessao mais claro.

## Instalar
1. **Backup do PostgreSQL** `elderconnect` no pgAdmin.
2. Confirme branch `feature/web-session` e `git status` sem alteracoes imprevistas.
3. Pare a API, copie as pastas `backend` e `frontend-web` do ZIP sobre a raiz do repositorio (mescle pastas).
4. `backend/`: `mvn test` (testes unitarios).
5. `backend/`: `.\TESTAR_PERFIL.ps1` (DB real; Flyway V3 e rollback dos cadastros de teste).
6. Inicie `backend/`: `.\postgre_start.ps1` em terminal separado.
7. `backend/`: `.\TESTAR_PERFIL_HTTP.ps1` (criara conta ficticia persistente).
8. `frontend-web/`: `npm test`, `npm run build`, `npm run dev`.
9. No browser (frontend com `VITE_API_MODE=api`), abra `http://localhost:5173`. Recarregue a pagina e complete idade/cidade; a selecao de foto e opcional. Participante escolhe interesses; organizador segue ao painel.
10. Atualize F5 para verificar dados salvos. Verifique logout e login.

## Limites
- Fotos de perfil sao salvas como data URI no banco, adequadas apenas para prototipo/MVP; para escala real, armazenar arquivos em bucket/armazenamento externo com URLs protegidas.
- Ainda NAO ha API real de eventos, recomendacoes, favoritos ou inscricoes. As telas dessas operacoes serao integradas depois.
- Nao comite `.env.local`, secrets, senhas, `node_modules` ou backups.
- Este pacote NAO altera `AuthPage.jsx` (correcao manual do splash deve ser mantida).
- Flyway V3 agora reservado. Lucas deve usar V4 em diante nas futuras migrations.

## Commit sugerido
`feat(profile): persistir perfil foto e interesses`
