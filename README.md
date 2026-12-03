# TrilhaIA — Plataforma inteligente de formação e competências

> **AF — DevOps e QA (Facens)** · Spring Boot + Spring AI + FastAPI · Front-end + Back-end · Docker
>
> **Equipe:** Leticia Correa — RA 234869; João Pedro — RA 235137; Izabelly — RA 235410; Lucas Carvalho — RA 180352 · **Data:** 02/12/2026

## Sumário

1. [O problema e os requisitos](#1-o-problema-e-os-requisitos)
2. [Como executar](#2-como-executar)
3. [Arquitetura C4](#3-arquitetura-c4) (níveis 1, 2 e 3)
4. [Respostas ao estudo de caso (a–e)](#4-respostas-ao-estudo-de-caso)
5. [Microsserviços e API Gateway](#5-microsserviços-e-api-gateway)
6. [Arquitetura hexagonal no `training-service`](#6-arquitetura-hexagonal-no-training-service)
7. [Comunicação síncrona × assíncrona](#7-comunicação-síncrona--assíncrona)
8. [Status de implementação e divisão da equipe](#8-status-de-implementação-e-divisão-da-equipe)
9. [Limitações](#9-limitações)
10. [Considerações finais](#10-considerações-finais)

---

## 1. O problema e os requisitos

Uma empresa de educação corporativa quer uma plataforma em que colaboradores **avaliem competências**, **recebam recomendações de cursos** e **acompanhem sua evolução**. A plataforma usa Spring Boot (negócio), Python/FastAPI (Machine Learning), RabbitMQ (mensageria) e REST, além de **RAG** (consulta a documentos institucionais) e **agentes de IA**. A equipe técnica é pequena, mas o número de usuários deve crescer e os componentes de IA precisam evoluir de forma independente.

| ID | Requisito |
|----|-----------|
| RF01 | Cadastro e consulta de colaboradores e cursos |
| RF02 | Classificar o nível de competência do colaborador com ML |
| RF03 | Recomendar cursos com informações recuperadas de documentos institucionais por RAG |
| RF04 | Agentes de IA coordenam orientação e acompanhamento, com autorização do usuário |
| RF05 | Usuário acompanha o andamento das solicitações de treinamento de modelos |
| RNF01 | 95% das classificações em até 2 s com 300 usuários simultâneos |
| RNF02 | Continuar aceitando solicitações de treinamento com o serviço de ML indisponível |
| RNF03 | Proteger dados pessoais e controlar o acesso dos agentes a informações e ferramentas |
| RNF04 | Evolução independente dos componentes de IA, sem comprometer cadastro e consulta |
| RNF05 | Custos de infraestrutura/operação compatíveis com equipe técnica reduzida |

## 2. Como executar

Pré-requisito: Docker com Compose.

```bash
docker compose up --build
```

| Serviço | URL |
|---------|-----|
| **Front-end** | http://localhost:3000 |
| API Gateway | http://localhost:8080 (ex.: `GET /api/treinamentos`) |
| Console RabbitMQ | http://localhost:15672 (`guest` / `guest`) |

A aplicação roda **sem chave de API e sem internet** (perfil `local`). Para usar LLM/embeddings reais da OpenAI via Spring AI, copie `.env.example` para `.env`, preencha `AI_PROFILE=openai` e `OPENAI_API_KEY`, e rode o mesmo comando. Se você já subiu uma versão anterior, rode `docker compose down -v` antes (o PostgreSQL agora usa a imagem com pgvector).

### Roteiro de demonstração (RF05 + RNF02)

1. Abra http://localhost:3000, solicite um treinamento e acompanhe a barra de progresso (Na fila → Treinando → Concluído, com a acurácia).
2. **Derrube o ML:** `docker compose stop ml-service`. O indicador "ML fora do ar" fica vermelho. Solicite outro treinamento: ele é **aceito** (HTTP 202) e fica "Na fila".
3. **Suba o ML:** `docker compose start ml-service`. A solicitação pendente é consumida e concluída sozinha.
4. **Derrube o broker:** `docker compose stop rabbitmq`. Solicite um treinamento: continua aceito (o front avisa que será enviado quando o broker voltar). Com `docker compose start rabbitmq`, o reenvio automático (a cada 10 s) entrega a mensagem.

### Roteiro de demonstração (RF01–RF04, RNF01, RNF03, RNF04)

1. **RF01** — aba *Colaboradores e cursos*: cadastre um colaborador (o CPF volta mascarado) e filtre cursos.
2. **RF02** — aba *Competência (ML)*: classifique um perfil e salve o nível no cadastro (a resposta traz a latência em ms).
3. **RF03** — aba *Recomendações (RAG)*: peça "quero evoluir em dados"; veja os cursos, o motivo e os **trechos dos documentos** que fundamentam a resposta.
4. **RF04 / RNF03** — aba *Agente de IA*: sem autorizações, peça "recomende o que estudar em dados" → o passo aparece como **Negado**. Marque *Recomendar* e repita → **Permitido**. Marque *Solicitar treinamento* e peça `solicitar treinamento do modelo "classificador-v3"`: sem o checkbox de confirmação fica **Aguardando confirmação**; com ele, o treinamento é criado e aparece na aba *Treinamentos*. A tabela *Auditoria* mostra todas as tentativas.
5. **RNF04** — `docker compose stop rag-service agent-service`: cadastro, consulta e classificação continuam funcionando.
6. **RNF01** — com tudo no ar: `docker run --rm -i --network host grafana/k6 run - < loadtest/classificar.js` (300 usuários simultâneos; o limiar p95 < 2 s está no script). Registre o resultado na seção 8.

### Testes

```bash
cd training-service && mvn test      # domínio, caso de uso (RNF02) e controller
cd ml-service && pip install -r requirements.txt && pytest
cd core-service && mvn test         # CPF mascarado, resumo sem dados pessoais, cadastro
cd rag-service && mvn test          # embedding local, chunking, ranking de cursos
cd agent-service && mvn test        # ToolGuard (RNF03), mascaramento de PII, planejador
```

---

## 3. Arquitetura C4

Todos os contêineres abaixo estão **implementados** neste repositório (ver seção 8).

### Nível 1 — Contexto

```mermaid
flowchart TB
    colab(["👤 Colaborador<br/>faz avaliações, recebe recomendações<br/>e acompanha treinamentos"])
    adm(["👤 Administrador / RH<br/>cadastra cursos e documentos,<br/>solicita treinamento de modelos"])

    trilha["<b>TrilhaIA</b><br/>[Sistema de software]<br/>Avaliação de competências, recomendação<br/>de cursos e acompanhamento da evolução"]

    llm["Provedor de LLM / Embeddings<br/>[Sistema externo]"]
    docs["Documentos institucionais<br/>[Fonte de dados — PDFs, políticas, trilhas]"]

    colab -->|"usa (HTTPS)"| trilha
    adm -->|"usa (HTTPS)"| trilha
    trilha -->|"gera respostas e embeddings (HTTPS)"| llm
    trilha -->|"ingere para o RAG"| docs
```

### Nível 2 — Contêineres (e limites de implantação)

Todos os contêineres rodam na **mesma rede Docker** (`docker compose`) — esse é o limite de implantação do ambiente da AF. Em produção, cada serviço de IA escalaria como réplica independente atrás do gateway.

```mermaid
flowchart LR
    user(["👤 Usuário<br/>[navegador]"])

    subgraph deploy["Limite de implantação: rede Docker (docker compose)"]
        direction LR
        front["<b>Front-end</b><br/>[nginx + HTML/JS]<br/>:3000"]
        gw["<b>API Gateway</b><br/>[Spring Cloud Gateway]<br/>:8080 — ponto único de entrada"]

        subgraph negocio["Negócio (Spring Boot)"]
            core["<b>core-service</b> ⟨RF01⟩<br/>[Spring Boot, monolito modular]<br/>colaboradores e cursos"]
            train["<b>training-service</b> ⟨RF05, RNF02⟩<br/>[Spring Boot, hexagonal]<br/>solicita e acompanha treinamentos"]
        end

        subgraph ia["Componentes de IA (evoluem de forma independente — RNF04)"]
            ml["<b>ml-service</b> ⟨RF02, treino⟩<br/>[Python / FastAPI]<br/>classifica competência e treina modelos"]
            rag["<b>rag-service</b> ⟨RF03⟩<br/>[Spring Boot + Spring AI]<br/>recupera documentos e recomenda cursos"]
            agent["<b>agent-service</b> ⟨RF04, RNF03⟩<br/>[Spring Boot + Spring AI]<br/>agentes com autorização do usuário"]
        end

        mq[["<b>RabbitMQ</b><br/>exchange trilha.events<br/>filas duráveis"]]
        pg[("<b>PostgreSQL</b><br/>schemas por serviço<br/>+ pgvector (RAG)")]
        models[("<b>Volume de modelos</b><br/>*.joblib")]
    end

    llm["LLM / Embeddings<br/>[externo]"]

    user -->|HTTPS| front
    front -->|"REST /api/*"| gw
    gw -->|REST| core
    gw -->|REST| train
    gw -->|"REST /api/ml/classificar"| ml
    gw -->|REST| rag
    gw -->|REST| agent

    train -->|"JDBC"| pg
    core -->|JDBC| pg
    rag -->|"JDBC (vetores)"| pg
    agent -->|"JDBC (autorizações e auditoria)"| pg
    rag -->|"REST (catálogo de cursos)"| core

    train -. "AMQP: training.requested" .-> mq
    mq -. "AMQP: training.requested.q" .-> ml
    ml -. "AMQP: training.status" .-> mq
    mq -. "AMQP: training.status.q" .-> train
    ml --- models

    rag -->|"HTTPS (só no perfil openai)"| llm
    agent -->|"HTTPS (só no perfil openai)"| llm
    agent -->|"REST (treinamentos)"| train
    agent -->|"REST (perfil mínimo, só com autorização)"| core
    agent -->|REST| rag

```

### Nível 3 — Componentes do `training-service` (hexagonal)

```mermaid
flowchart TB
    subgraph in["Adaptadores de entrada (driving)"]
        ctrl["TrainingController<br/>[REST]"]
        lst["TrainingStatusListener<br/>[@RabbitListener]"]
        sch["RepublishScheduler<br/>[@Scheduled]"]
    end

    subgraph app["Núcleo da aplicação (sem framework)"]
        pin{{"Portas de entrada<br/>RequestTrainingUseCase<br/>QueryTrainingUseCase<br/>UpdateTrainingStatusUseCase<br/>RepublishPendingUseCase"}}
        svc["TrainingService<br/>[casos de uso]"]
        dom["Domínio<br/>TrainingRequest · TrainingStatus"]
        pout{{"Portas de saída<br/>TrainingRepositoryPort<br/>TrainingEventPublisherPort"}}
    end

    subgraph out["Adaptadores de saída (driven)"]
        jpa["JpaTrainingRepositoryAdapter<br/>[Spring Data JPA]"]
        pub["RabbitTrainingEventPublisher<br/>[RabbitTemplate]"]
    end

    pgdb[("PostgreSQL")]
    rmq[["RabbitMQ"]]

    ctrl --> pin
    lst --> pin
    sch --> pin
    pin --> svc
    svc --> dom
    svc --> pout
    pout --> jpa
    pout --> pub
    jpa --> pgdb
    pub --> rmq
```

---

## 4. Respostas ao estudo de caso

### a) Organização arquitetural no código (6 pts)

**Escolha: solução híbrida** — um **núcleo de negócio modular** (cadastro/consulta, RF01) + **serviços de IA independentes** (ML, RAG e agentes), todos atrás de um **API Gateway**. Não é a Alternativa A pura (monolito com IA acoplada) nem a B pura (um microsserviço por funcionalidade).

| Critério | Como a decisão atende |
|----------|----------------------|
| **Modularidade** | Fronteiras por capacidade: negócio (`core-service`, `training-service`) × IA (`ml-service`, `rag-service`, `agent-service`). Dentro de cada serviço Spring, pacotes/módulos coesos; o `training-service` usa arquitetura hexagonal. |
| **Acoplamento** | Serviços só se enxergam por **contrato** (REST/JSON e eventos). Cada serviço é dono dos seus dados (schema próprio); ninguém lê a tabela do outro. O núcleo não depende de nenhum SDK de IA. |
| **Escalabilidade** | O que cresce com os usuários é a **classificação** (RNF01): `ml-service` é *stateless* com o modelo em memória e escala em réplicas sozinho, sem escalar cadastro. O treino pesado é assíncrono (fila) e não disputa CPU com as consultas. |
| **Manutenção** | Python (ML) e Java (negócio) evoluem em ciclos distintos, com testes e *deploy* separados. Trocar modelo, *embedding* ou LLM não toca em cadastro (RNF04). |
| **Complexidade operacional** | Apenas **7 contêineres de aplicação** (front, gateway e 5 serviços) **+ 2 de infraestrutura** (PostgreSQL, RabbitMQ), um único banco com schemas separados e um único `docker compose` — em vez de dezenas de microsserviços de granularidade fina. Evitamos decompor o negócio em muitos microsserviços, o que exigiria mais pipelines, observabilidade e pessoas (RNF05). |

**Por que não a Alternativa A?** Python (ML) é incompatível com um monolito JVM: a "integração" já exige processo separado. RAG/agentes mudam com frequência e o acoplamento faria cada mudança de IA arriscar o cadastro, ferindo RNF04.
**Por que não a Alternativa B pura?** Decompor `colaboradores`, `cursos`, `avaliações`… em serviços separados traria custo operacional sem ganho real para uma equipe pequena, ferindo RNF05.

### b) Diagrama C4 nível 2 (1 pt)

Veja o [diagrama de Contêineres](#nível-2--contêineres-e-limites-de-implantação). Ele mostra aplicações (front, gateway, serviços Spring e FastAPI), bancos (PostgreSQL + pgvector, volume de modelos), mecanismos de comunicação (REST e RabbitMQ), a integração negócio ↔ ML/RAG/agentes e o limite de implantação (rede Docker).

### c) Comunicação arquitetural (2 pts)

| Interação | Meio | Justificativa |
|-----------|------|---------------|
| Front → Gateway → qualquer serviço | **REST** | Request/response do usuário; o gateway centraliza roteamento, CORS e (futuramente) autenticação. |
| Classificar competência (RF02) → `ml-service` | **REST** | Resposta **imediata** (RNF01, ≤ 2 s). Inferência é rápida (modelo em memória). Falha: *timeout* curto e erro claro ao usuário (ou *circuit breaker*). |
| Cadastro/consulta (RF01) | **REST** | CRUD síncrono; baixa latência; consistência imediata. |
| Recomendação por RAG (RF03) | **REST** | O usuário espera a resposta na tela; o tempo é dominado pelo LLM, então usar *timeout* e mostrar estado de "processando". |
| Agente → ferramentas/dados (RF04) | **REST** | Cada chamada passa pelo controle de acesso (RNF03) e precisa de resultado para o agente decidir o próximo passo. |
| **Solicitar treinamento** → `ml-service` | **RabbitMQ** (`training.requested`) | Tarefa **longa** (segundos a minutos), sem resposta imediata. A fila **desacopla** no tempo: o treinamento é aceito mesmo com o ML fora (RNF02). |
| **Progresso do treinamento** `ml-service` → `training-service` | **RabbitMQ** (`training.status`) | Eventos de progresso; o ML não precisa conhecer quem consome nem esperar por ele. Habilita o acompanhamento (RF05). |

**Tratamento de falhas (implementado):** (1) a solicitação é **gravada no banco antes** de publicar; (2) se o broker estiver fora, ela continua aceita e um agendador **reenvia** as pendentes; (3) filas e mensagens **duráveis**; (4) o ML só dá *ack* **depois** de concluir (se cair, a mensagem volta); (5) consumidor **idempotente** (a entrega é *at-least-once*); (6) mensagem inválida não entra em loop de reentrega.

### d) Requisitos arquiteturalmente significativos — ASRs (0,5 pt)

| ASR | Decisão que influencia | Como |
|-----|------------------------|------|
| **RNF02** — aceitar treinamentos com o ML indisponível | **Integração** | Troca REST síncrono por **mensageria assíncrona** (RabbitMQ) no treinamento, com filas duráveis declaradas pelo produtor e *persist-before-publish* com reenvio. Sem esse requisito bastaria uma chamada REST ao ML. |
| **RNF01** — 95% ≤ 2 s com 300 usuários | **Infraestrutura / organização** | Isola a inferência em um serviço **stateless e escalável horizontalmente** (réplicas atrás do gateway), modelo carregado em memória, e tira o treino pesado do caminho da consulta. Em um monolito, o treino competiria por CPU com as respostas. |
| **RNF04** — evolução independente da IA | **Organização** | Define a fronteira **híbrida**: IA em serviços próprios (FastAPI/Spring AI) com contrato por API/eventos, banco por serviço e *deploy* separado. É a razão de não adotarmos o monolito puro. |

### e) ADR resumido (0,5 pt)

**ADR-001 — Arquitetura híbrida (núcleo modular + serviços de IA) com REST e RabbitMQ**

- **Status:** Aceita — 02/12/2026
- **Contexto:** Equipe pequena (RNF05), crescimento de usuários (RNF01), IA que evolui em ritmo próprio (RNF04) e tarefas longas de ML que não podem bloquear nem depender da disponibilidade do ML (RNF02). Python e Java coexistem.
- **Decisão:** Manter o negócio em um núcleo modular Spring Boot e isolar ML (FastAPI), RAG e agentes (Spring AI) em serviços independentes, expostos por um API Gateway. Usar **REST** onde há resposta imediata e **RabbitMQ** para o treinamento de modelos (fila + eventos de status).
- **Justificativa:** Dá evolução e escala independentes onde importa (IA) sem pagar a complexidade de decompor todo o negócio em microsserviços. A mensageria entrega o RNF02 e permite acompanhar o progresso (RF05).
- **Consequências / trade-offs:** (+) isolamento de falhas, escala seletiva, ciclos de *deploy* separados. (−) mais contêineres e contratos para manter; **consistência eventual** no status do treinamento (o usuário vê o progresso com atraso de segundos); entrega *at-least-once* exige consumidores idempotentes; um broker a mais para operar.

Decisão complementar: [ADR-002 — *persist-before-publish* com reenvio](docs/adr/ADR-002-persist-before-publish.md).

---

## 5. Microsserviços e API Gateway

- **Microsserviços:** cada serviço tem repositório de código, `Dockerfile`, processo e (quando aplicável) dados próprios, e se comunica por contrato (REST/JSON ou eventos JSON no RabbitMQ). O `training-service` (Java) e o `ml-service` (Python) se integram **sem compartilhar código**: apenas o formato JSON das mensagens.
- **API Gateway (Spring Cloud Gateway, porta 8080):** único ponto de entrada. Roteia por prefixo (`/api/treinamentos/**` → `training-service`, `/api/ml/**` → `ml-service`, `/api/colaboradores/**` e `/api/cursos/**` → `core-service`, `/api/recomendacoes/**` → `rag-service`, `/api/agentes/**` → `agent-service`), remove o prefixo (`StripPrefix`) e centraliza CORS. É o lugar natural para autenticação JWT, *rate limit* e *circuit breaker* (RNF03/RNF01). O front **só conhece o gateway**; adicionar um serviço novo é acrescentar uma rota em [`gateway/src/main/resources/application.yml`](gateway/src/main/resources/application.yml).
- **Por que gateway:** desacopla clientes da topologia interna, evita expor cada porta e permite trocar/escalar serviços sem mudar o front.

## 6. Arquitetura hexagonal no `training-service`

O núcleo (`domain` + `application`) **não importa Spring, JPA nem RabbitMQ**. Ele fala apenas com **portas** (interfaces); **adaptadores** nas bordas fazem a tradução.

```
training-service/src/main/java/br/com/trilhaia/training/
├── domain/                  TrainingRequest, TrainingStatus  (regras: status não regride, terminal é imutável)
├── application/
│   ├── port/in/             casos de uso (o que o mundo pode pedir ao núcleo)
│   ├── port/out/            TrainingRepositoryPort, TrainingEventPublisherPort (o que o núcleo precisa)
│   └── service/             TrainingService (implementa os casos de uso)
├── adapter/in/              web (REST) · messaging (@RabbitListener) · scheduler
├── adapter/out/             persistence (JPA/PostgreSQL) · messaging (RabbitTemplate)
└── config/                  BeanConfig (composition root) · RabbitConfig (topologia)
```

**Ganho concreto:** o RNF02 é testado em `TrainingServiceTest` com um *publisher* falso que simula o broker fora do ar — sem Spring, sem banco e sem RabbitMQ. Trocar RabbitMQ por Kafka ou PostgreSQL por outro banco muda só um adaptador.

## 7. Comunicação síncrona × assíncrona

**Fluxo de um treinamento (assíncrono):**

```mermaid
sequenceDiagram
    actor U as Usuário
    participant F as Front
    participant G as Gateway
    participant T as training-service
    participant DB as PostgreSQL
    participant Q as RabbitMQ
    participant M as ml-service

    U->>F: Solicitar treinamento
    F->>G: POST /api/treinamentos
    G->>T: POST /treinamentos
    T->>DB: grava (PENDING, published=false)
    T->>Q: publica training.requested
    T-->>F: 202 Accepted (id)
    Note over T,M: RNF02 — se o ML ou o broker estiverem fora,<br/>a solicitação já está aceita e gravada
    Q->>M: entrega mensagem
    loop etapas do treino
        M->>Q: training.status (PROCESSING, %)
        Q->>T: evento de status
        T->>DB: atualiza progresso
    end
    M->>Q: training.status (COMPLETED, acurácia)
    loop a cada 2 s
        F->>G: GET /api/treinamentos
        G->>T: GET /treinamentos
        T-->>F: lista com progresso (RF05)
    end
```

- **Síncrona (REST):** quando o usuário precisa da resposta agora (consultas, classificação, recomendação, ações de agentes). Simples de depurar e com consistência imediata; a desvantagem é o acoplamento temporal — por isso exige *timeout* e tratamento de erro.
- **Assíncrona (RabbitMQ):** para trabalho longo e para desacoplar disponibilidade (treinamento). A desvantagem é a consistência eventual e a necessidade de idempotência — aceitável aqui porque o acompanhamento (RF05) é, por natureza, uma visão em andamento.
- **Acompanhamento no front:** *polling* a cada 2 s (simples e sem estado no gateway). SSE/WebSocket seria a evolução natural.

## 8. Status de implementação e divisão da equipe

| Parte | Requisitos | Situação |
|-------|-----------|----------|
| `training-service`, fila RabbitMQ, eventos de status, aba *Treinamentos* | **RF05, RNF02** | ✅ implementado |
| Gateway, `docker-compose`, front, documentação C4/ADR (compartilhadas) | RNF05 (+ base de RNF04) | ✅ implementado |
| `core-service` (colaboradores e cursos; sem dependência de IA) + aba *Colaboradores e cursos* | **RF01, RNF04** | ✅ implementado |
| `ml-service`: `POST /classificar` (modelo em memória) + `loadtest/classificar.js` (k6) + aba *Competência* | **RF02, RNF01** | ✅ implementado · ⏳ **rodar o k6 e anotar o resultado aqui** |
| `rag-service` (**Spring AI** + pgvector) + aba *Recomendações* | **RF03** | ✅ implementado |
| `agent-service` (**Spring AI** tool calling, autorização, auditoria) + aba *Agente* | **RF04, RNF03** | ✅ implementado |

**Divisão de responsabilidades:**

| Integrante | Requisitos | Observação |
|---|---|---|
| Izabelly Fernandes| RF05 + RNF02 | RA 235410 - arquitetura, Gateway, infraestrutura Docker, training-service, base de IA, documentação|
| Leticia Correa | RF01 + RNF04 | RA 234869 — cadastro/consulta e independência dos serviços de IA |
| João Pedro | RF02 + RNF01 | RA 235137 — classificação por ML e teste de desempenho (resultado k6 pendente) |
| Lucas Carvalho | RNF03 + RNF04 | RA 180352 — Segurança e Separação da IA |

**RF03 (RAG), RF04 (agentes) e RNF03 (segurança e autorização):** implementação documentada nas seções e serviços correspondentes, sem identificação individual de autoria neste README. A ausência de autoria identificada não substitui a necessidade de cada integrante explicar a contribuição que efetivamente realizou na apresentação.

Fluxo de trabalho: cada integrante em uma *branch* (`feature/<requisito>`), *pull request* e aprovação do tech lead para `main`. Detalhes em [`docs/GUIA_DO_GRUPO.md`](docs/GUIA_DO_GRUPO.md).

### Onde o Spring AI é usado

| Serviço | Abstrações do Spring AI | Papel |
|---------|-------------------------|-------|
| `rag-service` (RF03) | `VectorStore` (pgvector), `EmbeddingModel`, `Document`, `ChatClient` | Ingestão dos documentos, busca por similaridade e geração da justificativa |
| `agent-service` (RF04) | `ChatClient`, `@Tool` / `@ToolParam` (tool calling) | O LLM escolhe as ferramentas; o `ToolGuard` decide se podem rodar |

Decisão de execução: [ADR-003](docs/adr/ADR-003-spring-ai-local-e-openai.md).

### Arquitetura do `agent-service` (RNF03)

`domain` + `application` (sem Spring): `Escopo`, `ToolGuard`, `FerramentasAgente`, `PiiMasker`, `PlanejadorLocal`. Adaptadores: REST (`AgenteController`, `RestServicosExternos`), JPA (autorizações e auditoria) e Spring AI (`AgentTools`, `LlmAgente`). Controles: (1) **autorização por escopo** concedida pelo usuário; (2) **ações exigem confirmação** a cada uso; (3) a identidade vem do contexto da sessão — o LLM **não** recebe nem informa o id do usuário; (4) o agente só vê o `/resumo` do colaborador (sem e-mail/CPF); (5) **mascaramento de PII** na saída; (6) **auditoria** de toda tentativa, inclusive as negadas.

## 9. Limitações

- **Segurança (RNF03):** a identidade do usuário é **simulada** pelo cabeçalho `X-User-Id` (escolhido no front); não há login nem JWT. Em produção, o gateway validaria um JWT e injetaria esse cabeçalho. Qualquer cliente que fale direto com o agente poderia forjá-lo.
- **Embeddings locais:** no perfil `local` a recuperação do RAG é **lexical** (hashing de palavras), não semântica — não entende sinônimos. O perfil `openai` usa embeddings reais.
- **Agente local:** sem LLM, um planejador por regras interpreta a mensagem; é previsível, mas limitado a frases com as palavras-chave previstas.
- **Perfis de IA não testados com provedor real** na entrega (exigem chave de API).
- **RNF01:** o resultado do teste de carga depende da máquina; um único *worker* de inferência — para mais carga, escalar réplicas atrás do gateway.
- **Auditoria/autorizações** sem expiração nem retenção definida.
- **Dados sintéticos:** o modelo é treinado com dados gerados; o foco é o fluxo assíncrono, não a qualidade do modelo.
- **Idempotência em memória:** o `ml-service` guarda os IDs já vistos em memória; após reiniciar, uma duplicata antiga poderia retreinar (inofensivo, mas desperdiça CPU). O ideal é persistir em Redis/banco.
- **Entrega *at-least-once*:** o reenvio pode duplicar mensagens; a idempotência mitiga. Um *outbox* transacional completo (com Debezium) seria mais robusto.
- **Esquema do banco:** `ddl-auto=update` por simplicidade; em produção usar Flyway/Liquibase.
- **Polling** em vez de SSE/WebSocket; **um único nó** de RabbitMQ e PostgreSQL (sem alta disponibilidade); sem observabilidade (Prometheus/Grafana).

## 10. Considerações finais

A arquitetura híbrida atende ao cenário com baixo custo operacional: o negócio permanece simples, a IA evolui e escala de forma independente, e a mensageria garante que o treinamento de modelos nunca seja recusado por indisponibilidade do ML. Todos os requisitos têm código. Os próximos passos são autenticação real (JWT) no gateway, embeddings semânticos por padrão, escala horizontal da classificação com *circuit breaker* e observabilidade (Prometheus/Grafana).
