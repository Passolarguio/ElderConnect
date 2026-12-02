# Integração 03K — Spring Boot ↔ Python Machine Learning

## Estado real da implementação (02/12/2026)

- Backend Java: `GET /api/recommendations`, somente `USER` autenticado, consulta eventos publicados futuros com vagas e filtra as pontuações usando os IDs reais do PostgreSQL.
- Python: `POST /predict`, serviço **experimental** na porta 8001, inicializado com classificador de regressão logística treinado em dados **sintéticos**. Este modelo **NÃO foi avaliado com usuários reais**.
- Web/Mobile: consomem o endpoint Java já previsto em `docs/CONTRATO_API.md`, sem acessar o Python diretamente.
- Modelo de produção / modelo do integrante de ML: **ainda pendente de integração/treinamento no repositório**.

## Contrato interno (implementado)

`POST http://127.0.0.1:8001/predict` (somente Spring deve chamar o Python):

```json
{
  "userInterests": ["arte", "musica"],
  "city": "Aracaju",
  "candidateEvents": [
    {"id": "UUID-real-1", "categoryId": "arte", "city": "Aracaju", "price": 0, "distanceKm": null},
    {"id": "UUID-real-2", "categoryId": "musica", "city": "Lagarto", "price": 20, "distanceKm": null}
  ]
}
```

Resposta, com valores **meramente ilustrativos**:

```json
{
  "modelVersion": "synthetic-logreg-v0",
  "scores": [
    {"eventId": "UUID-real-1", "probability": 0.83},
    {"eventId": "UUID-real-2", "probability": 0.49}
  ]
}
```

`GET /api/recommendations` no Spring devolve `{items: [{event, score, reason}], modelVersion}`. Em caso de indisponibilidade do Python: `{items: [], modelVersion: "unavailable"}`; sem candidatos elegíveis: `no-candidates`.

O Java valida cada UUID, intervalo do score, duplicidade e se o evento está realmente elegível. O Python nunca recebe nome, e-mail, JWT, senha, idade nem ID pessoal. Nenhuma distância é inventada: fica `null` até haver coordenadas validadas.

## Requisitos para o responsável pelo ML

1. Registrar fonte e tamanho do dataset e o mecanismo de obtenção de dados, com privacidade e consentimento quando aplicável.
2. Definir e justificar o rótulo-alvo, incluindo como tratar eventos não visualizados ou sem interação.
3. Fazer splits de treino/validação/teste sem leakage; comparar com a heurística do modo DEMO (`frontend-web/src/domain/recommendations.js`).
4. Apresentar precision, recall, F1, matriz de confusão e limitações do dataset, sem confundir métricas simuladas com métricas reais.
5. Versionar pipeline + pré-processamento e fornecer serviço `POST /predict` compatível.
6. Documentar métricas, comando de treino e teste, versões de dependências e evidências para o professor.
7. A atualização do classificador pode ocorrer sem mudar Web/Mobile, mantendo `/predict` e mudando `modelVersion`.

Consulte `machine-learning/README.md` e `backend/ETAPA_03K_ML.md` para comandos executáveis.
