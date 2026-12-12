<h2>Informações sobre o desafio</h2>

O desafio foi realizado na linguagem de programação JAVA (Java 11), usando o Spring Boot e o PostgreSQL como Banco de dados



<h2>Versão do JAVA</h2>

openjdk version "11.0.16.1" 2022-08-12 LTS



<h2>IDE utilizado</h2>

Spring Tool Suite 4



<h2>application.properties</h2>

Eu fiz algumas configurações para poder executar o projeto, como:

spring.datasource.url=jdbc:postgresql://localhost:5433/desafio
- Localmente a porta padrão pela qual o PostgreSQL está acessível é: 5432, mas estou usando a porta 5433 neste projeto.
- O nome do banco de dados que criei é: desafio


spring.datasource.username=postgres
- Este é o nome de usuário do banco de dados


spring.datasource.password=19handyrio
- Aqui está a senha que eu utilizei para acessar o banco de dados


server.port = 8090
- Aqui está a porta onde será executada o Spring Boot. O padrão é 8080, mas utilizei a porta 8090



<h2>Requisições</h2>

As requisições GET, POST, PUT e DELETE foram feitas utilizando o INSOMNIA 


Aqui, vou colocar as rotas para realizar todas as requisições:


# 📋 Gerenciamento de Tarefas — Documentação Completa

Sistema full-stack de gerenciamento de tarefas com controle de acesso por perfil (Admin/Usuário), notificações automáticas, alocação múltipla de pessoas e autenticação via Google OAuth2.

---

## 🗂️ Índice

