# Etapa 03K — Ponte Spring Boot ↔ Python (ML experimental)

**Não executa migrações**. Reutiliza V1–V6 sem alterar `users`, `events`, `registrations` ou `favorites`.

## Dependências
- Java 21, Spring Boot 4.1.3, PostgreSQL já configurados.
- Serviço Python: `machine-learning/README.md`.
- URL Python por variável de ambiente `ML_SERVICE_URL` (padrão `http://127.0.0.1:8001`).

## Endpoints
- `GET /api/recommendations`: somente conta `USER` autenticada via JWT. Retorna `{items:[{event,score,reason}],modelVersion}`.
- `POST /predict` na API Python (somente chamada interna do Spring).

## Segurança e comportamento
- Spring usa o usuário autenticado do JWT e somente eventos publicados, futuros e com vagas.
- O corpo enviado ao Python não contém nome/e-mail/senha/IDs pessoais.
- Não calcula distância inventada: `distanceKm` permanece `null` enquanto não houver geocodificação confirmada.
- Consulta Python com limite de conexão ~2 s e leitura ~3 s.
- Se o serviço Python não responder ou enviar IDs/escores inválidos, retorna recomendações vazias, sem afetar outros recursos.
- Os motivos da recomendação são descrições de fatos visíveis (cidade/interesse), não explicações causais do classificador.
- O score é **pontuação de um modelo sintético de demonstração** e não probabilidade empírica de um participante real se inscrever.

## Executar testes

```powershell
cd backend
mvn test
.\TESTAR_RECOMENDACOES_HTTP.ps1
```

O segundo teste pede e-mail e senha de uma conta USER já existente, sem criar dados falsos. Para essa chamada passar, Spring Boot e o Python devem estar rodando.

No frontend, execute `APLICAR_TEXTO_03K.ps1` na raiz depois de copiar os arquivos para atualizar os avisos de IA sem modificar outras telas. O código Web/Mobile já consome o contrato de recomendações; nenhuma mudança nos serviços HTTP do frontend é necessária.
