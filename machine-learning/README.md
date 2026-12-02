# ElderConnect 03K — Integração do Machine Learning (EXPERIMENTAL)

**Status do repositório em 02/12/2026:** o modelo real do integrante responsável ainda não está publicado. Esta etapa instala uma ponte real **Spring Boot → Python FastAPI → modelos de classificação**, testável de ponta a ponta.

O classificador `synthetic-logreg-v0` é uma **regressão logística treinada somente com dados sintéticos** (rótulos hipotéticos). Isso demonstra tecnicamente treino, persistência, inferência e ranking — **NÃO demonstra precisão com pessoas reais**, nem substitui o trabalho científico da equipe. As métricas do treino são só sobre dados simulados.

## Executar no Windows

Em um terminal do VS Code, na pasta `machine-learning`:

```powershell
python --version
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe train_model.py
.\.venv\Scripts\python.exe -m pytest -q
.\.venv\Scripts\python.exe -m uvicorn serve:app --host 127.0.0.1 --port 8001
```

Mantenha esse terminal **aberto**. Em outro terminal, inicie o backend normalmente via `backend/postgre_start.ps1` (com PostgreSQL). A URL Python usada pelo Spring é `ML_SERVICE_URL`, padrão `http://127.0.0.1:8001`.

Para verificar:
- `http://127.0.0.1:8001/health` → status `ready`, versão `synthetic-logreg-v0`, `trainingData: synthetic`.
- `GET http://localhost:8080/api/recommendations` **com Bearer de uma conta USER** → `{items:[{event,score,reason}],modelVersion}`.
- O script `backend/TESTAR_RECOMENDACOES_HTTP.ps1` testa com uma conta existente; não cria contas nem eventos.

**O celular e o navegador só consultam Spring Boot na porta 8080**; o Python usa 127.0.0.1 e não deve ser publicado diretamente na internet. O serviço recebe somente interesses, cidade e campos mínimos dos eventos. O servidor não envia nomes, e-mails, JWTs ou coordenadas exatas ao Python.

## Contrato com a equipe de ML

`POST /predict`

```json
{
  "userInterests": ["arte", "leitura"],
  "city": "Aracaju",
  "candidateEvents": [
    {"id":"UUID-do-evento", "categoryId":"arte", "city":"Aracaju", "price":0, "distanceKm":null}
  ]
}
```

Resposta:

```json
{"modelVersion":"synthetic-logreg-v0", "scores":[{"eventId":"UUID-do-evento", "probability":0.82}]}
```

Os valores são exemplos do formato, **não resultados reais**. Quando o colega entregar seu modelo, ele poderá manter este contrato `/predict` e trocar o classificador e pré-processamento Python, com um `modelVersion` novo. Não é necessário alterar Web, Mobile ou os endpoints públicos Java. O serviço Python deve rejeitar requisições malformadas e o backend valida os IDs e pontuações retornados.

## O que ainda precisa ser feito para um ML acadêmico confiável

1. Definir com a equipe como obter dados de interesse/participação com fundamento de privacidade e consentimento.
2. Justificar os rótulos: ausência de inscrição NÃO significa automaticamente desinteresse.
3. Treinar e validar o modelo real com separação correta de dados e classes, evitar vazamento.
4. Comparar com a heurística do modo DEMO (baseline simples), reportar precision/recall/F1 e limitações por grupos/perfis.
5. Registrar o dataset, suas fontes, pré-processamento, métricas reprodutíveis, versões e evidências de inferência.
6. Substituir textos da interface para indicar modelo treinado com dados apropriados só depois de verificar isso de fato.

**Disponibilidade:** se o Python estiver desligado, `/api/recommendations` retorna `{items:[],modelVersion:"unavailable"}`. Isso **não bloqueia login, Explorar, favoritos ou inscrições**. Sem eventos publicados e futuros com vagas, devolve `no-candidates`.

Modelos `.joblib` gerados por `train_model.py` são ignorados pelo Git. Jamais carregar arquivos `.joblib` não confiáveis (podem executar código ao abrir).