1. [Visão Geral da Aplicação](#-visão-geral-da-aplicação)
2. [Funcionalidades Desenvolvidas](#-funcionalidades-desenvolvidas)
3. [Correções de Deploy e Resiliência](#-correções-de-deploy-e-resiliência)
4. [Tecnologias e Bibliotecas — Back-end](#-tecnologias-e-bibliotecas--back-end)
5. [Melhorias Recomendadas e Técnicas Requisitadas no Mercado (Back-end e Front-end)](#-melhorias-recomendadas-e-técnicas-requisitadas-no-mercado-back-end-e-front-end)
6. [Tecnologias e Bibliotecas — Front-end](#-tecnologias-e-bibliotecas--front-end)
7. [Arquitetura e Relacionamento entre as Tecnologias](#-arquitetura-e-relacionamento-entre-as-tecnologias)
8. [Fluxo da Aplicação — Back-end](#-fluxo-da-aplicação--back-end)
9. [Fluxo da Aplicação — Front-end](#-fluxo-da-aplicação--front-end)
10. [Como o Angular se conecta com o Back-end](#-como-o-angular-se-conecta-com-o-back-end)
11. [Endpoints da API REST](#-endpoints-da-api-rest)
12. [Variáveis de Ambiente](#-variáveis-de-ambiente)
13. [Como executar o projeto](#-como-executar-o-projeto)

---

## 🌐 Visão Geral da Aplicação

A aplicação é dividida em dois projetos independentes que se comunicam via HTTP:

| Camada     | Tecnologia        | Porta padrão |
|------------|-------------------|--------------|
| Back-end   | Spring Boot (Java 11) | 8090     |
| Front-end  | Angular 13        | 4200         |
| Banco de dados | PostgreSQL    | 5432         |

O **back-end** expõe uma API REST protegida por JWT (Google OAuth2). O **front-end** Angular consome essa API, injetando automaticamente o token JWT em todas as requisições HTTP via um interceptor HTTP.

---

## ✅ Funcionalidades Desenvolvidas

### Módulo de Departamentos
- Criar, listar, editar e remover departamentos
- Reordenar departamentos por drag-and-drop (ordem de apresentação persistida no banco)
- Listar departamentos com a quantidade de pessoas e tarefas associadas
- Visualizar as pessoas de um departamento específico

### Módulo de Pessoas
- Criar, listar, editar e remover pessoas
- Cada pessoa pertence a um departamento
- Listagem com nome, departamento e total de horas gastas em tarefas
- Busca por nome e período com cálculo de média de horas por tarefa
- Reordenar pessoas por drag-and-drop
- Filtrar pessoas por departamento (usado na alocação de tarefas)
- Cadastro de e-mail por pessoa (necessário para notificações)

### Módulo de Tarefas
- Criar, listar, editar e remover tarefas, vinculadas a um departamento
- Alocar **múltiplas pessoas** em uma mesma tarefa (multi-alocação via tabela `tarefa_alocacao`)
- Desalocar pessoas individualmente de uma tarefa
- Finalizar tarefa (marca como concluída com data de conclusão)
- Listar as 3 tarefas mais antigas sem pessoa alocada (pendentes)
- Listar tarefas em andamento e contagem por status
- Listar e contar tarefas com prazo vencido
- Reordenar tarefas por drag-and-drop
- Verificação de regras de negócio: não alocar em tarefas vencidas, não realocar pessoa já alocada, exigir mesmo departamento

### Módulo de Usuário (Painel do Colaborador)
- Login com Google (perfil de usuário comum)
- Visualizar somente as tarefas em que o usuário está alocado
- Iniciar uma tarefa (muda status para "em andamento")
- Enviar mensagens diretamente ao administrador vinculadas a uma tarefa
- Tirar dúvidas técnicas sobre a tarefa com o assistente de IA contextual
- Excluir as próprias mensagens
- Solicitar conclusão antecipada de uma tarefa (notifica o admin para aprovação)
- Responder notificações de prazo vencido com duas opções: A) Precisar de mais prazo ou B) Não conseguir executar a tarefa

### Módulo de Admin (Painel do Administrador)
- Login com Google (perfil exclusivo para o e-mail do admin configurado)
- Dashboard com contagem total de pessoas, tarefas, departamentos, tarefas em andamento, pendentes e concluídas
- Listar e responder mensagens pendentes de usuários
- Excluir mensagens respondidas ou não respondidas
- Visualizar tarefas com prazo vencido
- Prorrogar prazo de uma tarefa vencida (notifica as pessoas alocadas)
- Editar dados de uma tarefa (título, descrição, prazo)
- Encerrar forçadamente uma tarefa vencida (desaloca todos os colaboradores e notifica cada um)
- Visualizar e aprovar solicitações de conclusão antecipada enviadas pelos usuários
- Receber notificações automáticas de mensagens e prazo vencido

### Sistema de Notificações
- Notificações em tempo real no painel do admin e do usuário
- Lembrete automático D-1: notificação para todos os alocados quando a tarefa vence amanhã (executado a cada 2 horas via scheduler)
- Notificação automática de prazo vencido: enviada uma única vez para o colaborador e para o admin quando o prazo expira (executado a cada hora)
- Notificação ao prorrogar prazo: avisa os alocados sobre o novo prazo
- Notificação ao encerrar tarefa: avisa os desalocados sobre o encerramento
- Marcar notificação como lida
- Notificações tipadas (`PRAZO_VENCIDO`, `CONCLUSAO_PENDENTE`) para tratamento diferenciado no front-end

### Autenticação e Segurança
- Autenticação via Google Sign-In (OAuth2 / OpenID Connect)
- O back-end valida o JWT emitido pelo Google via JWK Set URI
- Perfis de acesso: `ROLE_ADMIN` (e-mail configurado no servidor) e `ROLE_USER` (todos os demais)
- Todos os endpoints de negócio protegidos por Spring Security; `OPTIONS`, `/`, `/health`, `/actuator/health` e `/actuator/info` são públicos para health check
- CORS configurado globalmente no back-end

---

## 🛠️ Correções de Deploy e Resiliência

Problemas detectados e corrigidos para garantir build limpo em Docker/Render e inicialização estável em produção:

1. **Incompatibilidade do Lombok com Java 17+ no `Dockerfile` (`pom.xml` e `Dockerfile`):**
   - O `spring-boot-starter-parent` `2.5.4` trazia por padrão o Lombok `1.18.20`, que falha ao compilar em JDK 17+ (como na imagem `maven:3.8.5-openjdk-17` usada pelo Docker/Render).
   - **Correção:** fixado `<lombok.version>1.18.36</lombok.version>` no `pom.xml` (com `annotationProcessorPaths` no `maven-compiler-plugin` e exclusão do Lombok no `spring-boot-maven-plugin`), garantindo compilação no Java 11, 17 e 21+.
   - **Correção no `Dockerfile`:** atualizadas as imagens para `maven:3.9-eclipse-temurin-17` (build) e `eclipse-temurin:17-jre` (runtime), substituindo a imagem legada `openjdk:17.0.1-jdk-slim`, além de incluir flags de container (`-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom`) para evitar OOM no plano gratuito do Render (512 MB RAM).
2. **Normalização automática da URL do PostgreSQL (`DatabaseUrlEnvironmentPostProcessor`):**
   - No Render, bancos PostgreSQL frequentemente expõem `DATABASE_URL` no formato `postgres://` ou `postgresql://` (em vez de `jdbc:postgresql://`).
   - **Correção:** criado `DatabaseUrlEnvironmentPostProcessor` (registrado em `META-INF/spring.factories`) que aceita `JDBC_DATABASE_URL` ou faz fallback automático para `DATABASE_URL`, convertendo `postgres://`/`postgresql://` para `jdbc:postgresql://` com extração de usuário/senha e `sslmode=require` automático para hosts remotos.
3. **Placeholders obrigatórios sem fallback (`application.properties` e `SecurityConfig`):**
   - Variáveis como `ADMIN_EMAIL`, `MAIL_USERNAME` e `MAIL_PASSWORD` não tinham valor padrão `:`, podendo abortar a inicialização caso não estivessem definidas.
   - **Correção:** adicionados fallbacks seguros (`${ADMIN_EMAIL:}`, `${MAIL_USERNAME:}`, `${MAIL_PASSWORD:}`, `${ANTHROPIC_MODEL:claude-sonnet-5}`) e verificação nula/case-insensitive para `adminEmail` no `SecurityConfig`.
4. **Health Check público para PaaS (`HealthController` + Spring Boot Actuator):**
   - Sem rota pública em `/` ou `/actuator/health`, probes HTTP de plataformas como o Render recebiam `401 Unauthorized`.
   - **Correção:** adicionado `spring-boot-starter-actuator` e `HealthController` (`GET /` e `GET /health`), liberados no `SecurityConfig` junto a `/actuator/health` e `/actuator/info`.
5. **Inicialização de schema e Scheduler (`DatabaseSchemaMaintenance`, `LembreteTarefaScheduler`, `TarefaRepository`):**
   - `DatabaseSchemaMaintenance` passou a escutar `ApplicationReadyEvent` (executando após o Hibernate criar/atualizar tabelas).
   - `LembreteTarefaScheduler` ganhou `@Transactional` e `TarefaRepository` ganhou `JOIN FETCH` / `DISTINCT` para evitar `LazyInitializationException` na varredura inicial.
6. **Suíte de testes automatizados (`src/test`):**
   - Configurado H2 em modo PostgreSQL para testes (`src/test/resources/application.properties`), `spring-security-test` com `@Import(SecurityConfig.class)` e `@WithMockUser` no `DepartamentoControllerTest`, além de novos testes para `DatabaseUrlEnvironmentPostProcessor` e `HealthController`.

---

## ⚙️ Tecnologias e Bibliotecas — Back-end

### Linguagem e Plataforma
| Tecnologia | Versão | Papel |
|---|---|---|
| **Java** | 11 (compatível com build 11/17/21) | Linguagem de programação |
| **Maven** | 3.x | Gerenciador de dependências e build |

### Framework Principal
| Biblioteca | Versão | Papel |
|---|---|---|
| **Spring Boot** | 2.5.4 | Framework base; configura automaticamente o servidor embarcado (Tomcat), o contexto Spring e as dependências |
| **Spring Boot Starter Web** | 2.5.4 | Habilita o servidor HTTP, o mapeamento REST (`@RestController`, `@RequestMapping`) e o Jackson para serialização JSON |
| **Spring Boot Starter Data JPA** | 2.5.4 | Integração com JPA/Hibernate para acesso ao banco de dados via repositórios |
| **Spring Boot Starter Security** | 2.5.4 | Segurança HTTP: filtros de autenticação, autorização e CORS |
| **Spring Boot Starter OAuth2 Resource Server** | 2.5.4 | Valida tokens JWT emitidos pelo Google, decodifica claims e constrói o contexto de segurança |
| **Spring Boot Starter Actuator** | 2.5.4 | Health checks (`/actuator/health`) e métricas Micrometer (`/actuator/metrics`) para observabilidade em produção |
| **Spring Boot Starter Validation** | 2.5.4 | Bean Validation (`@Valid`, `@NotBlank`, `@Size`) em DTOs de request |
| **Spring Boot Starter Cache** | 2.5.4 | Abstração de cache (`@Cacheable`, `@CacheEvict`) integrada ao Caffeine |
| **Spring Boot DevTools** | 2.5.4 | Hot reload em desenvolvimento |

### Banco de Dados, Migrações e ORM
| Biblioteca | Versão | Papel |
|---|---|---|
| **PostgreSQL Driver** | runtime | Driver JDBC para conexão com o banco PostgreSQL |
| **Flyway Core** | gerenciado pelo Boot | Migrações SQL versionadas (`V1__schema_inicial.sql`, `V2__indices_performance.sql`) |
| **H2 Database** | test | Banco em memória (modo PostgreSQL) para execução isolada dos testes automatizados |
| **Hibernate Core** | 5.6.5.Final | Implementação JPA que mapeia entidades Java para tabelas do banco e gera/executa as queries SQL |
| **javax.servlet-api** | 4.0.1 | API de servlet (compatível com Spring Boot 2.5.x) |

### Documentação, Cache, Resiliência e Observabilidade
| Biblioteca | Versão | Papel |
|---|---|---|
| **SpringDoc OpenAPI UI** | 1.7.0 | Documentação interativa Swagger UI (`/swagger-ui.html`) e contrato OpenAPI 3 (`/v3/api-docs`) com suporte a Bearer JWT |
| **Caffeine** | gerenciado pelo Boot | Cache em memória (TTL de 5 min, máx. 500 entradas) para consultas de departamentos |
| **Resilience4j Retry** | 1.7.1 | Retentativas automáticas nas chamadas HTTP para a API da Anthropic Claude |
| **Bucket4j Core** | 8.1.1 | Rate limiting por usuário/IP (`RateLimitFilter`) nos endpoints `/ia/**` e `*/mensagem/ia` |
| **SLF4J MDC (`CorrelationIdFilter`)** | — | Propagação/geração do header `X-Correlation-Id` e registro no MDC para rastreabilidade de logs |

### Produtividade
| Biblioteca | Versão | Papel |
|---|---|---|
| **Lombok** | 1.18.36 | Gera automaticamente getters, setters, construtores (`@Data`, `@NoArgsConstructor`, `@RequiredArgsConstructor`) e logging (`@Slf4j`) em tempo de compilação, compatível com Java 11, 17 e 21+ |

### Testes e Qualidade
| Biblioteca | Papel |
|---|---|
| **Spring Boot Starter Test** | JUnit 5 + Mockito + Spring Test para testes de unidade e integração |
| **Spring Security Test** | Suporte a `@WithMockUser` e validação de regras de autorização com `MockMvc` |
| **JaCoCo Maven Plugin (0.8.12)** | Relatório automático de cobertura de código executado na fase `test` |

---

## 🧭 Melhorias Implementadas e Roadmap Técnico (Back-end e Front-end)

O projeto possui uma base funcional em produção (API REST em Spring Boot com OAuth2/JWT, IA generativa com Anthropic Claude, scheduler, Docker multi-stage e SPA em Angular 13 com lazy loading, guards, interceptors e drag-and-drop) e passou a incorporar as principais bibliotecas e técnicas cobradas em vagas de **Back-end Java/Spring** e **Front-end Angular**:

### 1. Back-end (Java / Spring Boot)
| Categoria | Biblioteca / Técnica | Status | O que foi implementado / Próximos passos |
|---|---|---|---|
| **Validação de entrada** | `spring-boot-starter-validation` (Bean Validation) | ✅ Implementado | DTOs dedicados em `view/request/` com `@NotBlank`, `@Size` e `@Valid`; `GlobalExceptionHandler` padroniza erros `400 Bad Request` com mapa `campos` |
| **Documentação da API** | `springdoc-openapi-ui` (Swagger / OpenAPI 3) | ✅ Implementado | `SwaggerConfig` + anotações `@Tag`/`@Operation`, expondo `/swagger-ui.html` e `/v3/api-docs` com esquema `BearerAuth` |
| **Migrações versionadas** | **Flyway** (`flyway-core`) | ✅ Implementado | Scripts `V1__schema_inicial.sql` e `V2__indices_performance.sql` em `db/migration` com `baseline-on-migrate=true` |
| **Cobertura e Testes** | **JaCoCo** + MockMvc (`@WebMvcTest`) | ✅ Implementado | `jacoco-maven-plugin` (`0.8.12`) gerando relatório na fase `test`; novos testes para filtros, paginação e endpoints de IA |
| **Cache e Performance** | **Spring Cache** + **Caffeine** | ✅ Implementado | `CacheConfig` (`5 min` TTL, máx. `500` itens) em `DepartamentoService` (`@Cacheable` e `@CacheEvict` em mutações) |
| **Paginação** | `Pageable` / `Page<TarefaDTO>` (Spring Data JPA) | ✅ Implementado | Endpoint `GET /tarefas/paginadas` com `page`, `size`, `sortBy` e `direction` |
| **Resiliência e Rate Limiting** | **Resilience4j Retry** + **Bucket4j** | ✅ Implementado | `Retry` com backoff exponencial no `AnthropicService`; `RateLimitFilter` (Token Bucket) limitando `/ia/**` e `*/mensagem/ia` (`429`) |
| **Observabilidade** | **Micrometer** (Actuator) + **Correlation ID / MDC** | ✅ Implementado | Métricas `ia.requests.total` e `ia.requests.fallback` em `/actuator/metrics` e filtro `CorrelationIdFilter` (`X-Correlation-Id`) |
| **CI/CD** | **GitHub Actions** | ✅ Implementado | `.github/workflows/ci.yml` validando build e testes em Java 11 e Java 17 |
| **Evolução Futura** | Testcontainers, MapStruct, Redis, Spring Boot 3.x (Java 17/21 LTS) | 🗺️ Roadmap | Testes com PostgreSQL real em Docker, cache distribuído e migração de `javax.*` para `jakarta.*` |

### 2. Front-end (Angular / TypeScript)
| Categoria | Biblioteca / Técnica | Status | O que foi implementado / Próximos passos |
|---|---|---|---|
| **Formulários tipados e validação** | **Reactive Forms** + validador customizado | ✅ Implementado | `naoApenasEspacosValidator` em `shared/validators/custom-validators.ts` aplicado a título/descrição em `AdicionarTarefaComponent` |
| **Performance de renderização** | `trackBy` em `*ngFor` | ✅ Implementado | `trackById` nos cards de tarefas e notificações dos dashboards de Admin e Usuário |
| **Polling reativo sem memory leak** | RxJS `interval` / `timer` + `takeUntil` | ✅ Implementado | `AdminDashboardComponent` e `UsuarioDashboardComponent` encerram assinaturas no `ngOnDestroy` via `destroy$` |
| **Tratamento global de erros** | `ErrorInterceptor` + `GlobalErrorHandler` + `SKIP_ERROR_TOAST` | ✅ Implementado | Tratamento centralizado de `401` (logout/redirect), `403`, `429`, `5xx` e rede (`0`) com supressão opcional em polling |
| **Qualidade, Testes e CI** | **Prettier** + **Karma/Jasmine** + **GitHub Actions** | ✅ Implementado | `.prettierrc`, specs unitários (`error.interceptor.spec.ts`, `ia.service.spec.ts`, `custom-validators.spec.ts`) e workflow `.github/workflows/ci.yml` |
| **Acessibilidade (a11y)** | Atributos **ARIA** | ✅ Implementado | `aria-label`, `aria-current="page"`, `aria-hidden="true"` e `aria-live="polite"` nos menus, notificações e feedback de IA |
| **PWA (Progressive Web App)** | `@angular/service-worker` + `manifest.webmanifest` + `SwUpdate` | ✅ Implementado | App instalável (`standalone`), cache do app shell/assets via `ngsw-config.json`, ícones `72x72`–`512x512`, detecção de atualização e banner offline (`PwaService`) |
| **Evolução Futura** | NgRx SignalStore, Playwright/Cypress E2E, i18n, Angular 17/18+ | 🗺️ Roadmap | Gerenciamento de estado centralizado, internacionalização, testes E2E e migração para Standalone Components / Signals |

---

## 🖥️ Tecnologias e Bibliotecas — Front-end

### Linguagem e Plataforma
| Tecnologia | Versão | Papel |
|---|---|---|
| **TypeScript** | ^4.5.5 | Superset do JavaScript com tipagem estática |
| **Node.js / npm** | — | Ambiente de execução e gerenciador de pacotes |

### Framework Principal
| Biblioteca | Versão | Papel |
|---|---|---|
| **Angular** | ~13.1.0 | Framework SPA (Single Page Application); gerencia componentes, rotas, injeção de dependências e comunicação HTTP |
| **@angular/core** | ~13.1.0 | Núcleo do Angular: decoradores, injeção de dependência, ciclo de vida dos componentes |
| **@angular/common** | ~13.1.0 | Diretivas comuns (`*ngIf`, `*ngFor`), pipes e `HttpClient` |
| **@angular/router** | ~13.1.0 | Roteamento SPA com lazy loading dos módulos Admin e Usuário |
| **@angular/service-worker** | ~13.1.0 | Suporte a PWA (Progressive Web App): Service Worker (`ngsw-worker.js`), cache offline de assets e detecção de novas versões (`SwUpdate`) |
| **@angular/forms** | ~13.1.0 | Formulários reativos e baseados em template |
| **@angular/animations** | ~13.1.0 | Animações de interface |
| **@angular/platform-browser** | ~13.1.0 | Integração com o DOM do navegador |

### UI e Componentes Visuais
| Biblioteca | Versão | Papel |
|---|---|---|
| **@angular/material** | ^13.3.9 | Biblioteca de componentes Material Design: botões, diálogos (`MatDialog`), tabelas, campos de formulário, badges de notificação e muito mais |
| **@angular/cdk** | ^13.3.9 | Component Dev Kit: base para drag-and-drop (`CdkDragDrop`) utilizado na reordenação de tarefas, pessoas e departamentos |

### Feedback ao Usuário
| Biblioteca | Versão | Papel |
|---|---|---|
| **ngx-toastr** | ^13.1.0 | Exibição de mensagens de toast (sucesso, erro, informação) após operações na API |

### Comunicação Assíncrona
| Biblioteca | Versão | Papel |
|---|---|---|
| **RxJS** | ~7.4.0 | Programação reativa com Observables; `BehaviorSubject` para estado compartilhado, `interval`/`timer` com `takeUntil` para polling sem memory leak |

### Ferramentas de Build, Testes e Qualidade
| Ferramenta | Versão | Papel |
|---|---|---|
| **@angular/cli** | ^16.0.0 | CLI do Angular para servir, compilar e gerar código |
| **@angular-devkit/build-angular** | ~13.1.3 | Webpack + esbuild para bundling e otimização |
| **esbuild** | ^0.14.0 | Bundler de alta performance usado no build de produção |
| **Karma + Jasmine** | ~6.3.0 / ~3.10.0 | Execução de testes unitários para interceptors, services e validadores |
| **Prettier** | `.prettierrc` | Padronização de formatação TypeScript/HTML |

---

## 🏛️ Arquitetura e Relacionamento entre as Tecnologias

```
┌─────────────────────────────────────────────────────────────────┐
│                        NAVEGADOR (Browser)                       │
│                                                                  │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │                   Angular 13 (SPA)                       │    │
│  │                                                          │    │
│  │  Google Sign-In JS SDK ──► AuthService                   │    │
│  │         │                      │                         │    │
│  │         │ JWT Token             │ armazena token         │    │
│  │         │                      ▼                         │    │
│  │         │               localStorage                     │    │
│  │         │                      │                         │    │
│  │         │               AuthInterceptor                  │    │
│  │         │               (injeta Bearer Token)            │    │
│  │         │                      │                         │    │
│  │  Components ◄──► Services ──► HttpClient ──────────────► │    │
│  │  (Admin/Usuário)  (Angular)    (RxJS/HTTP)              │    │
│  │                                                          │    │
│  └──────────────────────────────────┬───────────────────────┘    │
│                                     │ HTTP/REST (JSON)            │
└─────────────────────────────────────┼───────────────────────────┘
                                      │
                       ┌──────────────▼────────────────┐
                       │     Spring Boot (Java 11)       │
                       │                                 │
                       │  SecurityConfig (Spring Security)│
                       │  ├─ CORS Filter                 │
                       │  ├─ JWT Validation (Google JWK) │
                       │  └─ Role extraction (ADMIN/USER)│
                       │                                 │
                       │  Controllers (REST)             │
                       │  ├─ TarefaController            │
                       │  ├─ PessoaController            │
                       │  ├─ DepartamentoController      │
                       │  ├─ NotificacaoController       │
                       │  ├─ AdminController             │
                       │  └─ UserController              │
                       │                                 │
                       │  Services (Regras de Negócio)  │
                       │  ├─ TarefaService               │
                       │  ├─ PessoaService               │
                       │  ├─ DepartamentoService         │
                       │  └─ NotificacaoService          │
                       │                                 │
                       │  Repositories (JPA/Hibernate)   │
                       │                                 │
                       │  Scheduler (Spring @Scheduled)  │
                       │  └─ LembreteTarefaScheduler     │
                       │                                 │
                       └──────────────┬──────────────────┘
                                      │ JPA / JDBC
                       ┌──────────────▼──────────────────┐
                       │         PostgreSQL               │
                       │  Tabelas:                        │
                       │  ├─ departamento                 │
                       │  ├─ pessoa                       │
                       │  ├─ tarefa                       │
                       │  ├─ tarefa_alocacao              │
                       │  ├─ mensagem                     │
                       │  └─ notificacao                  │
                       └─────────────────────────────────┘
```

### Como as tecnologias se relacionam

**Google OAuth2 → Spring Security → Angular:**
O Google emite um JWT (token ID) quando o usuário faz login via o botão do Google Sign-In. O Angular armazena esse token no `localStorage`. O `AuthInterceptor` injeta o token no cabeçalho `Authorization: Bearer <token>` de todas as requisições HTTP. O Spring Boot recebe a requisição, a `SecurityConfig` extrai e valida o JWT consultando os certificados públicos do Google (`jwk-set-uri`). Em seguida, lê o campo `email` do token e atribui `ROLE_ADMIN` (se for o e-mail configurado em `admin.email`) ou `ROLE_USER` para qualquer outro e-mail válido.

**Angular → HttpClient → API REST:**
Os serviços Angular (`TarefaService`, `PessoaService`, etc.) usam o `HttpClient` para realizar chamadas HTTP ao back-end Spring Boot. As respostas chegam como JSON e são mapeadas para os modelos TypeScript (`Tarefa`, `Pessoa`, `Departamento`). O RxJS gerencia o fluxo assíncrono via `Observable`.

**Spring Boot → Hibernate → PostgreSQL:**
Os Controllers delegam a lógica para os Services. Os Services usam os Repositories (interfaces JPA) para operações CRUD. O Hibernate traduz as chamadas JPA em SQL e se comunica com o PostgreSQL via JDBC.

**Angular CDK → Spring Boot (reordenação):**
Quando o usuário arrasta e solta um item da lista, o CDK Drag-and-Drop recalcula as posições. O Angular então chama endpoints como `PUT /tarefas/salvarTarefaOrder` enviando a lista com os novos valores de `ordem_apresentacao`. O back-end persiste a nova ordem no banco.

---

## 🔄 Fluxo da Aplicação — Back-end

### 1. Inicialização
Antes do `HikariDataSource` abrir conexões, o `DatabaseUrlEnvironmentPostProcessor` normaliza `JDBC_DATABASE_URL` ou `DATABASE_URL` (`postgres://` / `postgresql://` → `jdbc:postgresql://...?sslmode=require`). Em seguida, o Spring Boot sobe o Tomcat embarcado na porta `8090` (ou `$PORT` no ambiente de produção), e o `DatabaseSchemaMaintenance` executa após o `ApplicationReadyEvent` para ajustar colunas legadas no PostgreSQL. O `LembreteTarefaScheduler` é registrado para execução periódica dentro de escopo `@Transactional`.

### 2. Recebimento de uma requisição HTTP
```
Requisição HTTP ──► CorrelationIdFilter (X-Correlation-Id / MDC)
     ──► Filtro CORS (SecurityConfig) ──► Filtro JWT (Spring Security)
     ──► RateLimitFilter (Bucket4j em /ia/** e */mensagem/ia)
     ──► Verificação de Role (hasRole) ──► @Valid Request DTO
     ──► Controller ──► Service (@Cacheable / Resilience4j Retry) ──► Repository ──► PostgreSQL
                                                                              │
                                                                    Resposta JSON ◄── DTO
```

### 3. Autenticação, validação e tratamento de erros
- Toda requisição (exceto `OPTIONS`, `/`, `/health`, `/actuator/health`, `/actuator/info`, `/swagger-ui/**` e `/v3/api-docs/**`) passa pelo filtro de autenticação JWT.
- O `JwtAuthenticationConverter` lê o claim `email` do token e define o principal e os papéis.
- DTOs de entrada anotados com Bean Validation (`@Valid`, `@NotBlank`, `@Size`) garantem contratos consistentes antes da camada de serviço.
- O `GlobalExceptionHandler` captura exceções (`MethodArgumentNotValidException` → 400 com mapa `campos`, `EntityNotFoundException` → 404, `AccessDeniedException` → 403, `IllegalStateException` → 409) e retorna JSON de erro padronizado.

### 4. Lógica de negócio no Service
Os Services implementam as regras:
- Validação de campos obrigatórios
- Verificação de unicidade (título da tarefa, nome da pessoa, título do departamento)
- Verificação de departamento ao alocar (pessoa e tarefa devem ter o mesmo departamento)
- Bloqueio de alocação em tarefas vencidas ou finalizadas
- Criação de notificações após eventos (alocação, mensagem, prazo vencido, prorrogação, encerramento)

### 5. Agendamento automático (`LembreteTarefaScheduler`)
- A cada **2 horas**: busca tarefas com prazo amanhã e envia notificações para todos os alocados (lembrete D-1).
- A cada **1 hora**: busca tarefas vencidas e não finalizadas. Para cada uma que ainda não foi notificada, envia mensagem ao colaborador (com as opções A/B) e notificação de alerta ao admin. Marca o campo `notificacaoVencimentoEnviada = true` para evitar reenvio.

---

## 🔄 Fluxo da Aplicação — Front-end

### 1. Inicialização e roteamento
O Angular carrega o `AppModule` e o `AppRoutingModule`. A rota raiz exibe o `HomeSelectorComponent` (seleção de perfil). Os módulos `AdminModule` e `UsuarioModule` são carregados de forma lazy (somente quando a rota é acessada).

### 2. Autenticação (Google Sign-In)
```
Usuário clica em "Entrar com Google"
    ──► AuthService.initGoogleSignIn() / initUserSignIn()
    ──► Google SDK exibe popup de login
    ──► Google retorna JWT (credential)
    ──► AuthService decodifica o payload (parseJwt)
    ──► Token salvo em localStorage ('admin_token' ou 'user_token')
    ──► Router navega para o dashboard correspondente
```

### 3. Guards de rota
- `AdminGuard`: verifica `AuthService.isAdminLoggedIn()` antes de ativar a rota `/admin`.
- `UsuarioGuard`: verifica `AuthService.isUserLoggedIn()` antes de ativar a rota `/usuario`.
- Se não autenticado, redireciona para a tela de login.

### 4. Comunicação com o back-end
```
Componente chama Service Angular
    ──► Service usa HttpClient
    ──► AuthInterceptor injeta { Authorization: Bearer <token> }
    ──► Requisição HTTP chega ao back-end Spring Boot
    ──► Resposta JSON retorna como Observable
    ──► Componente assina (.subscribe()) e atualiza o estado da tela
    ──► ngx-toastr exibe feedback visual ao usuário
```

### 5. Estado, tratamento de erros e notificações frontend
- `NotificationService` (frontend): gerencia um contador de ações locais via `BehaviorSubject` (ex: "adicionou tarefa").
- `DashboardStateService`: compartilha estado entre componentes do dashboard via `BehaviorSubject`.
- `LoadingInterceptor` + `LoadingService`: exibe/oculta indicador de carregamento durante as requisições HTTP (`SKIP_LOADING` para polling).
- `ErrorInterceptor` + `GlobalErrorHandler`: intercepta erros `401` (limpa sessão e redireciona ao login), `403`, `429` (rate limit), `5xx` e falhas de rede com feedback via `ngx-toastr` (`SKIP_ERROR_TOAST` para polling silencioso).
- `AdminDashboardComponent` e `UsuarioDashboardComponent`: usam polling reativo com RxJS (`interval`/`timer` + `takeUntil(this.destroy$)`) e `trackById` para otimização de renderização.

### 6. Drag-and-drop (CDK)
Quando o usuário solta um card em nova posição:
1. `CdkDragDrop` recalcula o array local.
2. O componente chama o `ReordenacaoService`.
3. O service envia `PUT /tarefas/salvarTarefaOrder` (ou equivalente para pessoas/departamentos) com a lista reordenada.

---

## 🔌 Como o Angular se conecta com o Back-end

### 1. Configuração da URL base
Em `src/environments/environment.ts`:
```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8090',
  googleClientId: 'SEU_CLIENT_ID',
  adminEmail: 'SEU_EMAIL@gmail.com'
};
```
Em produção, `environment.prod.ts` aponta para a URL do servidor hospedado (ex: Render.com).

### 2. HttpClient nos Services
Cada service Angular monta a URL completa a partir de `environment.apiUrl`:
```typescript
// TarefaService
public CONTROLLER = environment.apiUrl + '/tarefas';

getAllTarefa(): Observable<any> {
  return this.http.get(this.CONTROLLER + '/getAllTarefa', { observe: 'response' });
}
```

### 3. AuthInterceptor — Injeção automática do JWT
```typescript
// auth.interceptor.ts
intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
  const token = this.auth.getToken() || this.auth.getUserToken();
  if (token) {
    const authReq = req.clone({
      setHeaders: {
        'Authorization': `Bearer ${token}`,
        'Content-Type': 'application/json; charset=utf-8'
      }
    });
    return next.handle(authReq);
  }
  return next.handle(req);
}
```
Este interceptor é registrado em `AppModule` como `HTTP_INTERCEPTORS` com `multi: true`, garantindo que **toda** requisição HTTP carregue o token automaticamente.

### 4. CORS no back-end
O Spring Boot permite requisições do Angular com a configuração em `SecurityConfig`:
```java
config.setAllowedOriginPatterns(List.of("*"));
config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
config.setAllowedHeaders(List.of("*"));
```
Em produção, a variável de ambiente `CORS_ALLOWED_ORIGINS` restringe as origens permitidas.

### 5. Módulos lazy-loaded e guard de autenticação
```
/ (HomeSelectorComponent)
├── /admin  (lazy: AdminModule)
│   ├── AdminGuard → verifica isAdminLoggedIn()
│   ├── /admin/login  (AdminLoginComponent)
│   └── /admin/dashboard  (AdminDashboardComponent)
└── /usuario  (lazy: UsuarioModule)
    ├── UsuarioGuard → verifica isUserLoggedIn()
    ├── /usuario/login  (UsuarioLoginComponent)
    └── /usuario/dashboard  (UsuarioDashboardComponent)
```

---

## 📡 Endpoints da API REST

### Departamentos (`/departamentos`)
| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/departamentos/salvarDepartamento` | Criar departamento |
| `GET` | `/departamentos` | Listar com qtd. de pessoas e tarefas |
| `GET` | `/departamentos/getAllDepartamento` | Listar todos |
| `PUT` | `/departamentos/alterarDepartamento/{titulo}` | Editar departamento |
| `PUT` | `/departamentos/salvarDepartamentoOrder` | Salvar nova ordem |
| `DELETE` | `/departamentos/removerDepartamento/{id}` | Remover departamento |

### Pessoas (`/pessoas`)
| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/pessoas/salvarPessoa` | Criar pessoa |
| `GET` | `/pessoas/getAllPessoa` | Listar todas as pessoas |
| `GET` | `/pessoas/gastos` | Busca por nome/período com média de horas |
| `GET` | `/pessoas/getPessoasDepartamentos/{departamentoId}` | Pessoas de um departamento |
| `PUT` | `/pessoas/alterarPessoa/{nome}` | Editar pessoa |
| `PUT` | `/pessoas/salvarPessoaOrder` | Salvar nova ordem |
| `DELETE` | `/pessoas/removerPessoa/{id}` | Remover pessoa |

### Tarefas (`/tarefas`)
| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/tarefas/salvarTarefa` | Criar tarefa |
| `GET` | `/tarefas/getAllTarefa` | Listar todas as tarefas |
| `GET` | `/tarefas/paginadas` | Listar tarefas com paginação e ordenação (`page`, `size`, `sortBy`, `direction`) |
| `GET` | `/tarefas/pendentes` | 3 tarefas sem alocação mais antigas |
| `GET` | `/tarefas/emAndamento` | Tarefas em andamento |
| `GET` | `/tarefas/contagemEmAndamento` | Contagem de tarefas em andamento |
| `GET` | `/tarefas/vencidas` | Tarefas com prazo vencido |
| `GET` | `/tarefas/vencidas/count` | Contagem de tarefas vencidas |
| `PUT` | `/tarefas/alocar/{tarefaId}/{pessoaId}` | Alocar pessoa em tarefa |
| `PUT` | `/tarefas/finalizar/{tarefaId}` | Finalizar tarefa |
| `PUT` | `/tarefas/alterarTarefa/{titulo}` | Editar tarefa |
| `PUT` | `/tarefas/salvarTarefaOrder` | Salvar nova ordem |
| `DELETE` | `/tarefas/removerTarefa/{id}` | Remover tarefa |
| `DELETE` | `/tarefas/desalocar/{tarefaId}/{pessoaId}` | Desalocar pessoa |

### Admin (`/admin`) — `ROLE_ADMIN`
| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/admin/dashboard` | Totais do dashboard |
| `GET` | `/admin/mensagens/pendentes` | Mensagens não respondidas |
| `GET` | `/admin/tarefas/vencidas` | Tarefas vencidas (visão admin) |
| `PUT` | `/admin/mensagem/{mensagemId}/responder` | Responder mensagem de usuário |
| `PUT` | `/admin/tarefa/{tarefaId}/prorrogar` | Prorrogar prazo da tarefa |
| `PUT` | `/admin/tarefa/{tarefaId}/editar` | Editar tarefa como admin |
| `PUT` | `/admin/tarefa/{tarefaId}/encerrar` | Encerrar tarefa vencida |
| `DELETE` | `/admin/mensagem/{mensagemId}` | Excluir mensagem |

### Usuário (`/usuario`) — `ROLE_USER` ou `ROLE_ADMIN`
| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/usuario/minhas-tarefas` | Tarefas do usuário logado |
| `POST` | `/usuario/tarefa/{id}/mensagem` | Enviar mensagem ao admin |
| `POST` | `/usuario/tarefa/{id}/mensagem/ia` | Enviar dúvida técnica ao assistente de IA (Feature 1), com memória do histórico da tarefa |
| `POST` | `/usuario/tarefa/{tarefaId}/notificar-conclusao` | Solicitar aprovação de conclusão |
| `POST` | `/usuario/notificacao/{notifId}/responder-vencimento` | Responder notificação de prazo vencido (opção A ou B) |
| `PUT` | `/usuario/iniciar-tarefa/{tarefaId}` | Iniciar tarefa |
| `DELETE` | `/usuario/mensagem/{msgId}` | Excluir própria mensagem |

### Notificações (`/notificacoes`) — `ROLE_USER` ou `ROLE_ADMIN`
| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/notificacoes/pendentes` | Notificações não lidas do usuário logado |
| `GET` | `/notificacoes/conclusao-pendentes` | Notificações de conclusão pendente (admin) |
| `PUT` | `/notificacoes/ler/{id}` | Marcar notificação como lida |
| `PUT` | `/notificacoes/aprovar-conclusao/{id}` | Aprovar conclusão antecipada |

### Saúde e Monitoramento (Público)
| Método | Rota | Descrição |
|--------|------|-----------|
| `GET` | `/` | Health check rápido da API (`{"status": "UP", "service": "gerenciamento-tarefas-api"}`) |
| `GET` | `/health` | Endpoint alternativo de health check para PaaS/containers |
| `GET` | `/actuator/health` | Status detalhado do Spring Boot Actuator |
| `GET` | `/actuator/metrics` | Métricas Micrometer (inclui `ia.requests.total` e `ia.requests.fallback`) |
| `GET` | `/swagger-ui.html` | Documentação interativa Swagger UI (OpenAPI 3) |
| `GET` | `/v3/api-docs` | Especificação OpenAPI 3 em JSON |

### Inteligência Artificial (`/ia`)
| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/ia/gerar-descricao` | Gera descrição contextual a partir do título **e do departamento** da tarefa (Feature 3) |
| `POST` | `/ia/sugerir-prazo` | Estima dias, **nível de complexidade** e justificativa a partir de título, descrição e departamento (Feature 2) |
| `POST` | `/ia/responder-mensagem` | Endpoint avulso para testar a Feature 1 fora do fluxo automático do `TarefaService` |

---

## 🔧 Variáveis de Ambiente

Configure as seguintes variáveis de ambiente no servidor (ex: Render.com):

| Variável | Descrição | Exemplo |
|---|---|---|
| `JDBC_DATABASE_URL` | URL JDBC do PostgreSQL (opcional se `DATABASE_URL` estiver definida) | `jdbc:postgresql://host:5432/dbname?user=u&password=p` |
| `DATABASE_URL` | URL nativa do PostgreSQL no Render (`postgres://` ou `postgresql://`, convertida automaticamente para JDBC com SSL) | `postgresql://user:pass@host:5432/dbname` |
| `PORT` | Porta do servidor HTTP | `8090` |
| `ADMIN_EMAIL` | E-mail do administrador do sistema | `admin@empresa.com` |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas para CORS | `https://seuapp.vercel.app` |
| `ANTHROPIC_API_KEY` | Chave da API Anthropic Claude para recursos de IA | `sk-ant-...` |
| `ANTHROPIC_MODEL` | Modelo Claude utilizado (opcional; padrão `claude-sonnet-5`) | `claude-sonnet-5` |
| `RATE_LIMIT_IA_ENABLED` | Habilita/desabilita rate limiting nos endpoints de IA (padrão `true`) | `true` |
| `RATE_LIMIT_IA_RPM` | Limite de requisições por minuto por usuário/IP na IA (padrão `20`) | `20` |
| `MAIL_USERNAME` | E-mail para envio de e-mails (SMTP, opcional) | `noreply@gmail.com` |
| `MAIL_PASSWORD` | Senha de app do Gmail (opcional) | `xxxx xxxx xxxx xxxx` |

---

## 🚀 Como executar o projeto

### Back-end

**Pré-requisitos:** Java 11, Maven 3.x, PostgreSQL rodando

```bash
# Clone o repositório
git clone <url-do-repo>
cd gerenciamento-tarefas-back-end

# Configure o banco no application.properties (desenvolvimento local)
# spring.datasource.url=jdbc:postgresql://localhost:5432/desafio
# spring.datasource.username=postgres
# spring.datasource.password=SUA_SENHA

# Execute
./mvnw spring-boot:run
# ou no Windows:
mvnw.cmd spring-boot:run
```

O servidor sobe em `http://localhost:8090`.
- **Swagger UI:** `http://localhost:8090/swagger-ui.html`
- **Métricas Actuator:** `http://localhost:8090/actuator/metrics`

### Testes e Cobertura (Back-end)
```bash
mvn test -B
# Relatório JaCoCo gerado em: target/site/jacoco/index.html
```

### Front-end

**Pré-requisitos:** Node.js 16+ (em Node 18+, usar `NODE_OPTIONS=--openssl-legacy-provider`), Angular CLI

```bash
cd gerenciamento_tarefas_angular

# Instale as dependências
npm install --legacy-peer-deps

# Execute em modo de desenvolvimento
npm start
# ou
npx ng serve
```

O front-end sobe em `http://localhost:4200` e se comunica com o back-end em `http://localhost:8090`.

### Build de produção e Testes (Front-end)
```bash
# No Linux/macOS:
NODE_OPTIONS=--openssl-legacy-provider npm run build
NODE_OPTIONS=--openssl-legacy-provider npx ng test --watch=false --browsers=ChromeHeadless

# No PowerShell (Windows):
$env:NODE_OPTIONS="--openssl-legacy-provider"; npm run build
$env:NODE_OPTIONS="--openssl-legacy-provider"; npx ng test --watch=false --browsers=ChromeHeadless
# Os arquivos de build estarão em /dist/projeto
```

### Docker (Back-end)
```bash
# Build da imagem
docker build -t gerenciamento-tarefas-api .

# Execute com variáveis de ambiente
docker run -p 8090:8090 \
  -e JDBC_DATABASE_URL="jdbc:postgresql://host:5432/db?user=u&password=p" \
  -e ADMIN_EMAIL="admin@email.com" \
  -e CORS_ALLOWED_ORIGINS="http://localhost:4200" \
  gerenciamento-tarefas-api
```

---

## 🏗️ Estrutura do Projeto — Back-end

```
src/main/java/com/desafio/
├── config/
│   ├── SecurityConfig.java                    # CORS, JWT validation, roles, Swagger e rotas públicas
│   ├── SwaggerConfig.java                     # OpenAPI 3 / Swagger UI com BearerAuth
│   ├── CacheConfig.java                       # Cache em memória com Caffeine
│   ├── CorrelationIdFilter.java               # Header X-Correlation-Id e MDC SLF4J
│   ├── RateLimitFilter.java                   # Token Bucket (Bucket4j) para endpoints de IA
│   ├── GlobalExceptionHandler.java            # Tratamento centralizado de erros e Bean Validation
│   ├── DatabaseSchemaMaintenance.java         # Ajustes de schema legado após ApplicationReadyEvent
│   └── DatabaseUrlEnvironmentPostProcessor.java # Normaliza DATABASE_URL/JDBC_DATABASE_URL para JDBC
├── controllers/
│   ├── HealthController.java                  # Health check público (/ e /health)
│   ├── AiController.java                      # Endpoints REST de IA (/ia/**)
│   ├── TarefaController.java
│   ├── PessoaController.java
│   ├── DepartamentoController.java
│   ├── NotificacaoController.java
│   ├── AdminController.java
│   └── UserController.java
├── service/
│   ├── AnthropicService.java                  # Integração com a API da Anthropic Claude
│   ├── TarefaService.java
│   ├── PessoaService.java
│   ├── DepartamentoService.java
│   └── NotificacaoService.java
├── model/
│   ├── Tarefa.java
│   ├── Pessoa.java
│   ├── Departamento.java
│   ├── TarefaAlocacao.java
│   ├── Mensagem.java
│   └── Notificacao.java
├── repository/
│   ├── TarefaRepository.java
│   ├── PessoaRepository.java
│   ├── DepartamentoRepository.java
│   ├── TarefaAlocacaoRepository.java
│   ├── MensagemRepository.java
│   └── NotificacaoRepository.java
├── view/
│   ├── request/                               # Request DTOs com Bean Validation
│   │   ├── EditarTarefaAdminRequest.java
│   │   ├── GerarDescricaoRequest.java
│   │   ├── MensagemTextoRequest.java
│   │   ├── ProrrogarTarefaRequest.java
│   │   ├── ResponderMensagemAdminRequest.java
│   │   ├── ResponderMensagemIaRequest.java
│   │   └── SugerirPrazoRequest.java
│   ├── TarefaDTO.java
│   ├── PessoaDTO.java
│   └── DepartamentoDTO.java
├── scheduler/
│   └── LembreteTarefaScheduler.java
└── DesafioApplication.java

src/main/resources/
├── application.properties
├── db/migration/                              # Scripts SQL versionados (Flyway)
│   ├── V1__schema_inicial.sql
│   └── V2__indices_performance.sql
└── META-INF/spring.factories                  # Registro do DatabaseUrlEnvironmentPostProcessor

src/test/
├── java/com/desafio/
│   ├── DesafioApplicationTests.java
│   ├── config/
│   │   ├── DatabaseUrlEnvironmentPostProcessorTest.java
│   │   └── RateLimitAndCorrelationFilterTest.java
│   └── controllers/
│       ├── AiControllerTest.java
│       ├── DepartamentoControllerTest.java
│       ├── HealthControllerTest.java
│       └── TarefaControllerPaginationTest.java
└── resources/application.properties           # Configuração de testes com H2 em modo PostgreSQL
```

---

## 🏗️ Estrutura do Projeto — Front-end

```
src/app/
├── admin/
│   ├── admin-login/           # Tela de login do admin
│   ├── admin-dashboard/       # Painel principal do admin
│   ├── admin-routing.module.ts
│   └── admin.module.ts
├── usuario/
│   ├── usuario-login/         # Tela de login do usuário
│   ├── usuario-dashboard/     # Painel principal do usuário
│   ├── usuario-routing.module.ts
│   └── usuario.module.ts
├── components/
│   ├── dashboard/             # Dashboard com listas de tarefas/pessoas
│   ├── adicionar-tarefa/      # Formulário de tarefa
│   ├── adicionar-pessoa/      # Formulário de pessoa
│   ├── adicionar-departamento/# Formulário de departamento
│   ├── alocar-pessoa-tarefa/  # Modal de alocação
│   ├── departamento-pessoas/  # Pessoas por departamento
│   ├── dialog-finalizar-tarefa/
│   ├── dialog-pessoa-tarefa/
│   ├── confirmacao-dialog/    # Diálogos de confirmação
│   ├── alert-modal/
│   ├── home-selector/         # Seleção de perfil
│   ├── theme-toggle/          # Toggle dark/light mode
│   └── footer-component/
├── services/
│   ├── auth.service.ts        # Google Sign-In e gestão de tokens
│   ├── tarefa.service.ts
│   ├── pessoa.service.ts
│   ├── departamento.service.ts
│   ├── admin.service.ts
│   ├── usuario.service.ts
│   ├── alocacao.service.ts
│   ├── notification.service.ts
│   ├── loading.service.ts
│   ├── theme.service.ts
│   ├── alert-modal.service.ts
│   ├── dashboard-state.service.ts
│   ├── dashboard-dialog.service.ts
│   ├── pwa.service.ts             # Atualizações do Service Worker e status online/offline
│   ├── pwa.service.spec.ts
│   └── reordenacao.service.ts
├── config/
│   ├── global-error.handler.ts    # ErrorHandler global do Angular
│   └── toast.config.ts
├── interceptors/
│   ├── auth.interceptor.ts        # Injeta JWT em todas as requests
│   ├── error.interceptor.ts       # Tratamento global de 401/403/429/5xx/rede
│   ├── error.interceptor.spec.ts
│   ├── error-context.ts           # Token SKIP_ERROR_TOAST para polling silencioso
│   ├── loading.interceptor.ts
│   └── loading-context.ts
├── shared/
│   └── validators/
│       ├── custom-validators.ts   # naoApenasEspacosValidator
│       └── custom-validators.spec.ts
├── guards/
│   ├── admin.guard.ts
│   └── usuario.guard.ts
├── model/
│   ├── Tarefa.model.ts
│   ├── Pessoa.model.ts
│   └── Departamento.model.ts
└── environments/
    ├── environment.ts         # Dev: apiUrl, googleClientId
    └── environment.prod.ts    # Prod: URLs de produção
```

---

**Versão do Java:** OpenJDK 11 | **IDE:** Spring Tool Suite 4 / IntelliJ IDEA


###### Executar o projeto ####################################################

"C:\Program Files\apache-maven-3.9.12\bin\mvn" clean spring-boot:run

---

## 🤖 Integração com Inteligência Artificial (Anthropic Claude)

Esta aplicação integra a **API da Anthropic (Claude)** para automatizar três operações do sistema de gerenciamento de tarefas. As três features usam **contexto real da tarefa** (departamento, histórico de mensagens, equipe alocada) em vez de depender apenas do texto isolado digitado pelo usuário — isso é o que faz a IA raciocinar sobre o problema em vez de apenas ecoar o que foi digitado.

### Arquitetura da integração

```
Angular (Front-end)
   │
   ├── AdicionarTarefaComponent
   │     ├── POST /ia/gerar-descricao  → Feature 3 (título + departamento)
   │     └── POST /ia/sugerir-prazo    → Feature 2 (título + descrição + departamento)
   │
   └── UsuarioDashboardComponent
         ├── POST /usuario/tarefa/{id}/mensagem    → mensagem direta ao admin
         └── POST /usuario/tarefa/{id}/mensagem/ia → Feature 1 (assistente técnico com memória)

Spring Boot (Back-end)
   │
   ├── AiController        → expõe /ia/** e injeta o departamento nas duas features do formulário
   ├── AnthropicService    → monta prompts (system + user), chama api.anthropic.com e interpreta
   │                          respostas estruturadas (JSON) para prazo/complexidade
   └── TarefaService       → enriquece a Feature 1 com histórico de mensagens da própria tarefa
                              (tarefa.getMensagens()) e com a equipe alocada (tarefa.getAlocacoes())
                              antes de chamar o AnthropicService — sem precisar de nada vindo do front
```

**Modelo utilizado:** `claude-sonnet-5` (modelo Sonnet atual da Anthropic; a versão anterior do projeto usava o snapshot legado `claude-sonnet-4-20250514`).

**Chamada à API:** o corpo da requisição HTTP passou a ser montado com `ObjectMapper` (em vez de `String.format` com escape manual de aspas), o que elimina o risco de JSON quebrado quando o título, a descrição ou a mensagem do usuário contêm aspas, quebras de linha ou caracteres especiais. Cada chamada agora também separa claramente o **system prompt** (papel e regras que a IA deve seguir) do **conteúdo do usuário** (dados da tarefa), e define uma `temperature` adequada ao tipo de resposta: mais baixa (~0.2–0.3) para a estimativa de prazo, que precisa ser consistente, e moderada (~0.6–0.7) para descrição e mensagens, que precisam soar naturais.

---

### Feature 1 — Assistente de mensagens contextual (com memória da conversa)

**Onde:** painel do usuário (`/usuario/dashboard`) → seção de mensagens de cada tarefa  
**Como funciona:** o painel do usuário possui dois caminhos separados. Ao clicar em **"Enviar ao admin"**, o Angular chama `POST /usuario/tarefa/{id}/mensagem`, o `TarefaService.enviarMensagemParaAdmin()` salva a mensagem com `respondida = false` e notifica o administrador para resposta manual. Ao clicar em **"Perguntar a IA"**, o Angular chama `POST /usuario/tarefa/{id}/mensagem/ia` e o `TarefaService.enviarMensagemParaIa()` monta o contexto completo antes de chamar `AnthropicService.gerarRespostaParaMensagem()`:

- **Dados da tarefa:** título, descrição, prazo, departamento e status (como já acontecia antes);
- **Histórico da conversa:** as últimas mensagens já respondidas dessa mesma tarefa (`tarefa.getMensagens()`), formatadas como pares pergunta/resposta, para que a IA não repita informações já dadas e mantenha continuidade entre perguntas de um mesmo colaborador;
- **Equipe alocada:** os nomes das pessoas alocadas na tarefa (`tarefa.getAlocacoes()`), para que a IA possa fazer referência à equipe quando fizer sentido (ex.: "isso pode ser combinado com quem mais está alocado na tarefa").

A resposta da IA é persistida no campo `resposta`, marcada com `respondida = true` e identificada por `adminEmail = "ia-assistente@sistema.com"`, permitindo que o front-end exiba o badge **"Assistente IA"** sem deixar a tela em carregamento infinito. Se a API da IA falhar, uma mensagem de fallback é salva como resposta para encerrar o estado de processamento.

**Horários das mensagens:** `dataCriacao` e `dataResposta` são gravadas em UTC no back-end e formatadas no Angular para `America/Sao_Paulo`.

**Arquivos modificados:**
- `TarefaService.java` — `enviarMensagemParaIa()` passa a montar o histórico da conversa e a lista da equipe alocada antes de chamar o `AnthropicService`
- `AnthropicService.java` — `gerarRespostaParaMensagem()` recebe os novos parâmetros `historicoConversa` e `equipeAlocada`, com o papel da IA movido para um `system prompt` dedicado
- `UserController.java`, `usuario.service.ts`, `usuario-dashboard.component.ts/html/scss` — sem mudança de contrato; a melhoria é totalmente interna ao back-end

---

### Feature 2 — Sugestão de prazo com IA (baseada em complexidade real)

**Onde:** formulário de criação/edição de tarefa (modal `AdicionarTarefaComponent`)  
**Como funciona:** ao clicar em **"Sugerir com IA"**, o Angular chama `POST /ia/sugerir-prazo` enviando **título, descrição e o nome do departamento selecionado**. Em vez de pedir apenas "quantos dias", o `AnthropicService` instrui a IA a primeiro classificar a complexidade da tarefa (`Simples`, `Média`, `Complexa` ou `Muito complexa`) considerando o domínio do departamento, e só então responder em **JSON estruturado**:

```json
{ "dias": 12, "complexidade": "Complexa", "justificativa": "Envolve integração entre múltiplos sistemas" }
```

O back-end faz o parse desse JSON com `ObjectMapper` (com um fallback por regex caso a IA responda fora do formato esperado), calcula `LocalDate.now().plusDays(dias)` e devolve tudo ao front-end — que agora mostra não só a data sugerida, mas também a complexidade percebida e a justificativa, tornando a sugestão auditável em vez de uma "caixa-preta".

**Resposta do endpoint (novo formato):**
```json
{ "diasSugeridos": 12, "prazoSugerido": "2026-09-20", "complexidade": "Complexa", "justificativa": "Envolve integração entre múltiplos sistemas" }
```

**Arquivos modificados/criados:**
- `AiController.java` — `/ia/sugerir-prazo` passa a aceitar `departamento` no corpo e a devolver `complexidade`/`justificativa`
- `AnthropicService.java` — `sugerirPrazoEmDias()` evolui para `sugerirPrazoDetalhado()`, com prompt de raciocínio por complexidade e saída em JSON
- `ia.service.ts` — `sugerirPrazo()` envia o departamento e o tipo `SugerirPrazoResponse` ganha `complexidade` e `justificativa`
- `adicionar-tarefa.component.ts` — `sugerirPrazoComIA()` resolve o nome do departamento selecionado e exibe complexidade/justificativa na mensagem de feedback
- `adicionar-tarefa.component.html`/`.scss` — sem mudança estrutural obrigatória; o texto adicional aparece no bloco `.ia-feedback` já existente

---

### Feature 3 — Geração automática de descrição (contextual, não repete o título)

**Onde:** formulário de criação/edição de tarefa (modal `AdicionarTarefaComponent`)  
**Como funciona:** ao clicar em **"Gerar com IA"**, o Angular chama `POST /ia/gerar-descricao` enviando o **título e o departamento selecionado**. O prompt foi reescrito para instruir a IA a interpretar o domínio da tarefa a partir do departamento e do título — em vez de apenas reformular o título — cobrindo em 2 a 3 frases: o que precisa ser feito, o contexto/domínio técnico envolvido e o critério de conclusão esperado. É explicitamente proibido que a IA apenas repita o título literalmente.

O back-end também passou a **validar a resposta da IA**: se a chave da API não estiver configurada, a chamada falhar, ou a resposta vier vazia/idêntica ao título, o endpoint devolve `"gerado": false` junto de uma descrição de fallback — o front-end usa esse campo para mostrar um aviso real ("⚠️ IA indisponível, escreva a descrição manualmente") em vez de exibir "✅ Descrição gerada com sucesso" para um texto que é só o título repetido.

**Resposta do endpoint (novo formato):**
```json
{ "descricao": "Implementar o módulo de upload de arquivos com validação de tipo e tamanho...", "gerado": true }
```

**Arquivos modificados/criados:**
- `AiController.java` — `/ia/gerar-descricao` passa a aceitar `departamento` e a devolver `gerado`
- `AnthropicService.java` — `gerarDescricao()` recebe `departamento`, usa `system prompt` dedicado e valida se a saída não é apenas o título repetido
- `ia.service.ts` — `gerarDescricao()` envia o departamento e o tipo `GerarDescricaoResponse` ganha `gerado: boolean`
- `adicionar-tarefa.component.ts` — `gerarDescricaoComIA()` resolve o nome do departamento selecionado e trata `gerado === false` como aviso, não sucesso
- `adicionar-tarefa.component.html`/`.scss` — sem mudança estrutural obrigatória

---

### Configuração da API Key

A chave da Anthropic é lida via variável de ambiente. Configure-a no Render (ou `.env` local):

```
ANTHROPIC_API_KEY=sk-ant-...
```

No `application.properties`, adicione:

```properties
# =============================================
# ANTHROPIC (Claude AI)
# =============================================
anthropic.api.key=${ANTHROPIC_API_KEY:}
```

Obtenha sua chave em: https://console.anthropic.com

> **Nota de segurança:** a chave nunca deve ser commitada no repositório. O campo `anthropic.api.key` usa `:` como fallback vazio, então a aplicação sobe normalmente mesmo sem a variável — apenas as funcionalidades de IA retornam respostas de fallback, agora sinalizadas explicitamente (`gerado: false`) para o front-end não confundir fallback com sucesso.

---

### Novos arquivos criados

| Arquivo | Camada | Propósito |
|---|---|---|
| `AnthropicService.java` | Back-end | Chamadas HTTP para a API da Anthropic, com system prompt, temperature por caso de uso e parsing de JSON estruturado |
| `AiController.java` | Back-end | Endpoints REST `/ia/**` |
| `HealthController.java` | Back-end | Endpoints públicos `/` e `/health` para health check em produção (Render/Docker) |
| `DatabaseUrlEnvironmentPostProcessor.java` | Back-end | Normalização automática de `DATABASE_URL` / `JDBC_DATABASE_URL` para JDBC com SSL |
| `META-INF/spring.factories` | Back-end | Registro do `DatabaseUrlEnvironmentPostProcessor` na inicialização do Spring Boot |
| `src/test/resources/application.properties` | Back-end (Testes) | Perfil H2 em modo PostgreSQL para execução isolada dos testes |
| `DatabaseUrlEnvironmentPostProcessorTest.java` | Back-end (Testes) | Testes unitários de conversão da URL do PostgreSQL |
| `HealthControllerTest.java` | Back-end (Testes) | Testes `MockMvc` garantindo acesso público em `/` e `/health` |
| `SwaggerConfig.java` | Back-end | Configuração OpenAPI 3 / Swagger UI com autenticação `BearerAuth` |
| `CacheConfig.java` | Back-end | Cache em memória com Caffeine (`departamentos` e `departamentosComQuantidade`) |
| `CorrelationIdFilter.java` | Back-end | Filtro para propagação/geração de `X-Correlation-Id` e registro no MDC SLF4J |
| `RateLimitFilter.java` | Back-end | Rate limiting via Bucket4j nos endpoints `/ia/**` e `*/mensagem/ia` |
| `view/request/*.java` (7 DTOs) | Back-end | DTOs de entrada com anotações Bean Validation (`@NotBlank`, `@Size`) |
| `db/migration/V1__schema_inicial.sql` & `V2__indices_performance.sql` | Back-end | Scripts SQL versionados com Flyway |
| `RateLimitAndCorrelationFilterTest.java`, `AiControllerTest.java`, `TarefaControllerPaginationTest.java` | Back-end (Testes) | Testes de filtros, validação Bean Validation, endpoints de IA e paginação |
| `.github/workflows/ci.yml` | Back-end (CI) | Pipeline GitHub Actions para Java 11/17 (`mvn test` + JaCoCo + `package`) |
| `ia.service.ts` | Front-end | Service Angular para Features 2 e 3 |
| `error.interceptor.ts` & `error-context.ts` | Front-end | Tratamento global de erros HTTP (`401`/`403`/`429`/`5xx`/rede) e token `SKIP_ERROR_TOAST` |
| `global-error.handler.ts` | Front-end | `ErrorHandler` global para exceções não tratadas no cliente |
| `custom-validators.ts` | Front-end | Validador `naoApenasEspacosValidator` para formulários reativos |
| `error.interceptor.spec.ts`, `ia.service.spec.ts`, `custom-validators.spec.ts` | Front-end (Testes) | Suíte de testes unitários Karma/Jasmine |
| `.prettierrc` & `.github/workflows/ci.yml` | Front-end (Qualidade/CI) | Padronização de código e pipeline CI com build de produção e `ChromeHeadless` |
| `src/manifest.webmanifest` & `ngsw-config.json` | Front-end (PWA) | Manifesto Web App (`TaskFlow`, modo `standalone`) e configuração de cache do Service Worker |
| `src/assets/icons/icon-*.png` (`72x72` a `512x512`) | Front-end (PWA) | Conjunto de ícones PWA (`any` e `maskable`) gerados no tema visual da aplicação |
| `pwa.service.ts` & `pwa.service.spec.ts` | Front-end (PWA) | Gerenciamento de atualizações (`SwUpdate`) e estado `online`/`offline` com testes unitários |

### Arquivos modificados

| Arquivo | Modificação |
|---|---|
| `Dockerfile` | Atualizado para `maven:3.9-eclipse-temurin-17` + `eclipse-temurin:17-jre` e flags de memória de container (`-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0`) |
| `pom.xml` | Atualizado Lombok para `1.18.36`, adicionados `spring-boot-starter-actuator`, `spring-boot-starter-validation`, `spring-boot-starter-cache`, `caffeine`, `flyway-core`, `springdoc-openapi-ui`, `resilience4j-retry`, `bucket4j-core`, `jacoco-maven-plugin`, `h2` (test) e `spring-security-test` (test) |
| `SecurityConfig.java` | Liberadas rotas públicas de health check e Swagger/OpenAPI (`/swagger-ui/**`, `/v3/api-docs/**`), registro do `RateLimitFilter` e proteção nula/case-insensitive para `adminEmail` |
| `GlobalExceptionHandler.java` | Adicionado tratamento de `MethodArgumentNotValidException` retornando `400 Bad Request` com mapa `campos` |
| `DatabaseSchemaMaintenance.java` | Alterado de `@PostConstruct` para `@EventListener(ApplicationReadyEvent.class)` |
| `LembreteTarefaScheduler.java` | Adicionado `@Transactional` para evitar `LazyInitializationException` |
| `TarefaRepository.java` | Adicionados `LEFT JOIN FETCH` e `DISTINCT` nas consultas de lembretes e tarefas vencidas |
| `DepartamentoControllerTest.java` | Configurado com `@Import(SecurityConfig.class)` e `@WithMockUser(roles = "USER")` |
| `AnthropicService.java` | Prompts contextuais, parsing JSON, Resilience4j `Retry` com backoff exponencial e métricas Micrometer (`ia.requests.total` / `ia.requests.fallback`) |
| `AiController.java` | `/ia/gerar-descricao`, `/ia/sugerir-prazo` e `/ia/responder-mensagem` com DTOs validados (`@Valid`) e anotações OpenAPI |
| `AdminController.java` & `UserController.java` | Uso de DTOs de request validados com `@Valid` e anotações OpenAPI (`@Tag`, `@Operation`) |
| `TarefaController.java` & `TarefaService.java` | Novo endpoint paginado `GET /tarefas/paginadas` (`Page<TarefaDTO>`); histórico e equipe alocada no fluxo de IA |
| `DepartamentoService.java` | Cache em memória com `@Cacheable` e `@CacheEvict`/`@Caching` nas mutações |
| `app.module.ts` | Registro de `ErrorInterceptor`, `GlobalErrorHandler` e `ServiceWorkerModule` (`ngsw-worker.js` em produção) |
| `app.component.ts` | Inicialização do `PwaService` e banner acessível de modo offline |
| `angular.json` & `package.json` | Adicionado `@angular/service-worker`, `src/manifest.webmanifest` nos assets e `serviceWorker: true` / `ngswConfigPath` no build de produção |
| `src/index.html` | Meta tags PWA (`theme-color`, `apple-mobile-web-app-capable`), `<link rel="manifest">`, `apple-touch-icon` e `<noscript>` |
| `admin.service.ts` | Uso de `SKIP_ERROR_TOAST` e `SKIP_LOADING` via `silentContext` nas requisições de polling |
| `ia.service.ts` | `gerarDescricao()` e `sugerirPrazo()` enviam o departamento selecionado e tratam os novos campos da resposta |
| `usuario.service.ts` | Chama `/mensagem` ou `/mensagem/ia` conforme o botão escolhido |
| `adicionar-tarefa.component.ts/html/scss` | Botões de IA, feedback acessível (`aria-live="polite"`) e validador `naoApenasEspacosValidator` |
| `admin-dashboard.component.ts/html` | Polling reativo com `interval(30000)` + `takeUntil`, `trackById`, atributos ARIA e formatação de datas em `America/Sao_Paulo` |
| `usuario-dashboard.component.ts/html/scss` | Polling reativo com `timer(30000, 30000)` + `takeUntil`, `trackById`, atributos ARIA e bolha de resposta IA |
| `.browserslistrc` | Exclusão dos ranges `safari 18.5-18.6` e `ios_saf 18.5-18.7` para compatibilidade com o `esbuild` do Angular 13 |
| `application.properties` | Propriedades de Flyway, SpringDoc/Swagger, Actuator (`health,info,metrics`), Anthropic, rate limit (`rate-limit.ia.*`) e fallbacks seguros |

[![My Skills](https://skillicons.dev/icons?i=java)](https://skillicons.dev)
