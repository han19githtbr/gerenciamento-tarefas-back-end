# 📋 Gerenciamento de Tarefas — Arquitetura de Microserviços

Sistema full-stack de gerenciamento de tarefas evoluído de um **monolito modular Spring Boot** para uma **arquitetura distribuída baseada em microserviços**, com **API Gateway centralizado**, **bancos PostgreSQL isolados por domínio**, **comunicação síncrona resiliente (OpenFeign + Resilience4j Circuit Breaker)**, **mensageria assíncrona via RabbitMQ**, **autenticação Google OAuth2 / JWT**, **IA contextual com Anthropic Claude** e **front-end Angular 13 (PWA)**.

---

## 🗂️ Índice

1. [Visão Geral da Arquitetura de Microserviços](#-visão-geral-da-arquitetura-de-microserviços)
2. [O que foi Evoluído (Monolito → Microserviços)](#-o-que-foi-evoluído-monolito--microserviços)
3. [Como Cada Microserviço Funciona](#-como-cada-microserviço-funciona)
4. [Comunicação Entre Serviços (Síncrona e Assíncrona)](#-comunicação-entre-serviços-síncrona-e-assíncrona)
5. [Segurança, Autenticação e Observabilidade](#-segurança-autenticação-e-observabilidade)
6. [Monolito vs Microserviços: Desempenho e Funcionamento](#-monolito-vs-microserviços-desempenho-e-funcionamento)
7. [Funcionalidades do Sistema](#-funcionalidades-do-sistema)
8. [Endpoints da API REST (via API Gateway)](#-endpoints-da-api-rest-via-api-gateway)
9. [Integração com Inteligência Artificial (Anthropic Claude)](#-integração-com-inteligência-artificial-anthropic-claude)
10. [Lembrete D-1 por IA + Web Push (PWA)](#-lembrete-d-1-por-ia--web-push-pwa)
11. [Tecnologias e Bibliotecas](#-tecnologias-e-bibliotecas)
12. [Variáveis de Ambiente](#-variáveis-de-ambiente)
13. [Deploy em produção (Render, Neon e CloudAMQP)](#deploy-em-produção-render-neon-e-cloudamqp)
14. [Como Executar o Projeto (Maven, Docker Compose e Kubernetes)](#-como-executar-o-projeto-maven-docker-compose-e-kubernetes)
15. [Estrutura do Mono-repo](#-estrutura-do-mono-repo)

---

## 🌐 Visão Geral da Arquitetura de Microserviços

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                         FRONT-END (Angular 13 SPA / PWA)                     │
│                               Porta padrão: 4200                             │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ HTTPS / REST (Bearer JWT Google)
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                         ms-gateway (Porta 8080)                              │
│  Spring Cloud Gateway (WebFlux/Netty)                                        │
│  • Validação JWT Google OAuth2 + extração de roles (ROLE_ADMIN / ROLE_USER)  │
│  • Injeção confiável de X-User-Email, X-User-Roles e X-Correlation-Id        │
│  • Rate Limiting reativo com Bucket4j (/ia/** e */mensagem/ia)               │
│  • CORS centralizado + BFF Agregador (GET /admin/dashboard via WebClient)    │
└───┬────────────────────┬────────────────────┬────────────────────┬───────────┘
    │ /tarefas/**        │ /pessoas/**        │ /departamentos/**  │ /notificacoes/**
    │ /ia/**             │ /usuario/          │                    │ /usuario/notificacao/**
    │ /admin/tarefa*/**  │   minhas-tarefas   │                    │ /usuario/tarefa/*/notificar-conclusao
    ▼                    ▼                    ▼                    ▼
┌──────────────┐  ┌──────────────┐     ┌──────────────┐     ┌──────────────────┐
│  ms-tarefas  │  │  ms-usuario  │     │ ms-departa-  │     │  ms-notificacao  │
│  Porta: 8081 │  │  Porta: 8082 │     │ mento: 8083  │     │  Porta: 8084     │
│              │  │              │     │              │     │                  │
│ • Tarefas    │  │ • Pessoas    │     │ • Deptos     │     │ • Notificações   │
│ • Alocações  │  │ • Perfil     │     │ • Cache      │     │   in-app         │
│ • Mensagens  │  │ • Delegação  │     │   Caffeine   │     │ • E-mails SMTP   │
│ • IA Claude  │  │   de tarefas │     │ • Contagens  │     │ • Aprovação      │
│ • Scheduler  │  │              │     │              │     │   de conclusão   │
└──────┬───────┘  └──────┬───────┘     └──────┬───────┘     └────────▲─────────┘
       │                 │                    │                      │
       ▼                 ▼                    ▼                      │
┌──────────────┐  ┌──────────────┐     ┌──────────────┐     ┌────────┴─────────┐
│  db_tarefas  │  │  db_usuario  │     │ db_departa-  │     │  db_notificacao  │
│ (PostgreSQL) │  │ (PostgreSQL) │     │ mento (PG)   │     │   (PostgreSQL)   │
└──────────────┘  └──────────────┘     └──────────────┘     └────────▲─────────┘
       │                 │                    │                      │
       └─────────────────┴────────────────────┴──────────────────────┘
                                       │
                         ┌─────────────▼──────────────┐
                         │ RabbitMQ local / AMQP cloud│
                         │  Exchange: tarefas.exchange│
                         │  DLX: tarefas.dlx          │
                         └────────────────────────────┘
```

| Módulo | Papel | Porta padrão | Banco de Dados |
|---|---|---|---|
| **`ms-gateway`** | API Gateway reativo, OAuth2 JWT, CORS, Rate Limit IA, BFF `/admin/dashboard` | `8080` (ou `${PORT}`) | — |
| **`ms-tarefas`** | Core de tarefas, multi-alocação, mensagens, scheduler e IA Claude | `8081` | `db_tarefas` |
| **`ms-usuario`** | Cadastro de colaboradores (`Pessoa`) e `/usuario/minhas-tarefas` | `8082` | `db_usuario` |
| **`ms-departamento`** | Gestão de departamentos e cache Caffeine | `8083` | `db_departamento` |
| **`ms-notificacao`** | Notificações in-app, respostas de prazo, envio de e-mails SMTP e DLQ | `8084` | `db_notificacao` |
| **`ms-common`** | Biblioteca interna compartilhada (eventos, segurança via gateway, MDC, exceções) | — (JAR lib) | — |

---

## 🔄 O que foi Evoluído (Monolito → Microserviços)

Seguindo o plano definido em [microservicos.md](microservicos.md), a aplicação original em processo único (`src/` único + banco `desafio`) foi decomposta em um **mono-repo Maven multi-módulo**:

1. **Extração do API Gateway (`ms-gateway`)**:
   - Substituiu a validação distribuída/monolítica por um ponto único de entrada baseado em **Spring Cloud Gateway** (WebFlux/Netty).
   - Validação de JWT do Google OAuth2 movida para a borda (`GatewaySecurityConfig`), propagando `X-User-Email`, `X-User-Roles` e `X-Correlation-Id` (e removendo headers forjados pelo cliente antes do roteamento).
   - Rate limiting de IA com **Bucket4j** movido para `ReactiveIaRateLimitWebFilter` na entrada do gateway.
   - Implementação do padrão **BFF (Backend for Frontend)** em `DashboardAggregationController` (`GET /admin/dashboard`), agregando contagens de `ms-usuario`, `ms-departamento` e `ms-tarefas` em paralelo via `WebClient` + `Mono.zip` com timeout e fallback resiliente.

2. **Isolamento de Bancos de Dados (Database-per-Service)**:
   - Cada microserviço de domínio possui seu próprio banco PostgreSQL (`db_tarefas`, `db_usuario`, `db_departamento`, `db_notificacao`) e suas próprias migrações **Flyway** (`db/migration/V1__schema_*.sql`).
   - Foram removidas todas as chaves estrangeiras e `@ManyToOne`/`@OneToMany` entre entidades de domínios distintos.

3. **Substituição de Chamadas em Memória por HTTP + Circuit Breaker e Eventos**:
   - Consultas síncronas entre serviços passaram a usar **OpenFeign** (`/internal/**`) protegido por **Resilience4j Circuit Breaker** com classes de fallback.
   - Ações assíncronas e notificações deixaram de acoplar `TarefaService` a `NotificacaoRepository`: eventos de domínio são publicados no **RabbitMQ** (`tarefas.exchange`) e consumidos de forma independente pelo `ms-notificacao`.
   - **Consistência eventual (Eventual Consistency)**: `Pessoa` e `Tarefa` armazenam campos denormalizados (`departamentoTitulo`, `pessoaNome`, `pessoaEmail`) para evitar chamadas síncronas em toda listagem; atualizações em `ms-departamento` e `ms-usuario` publicam `DepartamentoAtualizadoEvent` e `PessoaAtualizadaEvent` para atualizar os registros locais via RabbitMQ.

4. **Infraestrutura Containerizada e CI Independente**:
   - `Dockerfile` multi-stage (`maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre`) dedicado para cada um dos 5 serviços executáveis. O `ENTRYPOINT` de cada imagem usa flags de JVM voltadas a ambientes com pouca memória/CPU (ver [Ajustes de JVM para o plano Free](#ajustes-de-jvm-para-o-plano-free-do-render)).
   - `docker-compose.yml` na raiz orquestrando RabbitMQ, os 4 bancos PostgreSQL e os 5 microserviços.
   - Manifesto Kubernetes de exemplo em `infra/k8s/ms-tarefas-deployment.yaml` com réplicas, limits de memória/CPU e `readinessProbe`.
   - Blueprint do Render em `render.yaml`, com um gateway e quatro microserviços; em produção, os bancos são externos (Neon) e o broker AMQP é CloudAMQP.

---

## 🧩 Como Cada Microserviço Funciona

### 1. `ms-gateway` (Porta `8080`)
- **Roteamento (`application.yml`):** encaminha cada prefixo para o microserviço dono do domínio (`/departamentos/**` → `ms-departamento`, `/pessoas/**` e `/usuario/minhas-tarefas` → `ms-usuario`, `/notificacoes/**`, `/usuario/notificacao/**` e `/usuario/tarefa/*/notificar-conclusao` → `ms-notificacao`, `/tarefas/**`, `/ia/**`, `/admin/**` e demais rotas `/usuario/**` → `ms-tarefas`).
- **Segurança (`GatewaySecurityConfig`):** valida o token Bearer emitido pelo Google via `jwk-set-uri`, verifica `admin.email` para atribuir `ROLE_ADMIN` + `ROLE_USER` (ou apenas `ROLE_USER`), e bloqueia `/admin/**` para quem não é admin.
- **Propagação segura (`UserHeaderPropagationGlobalFilter`):** limpa quaisquer headers `X-User-Email` ou `X-User-Roles` vindos da internet e injeta os valores autenticados extraídos do `SecurityContext`, além de garantir `X-Correlation-Id`.
- **Rate Limit (`ReactiveIaRateLimitWebFilter`):** limita chamadas a `/ia/**` e `*/mensagem/ia` via Bucket4j (Token Bucket, padrão `20 req/min`), retornando HTTP `429`.
- **BFF Dashboard (`DashboardAggregationController`):** em `GET /admin/dashboard`, dispara 3 chamadas paralelas não bloqueantes (`WebClient`) para `ms-usuario`, `ms-departamento` e `ms-tarefas`, combinando o resultado com `Mono.zip`. Se um serviço falhar ou exceder 4s, retorna `0` apenas para a métrica afetada em vez de quebrar todo o painel.

### 2. `ms-departamento` (Porta `8083` — Banco `db_departamento`)
- Gerencia o CRUD e a ordenação drag-and-drop da entidade `Departamento`.
- Mantém **cache Caffeine** (`departamentos` e `departamentosComQuantidade`, TTL 5 min, máx. 500 itens) invalidado automaticamente em criações, edições, remoções e reordenações.
- Em `GET /departamentos`, consulta via **OpenFeign** (`UsuarioClient` e `TarefaClient`) as contagens agrupadas por departamento, usando **Resilience4j Circuit Breaker** com fallback para `0` caso algum serviço esteja fora.
- Quando um departamento é renomeado (`PUT /departamentos/alterarDepartamento/{titulo}`), publica `DepartamentoAtualizadoEvent` no RabbitMQ.

### 3. `ms-usuario` (Porta `8082` — Banco `db_usuario`)
- Gerencia a entidade `Pessoa` (`nome`, `email`, `id_departamento`, `departamento_titulo` denormalizado, `ordem_apresentacao`).
- Ao cadastrar ou editar uma pessoa, valida a existência do departamento via `DepartamentoClient` (`ms-departamento`).
- Em `GET /pessoas/getAllPessoa` e `GET /pessoas/gastos`, consulta `TarefaClient` (`ms-tarefas`) para obter o total/média de horas gastas sem acoplar bancos.
- Expõe `GET /usuario/minhas-tarefas`: identifica a `Pessoa` pelo e-mail autenticado e delega a busca das tarefas alocadas para `ms-tarefas`.
- Publica `PessoaAtualizadaEvent` ao alterar dados da pessoa e consome `DepartamentoAtualizadoEvent` (`UsuarioEventListener`) para manter `departamento_titulo` sincronizado.

### 4. `ms-tarefas` (Porta `8081` — Banco `db_tarefas`)
- Gerencia `Tarefa`, `TarefaAlocacao` e `Mensagem`, mantendo dados denormalizados do departamento e dos colaboradores alocados.
- **Endpoints administrativos e do colaborador:** paginação (`GET /tarefas/paginadas`), multi-alocação/desalocação, início/finalização, mensagens diretas ao admin, prorrogação, edição e encerramento forçado.
- **Inteligência Artificial (`AiController` + `AnthropicService`):** gera descrições (`POST /ia/gerar-descricao`), sugere prazos com complexidade (`POST /ia/sugerir-prazo`) e responde dúvidas contextuais (`POST /usuario/tarefa/{id}/mensagem/ia`) com histórico de mensagens e equipe alocada, usando **Resilience4j Retry** e métricas Micrometer (`ia.requests.total` / `ia.requests.fallback`).
- **Scheduler e Eventos (`LembreteTarefaScheduler`):** a cada 2h publica `LembreteTarefaEvent` (D-1) e a cada 1h publica `TarefaVencidaEvent` no RabbitMQ, além de publicar `TarefaCriadaEvent`, `UsuarioAlocadoEvent` e `NotificacaoSolicitadaEvent`. O lembrete D-1 é enviado **uma única vez por prazo** (coluna `tarefa.lembrete_d1_prazo`, migration `V3`) e traz um texto curto **gerado pela IA** (`AnthropicService.gerarMensagemLembrete`, com fallback para texto padrão). Veja [Lembrete D-1 por IA + Web Push](#-lembrete-d-1-por-ia--web-push-pwa).
- Consome `PessoaAtualizadaEvent` e `DepartamentoAtualizadoEvent` (`TarefasEventListener`) para manter consistência eventual.

### 5. `ms-notificacao` (Porta `8084` — Banco `db_notificacao`)
- Gerencia a tabela `notificacao` (`destinatario_email`, `tarefa_id`, `mensagem`, `lida`, `tipo`, `data_criacao`).
- **Consumidor RabbitMQ (`NotificacaoEventListener`):** escuta as filas `notificacao.tarefa-criada`, `notificacao.usuario-alocado`, `notificacao.lembrete-tarefa`, `notificacao.tarefa-vencida` e `notificacao.solicitada` (com **Dead Letter Exchange** `tarefas.dlx` → fila `notificacao.dlq`).
- **Web Push (`WebPushService` + `PushController`):** guarda as inscrições dos aparelhos/PWAs por usuário (tabela `push_subscription`, migration `V3`) e envia push VAPID a cada nova notificação, com o total de não lidas no payload (`badge`). Inscrições expiradas (HTTP `404`/`410`) são removidas automaticamente. Sem as chaves `VAPID_*` o recurso fica desativado, sem afetar o restante.
- **Envio de E-mails (`EmailService`):** envia e-mails via SMTP (`JavaMailSender`) quando `MAIL_USERNAME`/`MAIL_PASSWORD` estão configurados; caso contrário, registra apenas em log sem interromper a aplicação.
- **Fluxos interativos:**
  - `POST /usuario/notificacao/{notifId}/responder-vencimento`: marca a notificação de prazo vencido como lida e alerta o administrador com a opção escolhida (`A` ou `B`).
  - `POST /usuario/tarefa/{tarefaId}/notificar-conclusao`: valida o estado da tarefa em `ms-tarefas` via Feign e cria notificação `CONCLUSAO_PENDENTE` para o admin.
  - `PUT /notificacoes/aprovar-conclusao/{id}`: marca a solicitação como lida e chama `PUT /internal/tarefas/{id}/finalizar` em `ms-tarefas` via Feign.

### 6. `ms-common` (Biblioteca Compartilhada)
- **Contratos RabbitMQ (`com.desafio.common.events`):** `RabbitConstants` e os 7 DTOs de eventos.
- **Segurança (`GatewayAuthHeaderFilter`, `MicroserviceSecurityConfig`):** nos microserviços Servlet atrás do Gateway, lê `X-User-Email` e `X-User-Roles` para montar o `SecurityContext` sem precisar revalidar o JWT do Google a cada salto interno.
- **Web & Config (`CorrelationIdFilter`, `GlobalExceptionHandler`, `SwaggerConfig`, `DatabaseUrlEnvironmentPostProcessor`):** auto-configurados via `META-INF/spring.factories` para padronizar logs com `correlationId`, respostas de erro (`400`/`403`/`404`/`409`/`500`), OpenAPI 3 e normalização de URLs `postgres://` do Render/Heroku.

---

## 🔀 Comunicação Entre Serviços (Síncrona e Assíncrona)

| Origem | Destino | Tipo | Mecanismo | Finalidade |
|---|---|---|---|---|
| `ms-gateway` | `ms-usuario`, `ms-departamento`, `ms-tarefas` | Síncrona (paralela) | `WebClient` + `Mono.zip` | Agregação do `/admin/dashboard` |
| `ms-departamento` | `ms-usuario`, `ms-tarefas` | Síncrona | OpenFeign + Circuit Breaker | Contagem de pessoas/tarefas por departamento |
| `ms-usuario` | `ms-departamento` | Síncrona | OpenFeign + Circuit Breaker | Validação de departamento ao salvar/editar pessoa |
| `ms-usuario` | `ms-tarefas` | Síncrona | OpenFeign + Circuit Breaker | `/usuario/minhas-tarefas` e cálculo de horas |
| `ms-tarefas` | `ms-departamento`, `ms-usuario` | Síncrona | OpenFeign + Circuit Breaker | Validação de departamento e alocação de colaboradores |
| `ms-notificacao` | `ms-tarefas` | Síncrona | OpenFeign + Circuit Breaker | Consultar tarefa e finalizar tarefa ao aprovar conclusão |
| `ms-tarefas` | `ms-notificacao` | Assíncrona | RabbitMQ (`tarefas.exchange`) | `TarefaCriada`, `UsuarioAlocado`, `LembreteTarefa`, `TarefaVencida`, `NotificacaoSolicitada` |
| `ms-departamento` | `ms-usuario`, `ms-tarefas` | Assíncrona | RabbitMQ (`departamento.atualizado`) | Sincronização de `departamentoTitulo` denormalizado |
| `ms-usuario` | `ms-tarefas` | Assíncrona | RabbitMQ (`pessoa.atualizada`) | Sincronização de `pessoaNome` e `pessoaEmail` denormalizados |

---

## 🛡️ Segurança, Autenticação e Observabilidade

1. **Autenticação na Borda (Edge Auth):** apenas o `ms-gateway` valida a assinatura RS256 do token Google OAuth2 contra a JWK URI pública do Google.
2. **Identidade Propagada:** após validar o JWT, o Gateway descarta cabeçalhos `X-User-Email`/`X-User-Roles` externos e injeta valores assinados internamente. Os microserviços aplicam `@PreAuthorize("hasRole('ADMIN')")` normalmente usando esses cabeçalhos.
3. **Rastreabilidade Distribuída (`X-Correlation-Id`):** cada requisição recebe um UUID único (ou preserva o enviado pelo cliente) no `ms-gateway` e o propaga pelo `CorrelationIdFilter` (SLF4J MDC) em todos os serviços.
4. **Actuator & OpenAPI 3:** cada serviço expõe `/health`, `/actuator/health`, `/actuator/metrics`, `/v3/api-docs` e `/swagger-ui.html`.

---

## ⚖️ Monolito vs Microserviços: Desempenho e Funcionamento

| Dimensão | Arquitetura Monolito (Anterior) | Arquitetura Microserviços (Atual) |
|---|---|---|
| **Comunicação interna e Latência** | Chamadas de método Java na mesma JVM (nanossegundos/microssegundos). Sem serialização JSON entre camadas. | Chamadas de rede HTTP/REST (OpenFeign/WebClient) entre serviços + serialização/deserialização JSON (milissegundos por salto). Em contrapartida, operações pesadas de notificação/e-mail foram movidas para **filas assíncronas (RabbitMQ)**, reduzindo o tempo de resposta percebido pelo usuário na criação/prorrogação de tarefas. |
| **Consumo de Memória e Startup** | Uma única JVM (~200–350 MB RAM em runtime) e um único pool HikariCP; startup único (~15–25s). | 5 JVMs independentes + RabbitMQ + 4 instâncias/bancos PostgreSQL. Maior consumo total de RAM/CPU em ambiente completo, porém cada serviço é mais leve individualmente e pode ter limites específicos (`256Mi–512Mi` por pod no K8s). |
| **Escalabilidade e Throughput** | Escala apenas verticalmente ou replicando toda a aplicação junta (mesmo que apenas `Tarefas` ou `IA` esteja sob carga). | **Escala granular:** é possível rodar 3 réplicas apenas de `ms-tarefas` (conforme `infra/k8s/ms-tarefas-deployment.yaml`) mantendo 1 réplica de `ms-departamento`. |
| **Consultas entre Domínios** | `JOIN` SQL direto em um único banco PostgreSQL e `COUNT` único em `/admin/dashboard`. | Sem `JOIN` entre bancos: utiliza **denormalização com consistência eventual** (para leituras rápidas em `Tarefa` e `Pessoa` sem N+1 de rede) e **agregação paralela no BFF** (`WebClient` + `Mono.zip`) em `/admin/dashboard`. |
| **Resiliência e Isolamento de Falhas** | Um travamento de SMTP, vazamento de memória na IA ou pico de scheduler pode degradar todo o processo JVM. | **Isolamento de falhas:** se `ms-notificacao` ou o servidor SMTP cair, os eventos ficam retidos nas filas duráveis do RabbitMQ (com DLQ) e `ms-tarefas`/`ms-usuario`/`ms-departamento` continuam respondendo normalmente. Circuit Breakers garantem degradação graciosa em chamadas síncronas. |
| **Transações e Consistência** | Transação ACID local única (`@Transactional`) cobrindo tarefa + alocação + notificação. | ACID local por banco + **Consistência Eventual** entre serviços via eventos de domínio no RabbitMQ. |
| **Deploy e Manutenção** | Deploy único (`desafio.jar`). Qualquer alteração exige rebuild e restart completo. | Build, testes e deploy independentes por serviço (`.jar` e `Dockerfile` próprios), permitindo evolução e versionamento autônomos. |

---

## ✅ Funcionalidades do Sistema

Todas as funcionalidades originais foram preservadas e distribuídas entre os microserviços:

- **Departamentos (`ms-departamento`):** CRUD completo, reordenação drag-and-drop, cache Caffeine e contagem agregada de pessoas/tarefas.
- **Pessoas (`ms-usuario`):** CRUD completo, vínculo com departamento, busca de horas por período, filtro por departamento, reordenação drag-and-drop e visão `/usuario/minhas-tarefas`.
- **Tarefas (`ms-tarefas`):** CRUD completo, paginação e ordenação (`GET /tarefas/paginadas`), multi-alocação/desalocação com validação de mesmo departamento e bloqueio de tarefa vencida/finalizada, mensagens entre colaborador e admin, scheduler automático D-1 / vencidas e assistente de IA Claude.
- **Notificações (`ms-notificacao`):** notificações em tempo real (in-app), envio de e-mail SMTP via eventos RabbitMQ, resposta de prazo vencido (`A`/`B`), solicitação e aprovação de conclusão antecipada.
- **Alertas de vencimento com IA + PWA:** um dia antes do prazo, a IA gera o aviso, que chega por notificação in-app, e-mail e **push no Android** (com o app fechado), com contador de não lidas no ícone do app instalado.

---

## 📡 Endpoints da API REST (via API Gateway)

Todas as rotas externas continuam unificadas pelo API Gateway (`http://localhost:8080`, ou `PORT=8090` para compatibilidade imediata com `environment.ts` do Angular):

### Departamentos (`/departamentos` → `ms-departamento`)
- `POST /departamentos/salvarDepartamento`
- `GET /departamentos`
- `GET /departamentos/getAllDepartamento`
- `PUT /departamentos/alterarDepartamento/{titulo}`
- `PUT /departamentos/salvarDepartamentoOrder`
- `DELETE /departamentos/removerDepartamento/{id}`

### Pessoas (`/pessoas` → `ms-usuario`)
- `POST /pessoas/salvarPessoa`
- `GET /pessoas/getAllPessoa`
- `GET /pessoas/gastos`
- `GET /pessoas/getPessoasDepartamentos/{departamentoId}`
- `PUT /pessoas/alterarPessoa/{nome}`
- `PUT /pessoas/salvarPessoaOrder`
- `DELETE /pessoas/removerPessoa/{id}`

### Tarefas (`/tarefas` → `ms-tarefas`)
- `POST /tarefas/salvarTarefa`
- `GET /tarefas/getAllTarefa`
- `GET /tarefas/paginadas`
- `GET /tarefas/pendentes`
- `GET /tarefas/emAndamento`
- `GET /tarefas/contagemEmAndamento`
- `GET /tarefas/vencidas`
- `GET /tarefas/vencidas/count`
- `PUT /tarefas/alocar/{tarefaId}/{pessoaId}`
- `PUT /tarefas/finalizar/{tarefaId}`
- `PUT /tarefas/alterarTarefa/{titulo}`
- `PUT /tarefas/salvarTarefaOrder`
- `DELETE /tarefas/removerTarefa/{id}`
- `DELETE /tarefas/desalocar/{tarefaId}/{pessoaId}`

### Admin (`/admin` → BFF `ms-gateway` + `ms-tarefas`)
- `GET /admin/dashboard` *(agregado no `ms-gateway`)*
- `GET /admin/mensagens/pendentes` *(`ms-tarefas`)*
- `GET /admin/tarefas/vencidas` *(`ms-tarefas`)*
- `PUT /admin/mensagem/{mensagemId}/responder` *(`ms-tarefas`)*
- `PUT /admin/tarefa/{tarefaId}/prorrogar` *(`ms-tarefas`)*
- `PUT /admin/tarefa/{tarefaId}/editar` *(`ms-tarefas`)*
- `PUT /admin/tarefa/{tarefaId}/encerrar` *(`ms-tarefas`)*
- `DELETE /admin/mensagem/{mensagemId}` *(`ms-tarefas`)*

### Usuário (`/usuario` → `ms-usuario`, `ms-tarefas`, `ms-notificacao`)
- `GET /usuario/minhas-tarefas` *(`ms-usuario`)*
- `POST /usuario/tarefa/{id}/mensagem` *(`ms-tarefas`)*
- `POST /usuario/tarefa/{id}/mensagem/ia` *(`ms-tarefas`)*
- `PUT /usuario/iniciar-tarefa/{tarefaId}` *(`ms-tarefas`)*
- `DELETE /usuario/mensagem/{msgId}` *(`ms-tarefas`)*
- `POST /usuario/notificacao/{notifId}/responder-vencimento` *(`ms-notificacao`)*
- `POST /usuario/tarefa/{tarefaId}/notificar-conclusao` *(`ms-notificacao`)*

### Notificações (`/notificacoes` → `ms-notificacao`)
- `GET /notificacoes/pendentes`
- `GET /notificacoes/conclusao-pendentes`
- `PUT /notificacoes/ler/{id}`
- `PUT /notificacoes/aprovar-conclusao/{id}`
- `GET /notificacoes/push/public-key` — chave pública VAPID e flag `enabled`
- `POST /notificacoes/push/subscribe` — registra o aparelho do usuário logado (`{ endpoint, keys: { p256dh, auth } }`)
- `POST /notificacoes/push/unsubscribe` — remove o aparelho (`{ endpoint }`)

### Inteligência Artificial (`/ia` → `ms-tarefas`)
- `POST /ia/gerar-descricao`
- `POST /ia/sugerir-prazo`
- `POST /ia/responder-mensagem`

### Saúde e Documentação (por serviço)
- `GET /`, `GET /health`, `GET /actuator/health`, `GET /actuator/metrics`
- `GET /swagger-ui.html`, `GET /v3/api-docs` (nos microserviços Servlet)

---

## 🤖 Integração com Inteligência Artificial (Anthropic Claude)

A integração com a API da Anthropic (`claude-sonnet-5`) reside no `ms-tarefas` (`AiController` + `AnthropicService`), preservando:
1. **Assistente de mensagens contextual (`POST /usuario/tarefa/{id}/mensagem/ia`):** inclui título, descrição, prazo, departamento, status, histórico das últimas 5 trocas e equipe alocada.
2. **Sugestão de prazo com complexidade (`POST /ia/sugerir-prazo`):** retorna `diasSugeridos`, `prazoSugerido`, `complexidade` e `justificativa` em JSON estruturado com `ObjectMapper` e fallback.
3. **Geração automática de descrição (`POST /ia/gerar-descricao`):** gera descrição contextualizada pelo departamento com flag `gerado: true/false`.
4. **Alerta de vencimento (D-1):** o `LembreteTarefaScheduler` pede ao `AnthropicService.gerarMensagemLembrete` um aviso de 1–2 frases (até ~220 caracteres) com dica prática do que priorizar; sem chave de API ou em falha, usa o texto padrão `⏰ Lembrete: a tarefa "..." vence amanhã!`.
5. **Proteções:** rate limiting com Bucket4j no `ms-gateway` (`RATE_LIMIT_IA_RPM`), retentativas Resilience4j `Retry` no `AnthropicService` e métricas Micrometer (`ia.requests.total` e `ia.requests.fallback`).

---

## ⏰ Lembrete D-1 por IA + Web Push (PWA)

Fluxo ponta a ponta de "falta 1 dia para a tarefa vencer":

```
ms-tarefas                         RabbitMQ                    ms-notificacao                    Android (PWA)
LembreteTarefaScheduler  ──►  tarefas.exchange  ──►  NotificacaoEventListener  ──►  Notificacao (LEMBRETE_PRAZO)
 (a cada 2h, D-1, 1x/prazo)    tarefa.lembrete         ├─► EmailService (SMTP)
 + texto gerado pela IA                                └─► WebPushService ──► Push service ──► service worker
                                                                                     (notificação + número no ícone)
```

1. **Detecção (`ms-tarefas`):** `findTarefasParaLembrete` busca tarefas não finalizadas com `prazo = amanhã` cujo `lembrete_d1_prazo` seja nulo ou diferente do prazo atual. Se o prazo for prorrogado, a tarefa volta a ser lembrada.
2. **Texto (IA):** uma mensagem por tarefa via `AnthropicService.gerarMensagemLembrete`, reaproveitada para todos os colaboradores alocados (cai no responsável único legado quando não há alocações).
3. **Evento:** `LembreteTarefaEvent` (`ms-common`) agora carrega o campo opcional `mensagem`; eventos antigos sem o campo continuam funcionando.
4. **Notificação (`ms-notificacao`):** grava `Notificacao` com `tipo = LEMBRETE_PRAZO` (texto limitado a 255 caracteres), envia e-mail e chama `WebPushService.notificar`.
5. **Push:** envia para cada aparelho inscrito do e-mail do usuário. O payload é `{ title, body, badge, tipo, tarefaId, url }`; `badge` é o total de notificações não lidas.
6. **Front-end (PWA):** o service worker mostra a notificação e atualiza o contador do ícone (Badging API). Veja o README do front-end.

### Configuração do Web Push

1. Gere o par de chaves VAPID (uma vez): `npx web-push generate-vapid-keys`
2. Defina no serviço `ms-notificacao` (Render ou `docker-compose`):

| Variável | Descrição |
|---|---|
| `VAPID_PUBLIC_KEY` | Chave pública (também entregue ao navegador em `GET /notificacoes/push/public-key`) |
| `VAPID_PRIVATE_KEY` | Chave privada — **segredo**, nunca commitar |
| `VAPID_SUBJECT` | Opcional. Contato no formato `mailto:voce@dominio.com` (padrão: `mailto:$ADMIN_EMAIL`) |

3. Para a IA gerar o texto, `ANTHROPIC_API_KEY` deve estar definida no `ms-tarefas`.
4. Não troque as chaves VAPID depois que os usuários ativaram os alertas: as inscrições existentes deixam de funcionar e cada aparelho precisa tocar em "Ativar alertas" de novo.

### Migrations novas

- `ms-tarefas/V3__lembrete_d1_tarefa.sql`: coluna `tarefa.lembrete_d1_prazo`.
- `ms-notificacao/V3__push_subscription.sql`: tabela `push_subscription` (índice único por `md5(endpoint)`).

### Testes

- `LembreteTarefaSchedulerTest` (`ms-tarefas`): publica um evento por colaborador com a mensagem da IA, grava o prazo lembrado e não faz nada sem RabbitMQ.
- `NotificacaoEventListenerTest` (`ms-notificacao`): lembrete padrão e lembrete com mensagem da IA (`LEMBRETE_PRAZO`).

---

## ⚙️ Tecnologias e Bibliotecas

| Camada / Função | Tecnologia / Biblioteca |
|---|---|
| **Linguagem e Build** | Java 11 (compatível com 11/17), Maven Multi-Módulo (`3.9+`) |
| **Framework Base** | Spring Boot `2.5.4`, Spring Cloud `2020.0.3` |
| **API Gateway** | Spring Cloud Gateway (WebFlux / Netty) + Bucket4j `8.1.1` |
| **Comunicação Síncrona** | Spring Cloud OpenFeign + Spring Cloud CircuitBreaker Resilience4j |
| **Comunicação Assíncrona** | RabbitMQ local / LavinMQ CloudAMQP em produção + `spring-boot-starter-amqp` (Jackson JSON + DLX/DLQ) |
| **Segurança** | Spring Security + OAuth2 Resource Server (Google JWK) no Gateway + propagação de headers via `ms-common` |
| **Banco de Dados e Migrações** | PostgreSQL local (4 bancos isolados) / PostgreSQL gerenciado no Neon + Flyway Core + H2 (testes) |
| **Cache, Docs e Observabilidade** | Caffeine, SpringDoc OpenAPI `1.7.0`, Actuator/Micrometer, SLF4J MDC (`X-Correlation-Id`) |
| **Web Push** | `nl.martijndwars:web-push` `5.1.1` + BouncyCastle `1.70` (VAPID), Badging API / Service Worker no PWA |
| **E-mail e IA** | `spring-boot-starter-mail` (SMTP), `java.net.http.HttpClient` + Resilience4j Retry `1.7.1` |
| **Testes e Cobertura** | JUnit 5, Mockito, `MockMvc`, `WebTestClient`, Spring Security Test, JaCoCo `0.8.12` |
| **Containers e CI** | Docker, Docker Compose, Kubernetes (`infra/k8s/`), GitHub Actions (`.github/workflows/ci.yml`) |

---

## 🔧 Variáveis de Ambiente

| Variável | Onde se aplica | Descrição | Padrão |
|---|---|---|---|
| `PORT` | Todos os serviços | Porta HTTP do serviço | `8080` (gateway), `8081`–`8084` |
| `ADMIN_EMAIL` | `ms-gateway`, `ms-notificacao` | E-mail com perfil `ROLE_ADMIN` | `""` |
| `CORS_ALLOWED_ORIGINS` | `ms-gateway` | Origens liberadas para o Angular | `http://localhost:4200` |
| `RATE_LIMIT_IA_ENABLED` | `ms-gateway` | Ativa/desativa Bucket4j na IA | `true` |
| `RATE_LIMIT_IA_RPM` | `ms-gateway` | Limite de requisições/minuto por usuário/IP | `20` |
| `MS_TAREFAS_URL` / `MS_USUARIO_URL` / `MS_DEPARTAMENTO_URL` / `MS_NOTIFICACAO_URL` | Gateway e serviços | URLs internas entre microserviços | `http://localhost:8081..8084` |
| `JDBC_DATABASE_URL` / `DATABASE_URL` | Domínios | URL do PostgreSQL específico do serviço | `jdbc:postgresql://localhost:5432/db_*` |
| `DB_USER` / `DB_PASSWORD` | Domínios | Credenciais do PostgreSQL do serviço | `postgres` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` / `RABBITMQ_USER` / `RABBITMQ_PASSWORD` / `RABBITMQ_VIRTUAL_HOST` / `RABBITMQ_SSL_ENABLED` | Domínios | Conexão AMQP; em produção, use host, porta, credenciais e vhost do provedor, sem colocar a URL completa em `RABBITMQ_HOST` | `localhost:5672` (`guest`/`guest`, vhost `/`, TLS desativado) |
| `ANTHROPIC_API_KEY` / `ANTHROPIC_MODEL` | `ms-tarefas` | Chave e modelo Claude AI | `""` / `claude-sonnet-5` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | `ms-notificacao` | Conta SMTP para envio de e-mails (opcional) | `""` |
| `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY` | `ms-notificacao` | Par de chaves VAPID do Web Push (`npx web-push generate-vapid-keys`); sem elas o push fica desativado | `""` |
| `VAPID_SUBJECT` | `ms-notificacao` | Contato VAPID (`mailto:...`) | `mailto:$ADMIN_EMAIL` |

---

## Deploy em produção (Render, Neon e CloudAMQP)

O deploy em nuvem é descrito pelo Blueprint versionado em [`render.yaml`](render.yaml). Ele cria cinco serviços web no Render:

| Serviço Render | Aplicação | Banco Neon |
|---|---|---|
| `desafio-backend-java` | `ms-gateway` | — |
| `ms-tarefas` | `ms-tarefas` | `db_tarefas` |
| `ms-usuario` | `ms-usuario` | `db_usuario` |
| `ms-departamento` | `ms-departamento` | `db_departamento` |
| `ms-notificacao` | `ms-notificacao` | `db_notificacao` |

O gateway é a entrada pública para o front-end. As URLs dos quatro serviços de domínio são injetadas no gateway pelo Blueprint. O front-end deve chamar o gateway, não os microserviços diretamente.

> **Atenção à URL pública do gateway:** o Render pode acrescentar um sufixo aleatório ao nome do serviço (por exemplo, `desafio-backend-java-xxxx.onrender.com`). A URL correta é a que aparece abaixo do nome do serviço no painel do Render. O `apiUrl` do front-end (`src/environments/environment.prod.ts`) deve apontar exatamente para essa URL. Se existir outro serviço do Render criado a partir deste mesmo repositório (por exemplo, `gerenciamento-tarefas-back-end`), ele também sobe como gateway e responde em `/health`, mas só funciona se tiver as mesmas variáveis `MS_*_URL`; mantenha apenas um gateway ativo e suspenda os duplicados.
> O branch padrão deste repositório é `master`.

### Bancos PostgreSQL no Neon

O projeto Neon usa a branch `main` e mantém um banco por domínio: `db_tarefas`, `db_usuario`, `db_departamento` e `db_notificacao`. Cada serviço recebe a URL do banco correspondente em `DATABASE_URL`; use a conexão direta (sem pooling) e mantenha as URLs e senhas somente nas variáveis de ambiente do Render. No plano Free, o limite atual de armazenamento é de 1 GB por projeto, compartilhado pelos quatro bancos; confira os [limites atuais do Neon](https://neon.com/pricing/) antes de aumentar o uso.

`DatabaseUrlEnvironmentPostProcessor` normaliza URLs `postgres://` ou `postgresql://` para JDBC e exige SSL para hosts remotos quando necessário. As migrações Flyway de cada serviço criam e atualizam seu próprio esquema; não copie o `flyway_schema_history` do banco antigo para os bancos novos.

No levantamento feito antes da implantação, as tabelas da aplicação no PostgreSQL antigo estavam vazias. Portanto, não havia registros de negócio para importar. Foi gerado um backup lógico local antes da mudança; mantenha-o protegido até concluir a validação e não o envie ao repositório.

### Broker AMQP no CloudAMQP

O ambiente hospedado usa uma instância CloudAMQP do plano compartilhado gratuito **Loyal Lemming (LavinMQ)**. A aplicação conversa com ela pelo protocolo AMQP usando TLS; MQTT não é usado pelos serviços Java.

Configure, nos quatro microserviços, as mesmas variáveis de conexão da instância:

- `RABBITMQ_HOST`: somente o hostname do broker.
- `RABBITMQ_PORT`: porta AMQPS/TLS fornecida pelo CloudAMQP (5671 nesta configuração).
- `RABBITMQ_USER` e `RABBITMQ_PASSWORD`: credenciais AMQP.
- `RABBITMQ_VIRTUAL_HOST`: vhost atribuído à instância.
- `RABBITMQ_SSL_ENABLED=true`: habilita TLS no Render.

Não use a AMQP URL inteira como valor de `RABBITMQ_HOST` e não confunda os dados AMQP com os dados MQTT. No Docker Compose local, o RabbitMQ usa `localhost:5672`, credenciais de desenvolvimento e TLS desativado.

O plano gratuito do CloudAMQP é compartilhado e destinado a testes, protótipos e projetos pequenos; o limite publicado atualmente é de 2 milhões de mensagens por mês, 40 conexões, 200 filas e 20 mil mensagens enfileiradas. Consulte os [planos atuais do CloudAMQP](https://www.cloudamqp.com/plans/) antes de usar em produção.

### Variáveis do Blueprint e operação

- `CORS_ALLOWED_ORIGINS` no gateway deve conter a origem pública do front-end.
- `ADMIN_EMAIL` define o endereço administrativo usado pelo gateway e pelo serviço de notificações.
- `ANTHROPIC_API_KEY` é usada pelo `ms-tarefas`; sem ela, as funções de IA não estarão disponíveis.
- `MAIL_USERNAME` e `MAIL_PASSWORD` são opcionais e devem ser adicionadas manualmente ao ambiente de `ms-notificacao` se o envio de e-mail SMTP for habilitado.
- `VAPID_PUBLIC_KEY` e `VAPID_PRIVATE_KEY` (Web Push) são adicionadas manualmente ao `ms-notificacao`; no `render.yaml` já constam como `sync: false`. A chave privada é segredo.
- Credenciais de banco, broker, SMTP e IA devem ser preenchidas diretamente no Render, nunca commitadas no Git.
- Os serviços Render estão configurados no plano Free. Eles podem suspender o processamento após inatividade e demorar para responder à primeira requisição. Verifique os limites e condições atuais do [Render Free](https://render.com/docs/free).
- Para verificar a implantação, consulte `/health` no gateway e em cada microserviço. A URL pública de cada serviço aparece no painel do Render; não fixe URLs efêmeras neste README.
- Mantenha o backend e o banco antigos até concluir os testes funcionais e confirmar o gateway em uso. Não exclua recursos antigos apenas porque o Blueprint novo foi criado.

### Ajustes de JVM para o plano Free do Render

No plano Free, cada serviço dispõe de pouca memória e CPU, e cinco JVMs Spring iniciando ao mesmo tempo podem demorar a abrir a porta HTTP. Para reduzir o consumo, o `ENTRYPOINT` dos cinco `Dockerfile` (`ms-gateway`, `ms-tarefas`, `ms-usuario`, `ms-departamento` e `ms-notificacao`) usa:

| Flag | Efeito |
|---|---|
| `-XX:MaxRAMPercentage=60.0` | Limita o heap a 60% da memória do contêiner (antes 75%), deixando margem para metaspace, threads e buffers nativos |
| `-XX:+UseSerialGC` | Coletor de lixo de menor overhead para contêineres pequenos |
| `-XX:TieredStopAtLevel=1` | Mantém só o compilador JIT rápido (C1), reduzindo o uso de CPU no startup |
| `-Xss512k` | Reduz o tamanho da pilha de cada thread |
| `-XX:MaxMetaspaceSize=160m` | Impede o crescimento ilimitado do metaspace |

Se os logs ainda terminarem em `Port scan timeout reached, no open ports detected`, faça deploy de um serviço por vez (primeiro `ms-departamento`, `ms-usuario`, `ms-tarefas` e `ms-notificacao`; por último o gateway), acompanhe as abas **Events** e **Metrics** do Render em busca de estouro de memória e, se necessário, use um plano com mais recursos nos serviços mais pesados.

### Solução de problemas

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Deploy termina em `Port scan timeout reached, no open ports detected` e `Timed Out`, com logs parando depois de `DefaultSecurityFilterChain` | Startup lento por falta de CPU/memória no plano Free | Aplicar os ajustes de JVM acima, subir os serviços um de cada vez (gateway por último) e verificar memória em **Metrics** |
| No navegador, todas as rotas (`/departamentos`, `/tarefas/*`, `/pessoas/*`, `/notificacoes/*`, `/admin/*`) retornam `500` com corpo JSON contendo `timestamp`, `path`, `status`, `error` e `requestId` | O erro é gerado pelo próprio gateway (Spring Cloud Gateway), que não consegue encaminhar a chamada ao microserviço | No serviço do gateway, conferir `MS_TAREFAS_URL`, `MS_USUARIO_URL`, `MS_DEPARTAMENTO_URL` e `MS_NOTIFICACAO_URL` (variável ausente ou vazia faz o gateway tentar `localhost`) e procurar o `requestId` nos logs para ver a exceção |
| `/health` responde `{"service":"ms-gateway","status":"UP"}`, mas o front continua com `500` | `/health` só prova que o gateway está no ar. O front pode estar chamando outro serviço do Render com o mesmo código, sem as variáveis `MS_*_URL` | Confirmar que o `apiUrl` do front é a URL do gateway que tem as variáveis corretas e suspender gateways duplicados |
| `/admin/dashboard` responde `200` com totais zerados | O BFF do gateway usa fallback (valores `0`) quando um serviço não responde em 4 s | Consultar `/health` de cada microserviço; um `200` no dashboard não garante que todos estejam disponíveis |
| Primeira requisição demora cerca de um minuto | Serviços do plano Free hibernam após inatividade | Aguardar e tentar novamente |
| Console do navegador mostra `GmailAcrobatFteCoachmark is not defined` ou `showOneChild is not defined` | Erros de extensões do navegador (Gmail/Acrobat), sem relação com a aplicação | Ignorar ou testar em janela anônima sem extensões |
| `GET /notificacoes/push/public-key` retorna `"enabled": false` e o front mostra que os alertas estão indisponíveis | `VAPID_PUBLIC_KEY`/`VAPID_PRIVATE_KEY` ausentes ou inválidas no `ms-notificacao` (o log mostra `[WebPush] ... push desativado`) | Gerar o par com `npx web-push generate-vapid-keys`, cadastrar no Render e reiniciar o serviço |
| O lembrete aparece no sino do portal, mas não chega push no celular | Aparelho não inscrito (permissão negada ou "Ativar alertas" nunca tocado), inscrição expirada (removida após `404`/`410`) ou chaves VAPID trocadas | No portal, tocar em "Ativar alertas" de novo; conferir a permissão de notificações do site no Android |
| O lembrete D-1 não foi gerado | Tarefa sem colaborador alocado/e-mail, já finalizada, `lembrete_d1_prazo` igual ao prazo (já lembrada) ou RabbitMQ indisponível no `ms-tarefas` | Conferir alocações da tarefa e os logs do `LembreteTarefaScheduler`; o texto cai no padrão se a IA estiver sem chave

---

## 🚀 Como Executar o Projeto (Maven, Docker Compose e Kubernetes)

### 1. Compilar e testar todos os microserviços (Maven Multi-Módulo)

```bash
# Compila, executa os testes de todos os módulos e gera os JARs executáveis
mvn -B clean package

# Ou apenas os testes
mvn -B test
```

### 2. Subir todo o ambiente com Docker Compose

```bash
docker compose up --build
```

Serviços expostos localmente:
- **API Gateway:** `http://localhost:8080`
- **ms-tarefas:** `http://localhost:8081`
- **ms-usuario:** `http://localhost:8082`
- **ms-departamento:** `http://localhost:8083`
- **ms-notificacao:** `http://localhost:8084`
- **RabbitMQ Management UI:** `http://localhost:15672` (`guest` / `guest`)
- **PostgreSQL:** portas `5433` (`db_tarefas`), `5434` (`db_usuario`), `5435` (`db_departamento`), `5436` (`db_notificacao`)

> **Dica para o Angular local:** se o `environment.ts` do front-end apontar para `http://localhost:8090`, basta definir `PORT=8090` no `ms-gateway` ou atualizar `apiUrl` para `http://localhost:8080`.

### 3. Executar serviços individualmente sem Docker

Com PostgreSQL (4 bancos criados: `db_tarefas`, `db_usuario`, `db_departamento`, `db_notificacao`) e RabbitMQ ativos localmente:

```bash
mvn -pl ms-departamento spring-boot:run
mvn -pl ms-usuario spring-boot:run
mvn -pl ms-tarefas spring-boot:run
mvn -pl ms-notificacao spring-boot:run
mvn -pl ms-gateway spring-boot:run
```

### 4. Exemplo de escala em Kubernetes

```bash
kubectl apply -f infra/k8s/ms-tarefas-deployment.yaml
```

---

## 🏗️ Estrutura do Mono-repo

```
gerenciamento-tarefas-back-end/
├── pom.xml                                  # Parent aggregator Maven (Java 11 + Spring Cloud 2020.0.3)
├── docker-compose.yml                       # Orquestração local (RabbitMQ + 4 PostgreSQL + 5 serviços)
├── infra/
│   └── k8s/
│       └── ms-tarefas-deployment.yaml       # Deployment (3 réplicas) e Service Kubernetes para ms-tarefas
├── .github/workflows/ci.yml                 # Pipeline CI (Java 11 e 17: mvn test + package)
├── microservicos.md                         # Guia de referência arquitetural da migração
├── ms-common/                               # Contratos RabbitMQ, GatewayAuthHeaderFilter, MDC, GlobalExceptionHandler, SwaggerConfig
├── ms-gateway/                              # Spring Cloud Gateway, OAuth2 JWT, Bucket4j Rate Limit e BFF /admin/dashboard
├── ms-departamento/                         # Domínio de departamentos, cache Caffeine, Feign clients e Flyway
├── ms-usuario/                              # Domínio de pessoas, /usuario/minhas-tarefas, Feign clients e Flyway
├── ms-tarefas/                              # Domínio de tarefas/alocações/mensagens, Scheduler D-1 (com IA), IA Anthropic e Flyway
└── ms-notificacao/                          # Domínio de notificações, consumidores RabbitMQ (com DLQ), SMTP, Web Push (VAPID) e Flyway
```

[![My Skills](https://skillicons.dev/icons?i=java)](https://skillicons.dev)
