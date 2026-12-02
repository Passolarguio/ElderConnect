# Etapa 03G — Eventos reais no PostgreSQL

## Objetivo

Publicar eventos com conta ORGANIZER, visualizar eventos PUBLICADOS futuros na Web e persistir tudo no PostgreSQL.
O React Web ja possui os formularios/telas e o adaptador HTTP (`/api/events`).
Esta etapa NAO implementa inscricoes, favoritos, contagem real de inscricoes ou Machine Learning.
Essas funcionalidades serao desenvolvidas na 03H e nas proximas etapas.

## Fonte da modelagem

`database/01_schema.sql` foi desenvolvido pelo Lucas e permanece preservado. `V4__create_events.sql`
traduz a tabela `events` para o esquema oficial Flyway, usando o UUID real de `users.id`.
A V3 ja criou `categories`, portanto V4 so cria `events` e indices; nao repete a tabela `users`.

## Mudancas

- NOVOS: `model/Event.java`, `model/Category.java`, `repository/EventRepository.java`,
  `repository/CategoryRepository.java`, `dto/CreateEventRequest.java`, `dto/EventResponse.java`,
  `service/EventService.java`, `controller/EventController.java`.
- NOVO: `src/main/resources/db/migration/V4__create_events.sql`.
- NOVOS TESTES: `EventServiceTest.java` e `EventIntegrationTest.java`.
- NOVOS SCRIPTS: `TESTAR_EVENTOS.ps1`, `TESTAR_EVENTOS_HTTP.ps1`.
- AJUSTADO: `SecurityConfig.java`, para que GET `/api/events/*/registrations` **nao** seja publico.
- AJUSTADO: tela Web de recomendacoes (texto honesto e link para Explorar); alertas do AppContext so avisam quando a busca de eventos falha, nao por endpoints opcionais ainda pendentes.

## Endpoints

- `GET /api/events` publico: array JSON com eventos `PUBLISHED` e com `startsAt` no futuro.
- `GET /api/events/{uuid}` publico: um evento `PUBLISHED` por ID.
- `POST /api/events` privado: exige Bearer JWT de `ORGANIZER`, retorna HTTP 201.
- Autor da publicacao vem do JWT, nunca de campo enviado pelo navegador.
- `registeredCount` e temporariamente `0` ate a etapa 03H, quando as inscricoes existirao.

## Instalar e validar

1. Faca backup de `elderconnect` no pgAdmin e confira que a V3 ja foi aplicada.
2. Pare o backend, extraia o ZIP na raiz do ElderConnect, mesclando somente `backend/` e `frontend-web/`.
3. Na pasta `backend`, execute `mvn test`.
4. Execute `./TESTAR_EVENTOS.ps1` no PowerShell para teste com PostgreSQL (rollback dos dados ficticios).
5. Inicie o backend com `./postgre_start.ps1`.
6. Em outro terminal `backend`, execute `./TESTAR_EVENTOS_HTTP.ps1`.
7. Web: com `VITE_API_MODE=api`, entre com uma conta ORGANIZER, publique um evento e
   confira-o com uma conta USER em Explorar. Teste F5 e reinicio do backend.
8. Antes do commit, revise `git status` e `git diff --cached --stat`. Nunca envie `.env.local`, senhas ou backups.

## Cuidado

- V4 **altera o banco real** quando o Spring Boot iniciar. Nao execute `database/01_schema.sql`.
- Se o banco `elderconnect` possuir uma tabela `events` criada manualmente fora do Flyway,
  NAO force a migracao; inspecione o banco e resolva o conflito antes de prosseguir.
- Este MVP nao faz pagamentos ou inscricoes na 03G; o preco e informativo.
