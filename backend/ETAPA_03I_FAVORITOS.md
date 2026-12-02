# ElderConnect 03I — Favoritos persistidos no PostgreSQL

## Objetivo

O React Web ja possui os coracoes e a tela Favoritos. A API de favoritos e a unica parte de negocio nova.
A tabela V6 e os endpoints funcionam com o Spring Boot 4.1, Hibernate e UUID.

## Contrato HTTP

- `GET /api/users/me/favorites` — somente USER, devolve `{ "eventIds": ["uuid", ...] }`.
- `POST /api/users/me/favorites/{eventId}` — somente USER; 201 no primeiro favorito e 200 se ja salvo.
- `DELETE /api/users/me/favorites/{eventId}` — somente USER, sempre 204 para o proprio usuario.
- 401 sem JWT, 403 para ORGANIZER, 404 em POST para evento ausente ou cancelado.

A API resolve o usuario pelo JWT, nao aceita IDs de usuarios enviados pelo frontend.
O banco impede duplicidades e preserva o isolamento entre participantes.

## Instalacao

1. Fazer backup Custom do banco `elderconnect` no pgAdmin, guardando-o fora do GitHub.
2. Parar o Spring Boot. Mesclar a pasta `backend` do ZIP com a pasta `backend` do repositorio;
   mesclar tambem `frontend-web`. Nunca apagar as pastas inteiras.
3. Executar `mvn test` no `backend` (sem senha do DB os testes PostgreSQL ficam desabilitados).
4. Executar `./TESTAR_FAVORITOS.ps1` no PowerShell, na pasta `backend`.
   A primeira inicializacao com PostgreSQL aplica automaticamente V6 do Flyway.
5. Iniciar o backend com `./postgre_start.ps1`, em um terminal separado.
6. Executar `./TESTAR_FAVORITOS_HTTP.ps1` no outro terminal `backend`.
7. No React Web em `VITE_API_MODE=api`, favoritar um evento e verificar a aba Favoritos.
   Pressionar F5, sair, entrar novamente e testar remover e salvar de novo.
8. Depois de tudo aprovado, registrar o commit da 03I.

## Cuidado

- Nao executar `database/01_schema.sql` ou `database/02_seed.sql` no banco ativo.
- V1 a V5 permanecem intocadas; V6 cria apenas `favorites`.
- O teste HTTP cria duas contas e um evento de demonstracao que permanecem no PostgreSQL.
- Senhas do PostgreSQL, segredos JWT, `.env.local` e backups nao devem ser enviados ao GitHub.
- Favoritos nao devem ser confundidos com inscricoes: salvar um coracao nao ocupa vaga.
