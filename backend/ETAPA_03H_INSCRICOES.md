# ElderConnect — Etapa 03H: inscricoes e participantes

**Base exigida**: Etapa 03G instalada e commitada; Flyway V1–V4 existentes.
A etapa 03H acrescenta **somente a V5**, com a tabela `registrations` da modelagem do Lucas adaptada para UUID.
Nao executar `database/01_schema.sql`, e nao alterar V1–V4.

## Endpoints

- `POST /api/events/{id}/registrations`: USER autenticado; HTTP 201; 409 se duplicado ou lotado.
- `DELETE /api/events/{id}/registrations/me`: USER autenticado; HTTP 204.
- `GET /api/users/me/registrations`: USER autenticado; `{"eventIds":[...]}`.
- `GET /api/events/{id}/registrations`: somente dono ORGANIZER do evento; array `[{"userId":"...","name":"...","registeredAt":"..."}]`.

## Garantias implementadas

- Verificacao de vagas ocorre com lock pessimista na linha do evento e transacao.
- Um usuario possui no maximo uma linha por evento (`UNIQUE(user_id,event_id)`).
- Cancelamento marca a linha CANCELLED (nao apaga historico); reinscricao ativa a mesma linha.
- Contagem `registeredCount` dos eventos publicados considera apenas inscricoes ACTIVE.
- A lista de inscritos nao divulga email e nao e publica.

## Instalar

1. Pare Spring Boot e Vite.
2. Faca backup no pgAdmin antes da nova migracao V5.
3. Extraia o ZIP na raiz do repositorio, mesclando `backend/` e `frontend-web/`.
4. Rodar na pasta `backend`: `mvn test`.
5. Com PostgreSQL e backup confirmados: `.\TESTAR_INSCRICOES.ps1`.
6. Inicie API usando `.\postgre_start.ps1` e em outro terminal execute `.\TESTAR_INSCRICOES_HTTP.ps1`.
7. Na Web, entre como USER, clique `Quero participar`; confira em `Inscricoes`. Saia, entre como ORGANIZER e use `Participantes` na barra lateral.
8. Verifique F5 e teste com evento de 1 vaga e 2 usuarios. Nao faca commit antes dos testes.

**Avisos:** este pacote nao implementa favoritos nem Machine Learning. O projeto Web em modo API continuara avisando sobre endpoints ainda pendentes, conforme os outros fluxos forem implementados.

## Registro no GitHub (somente apos validar)

```powershell
git add backend frontend-web
git diff --cached --check
git diff --cached --stat
git commit -m 'feat(registrations): confirmar participacoes e listar inscritos'
git push origin main
```
