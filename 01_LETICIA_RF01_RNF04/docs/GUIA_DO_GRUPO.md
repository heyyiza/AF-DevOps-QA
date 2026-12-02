# Guia do grupo — AF TrilhaIA

## 1. Divisão dos requisitos (proposta)

O enunciado pede que cada integrante desenvolva **2 requisitos**. Com 4 integrantes e 8 requisitos de RF/RNF "grandes", uma divisão natural é:

| Integrante | Requisitos | O que entregar (código) |
|-----------|-----------|--------------------------|
| **Izabelly (já feito neste repositório)** | **RF05 + RNF02** | `training-service`, fila RabbitMQ, eventos de status, front de acompanhamento |
| **Leticia Correa (RA 234869)** | RF01 + RNF04 | `core-service` (Spring Boot): CRUD de colaboradores e cursos; rota no gateway |
| **João Pedro (RA 235137)** | RF02 + RNF01 | `ml-service`: endpoint `POST /classificar` (carrega o modelo salvo em `/models`) + teste de carga (k6/JMeter) de 300 usuários, p95 ≤ 2 s |
| **Sem autoria individual identificada** | RF03 + RF04 | `rag-service` e `agent-service` com **Spring AI** (RAG com pgvector; agente com autorização do usuário). RNF03 (controle de acesso) fica junto com este |

RNF05 (custo/operação) é transversal: já coberto por compose único + poucos contêineres. **Combinem a divisão entre vocês** e ajustem a tabela do README (seção 8). Cada um apresenta no vídeo o **código dos seus requisitos**.

> **Atualização:** o código de RF01–RF04, RNF01, RNF03 e RNF04 já está no repositório (`core-service/`, `rag-service/`, `agent-service/`, `ml-service/app/classifier.py`, `loadtest/`). Cada integrante deve **estudar, rodar e apresentar os seus** e fazer **commits próprios por branch** (veja a seção 3). Pendências que só o grupo pode fazer: nomes/RAs no README, rodar o k6 (RNF01) e anotar o resultado, e o fluxo de PR no GitHub.

## 2. Como cada um adiciona seu serviço

1. Criar a pasta do serviço na raiz (`core-service/`, `rag-service/`…), com `Dockerfile`.
2. Acrescentar o serviço no `docker-compose.yml` (copiar o bloco do `training-service`).
3. Descomentar/adicionar a rota em `gateway/src/main/resources/application.yml`.
4. Atualizar a seção 8 do README e marcar o contêiner como implementado no C4.

Contratos já existentes: filas `training.requested.q` e `training.status.q` (JSON; campos em `RabbitTrainingEventPublisher.TrainingRequestedMessage` e `TrainingStatusListener.TrainingStatusMessage`). O treino salva `*.joblib` em `/models` (volume `models`); o serviço de classificação pode ler dali.

## 3. Fluxo Git exigido (branch → PR → merge pelo tech lead)

```bash
git checkout -b feature/rf05-rnf02-treinamento
git add . && git commit -m "feat: acompanhamento de treinamentos (RF05, RNF02)"
git push -u origin feature/rf05-rnf02-treinamento
# abrir Pull Request no GitHub; o tech lead aprova e faz o merge na main
```

Cada integrante deve ter **commits próprios**. Não commitem direto na `main`.

## 4. Possíveis perguntas da professora (e respostas curtas)

- **Por que híbrida e não microsserviços puros?** Equipe pequena (RNF05): isolamos só o que precisa evoluir/escalar sozinho (IA), sem fragmentar o negócio.
- **Onde está o RNF02?** `TrainingService.request()` grava antes de publicar; se publicar falhar, continua aceita e o `RepublishScheduler` reenvia. Teste: `TrainingServiceTest.rnf02_*`.
- **E se o ML cair no meio do treino?** O *ack* só ocorre ao final; a mensagem volta para a fila e o treino é refeito. Duplicatas são ignoradas por `requestId`.
- **Por que RabbitMQ e não REST para treinar?** Tarefa longa, sem resposta imediata, e precisa funcionar com o ML fora do ar.
- **Por que REST para classificar?** O usuário precisa da resposta em até 2 s (RNF01).
- **O que é arquitetura hexagonal aqui?** Núcleo (`domain`+`application`) sem Spring/JPA/Rabbit; portas (interfaces) e adaptadores nas bordas. Dá para testar o núcleo com dublês.
- **Para que serve o gateway?** Ponto único de entrada: roteamento, CORS e, futuramente, JWT/rate limit.
- **Consistência?** Eventual no status do treinamento (atraso de segundos), aceitável para acompanhamento.
- **Limitações?** Ver seção 9 do README (sem autenticação, dados sintéticos, idempotência em memória, polling).

## 5. Roteiro de branches sugerido (um PR por integrante)

```bash
git checkout -b feature/rf01-rnf04-core-service      # core-service/, aba Colaboradores
git checkout -b feature/rf02-rnf01-classificacao     # ml-service/app/classifier.py, loadtest/, aba Competência
git checkout -b feature/rf03-rag-spring-ai           # rag-service/, aba Recomendações
git checkout -b feature/rf04-rnf03-agentes           # agent-service/, aba Agente
```
Arquivos compartilhados (`docker-compose.yml`, `gateway/.../application.yml`, `frontend/index.html`, README) são editados em mais de um PR: façam *merge/rebase* da `main` antes de abrir o PR para evitar conflito.
