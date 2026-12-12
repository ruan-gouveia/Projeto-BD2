---
type: architecture
title: Arquitetura do Sistema
description: Organização em camadas, módulos Java, configurações transversais e fluxo de requisições síncronas, cacheadas e assíncronas.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw
sources:
  - src/main/java/br/edu/ifpb/es/daw/BadPlayApplication.java
  - src/main/java/br/edu/ifpb/es/daw/config/AsyncConfig.java
  - src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java
  - src/main/java/br/edu/ifpb/es/daw/config/CacheNames.java
  - src/main/java/br/edu/ifpb/es/daw/config/DataSeeder.java
  - src/main/java/br/edu/ifpb/es/daw/exception/GlobalExceptionHandler.java
  - src/main/java/br/edu/ifpb/es/daw/controller/FilmeController.java
  - src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java
  - src/main/java/br/edu/ifpb/es/daw/controller/HistoricoController.java
  - src/main/java/br/edu/ifpb/es/daw/service/HistoricoService.java
  - src/main/resources/application.properties
tags:
  - arquitetura
  - spring-boot
  - camadas
  - fluxo-requisicao
timestamp: 2026-12-08T14:35:00-03:00
---

# Arquitetura do Sistema

> **Status:** `implementado` (arquitetura monolítica REST em camadas no Spring Boot).

## 1. Visão de Módulos e Pacotes

Todo o código Java reside sob `br.edu.ifpb.es.daw` (fonte: inspeção de `src/main/java/br/edu/ifpb/es/daw/`):

| Pacote | Quantidade | Responsabilidade |
|---|---|---|
| `controller` | 14 classes | Exposição REST (`/api/*`), validação Bean Validation (`@Valid`), anotações OpenAPI (`@Tag`, `@Operation`), `@CrossOrigin(origins = "*")`. |
| `dto` | 28 records | Contratos imutáveis de entrada (`*RequestDTO`) e saída (`*ResponseDTO`), incluindo `FilmesPageResponseDTO` para paginação serializável em Redis. |
| `service` | 14 classes | Regras de negócio, fronteiras transacionais (`@Transactional`), cache (`@Cacheable`/`@Caching` em `FilmeService`), bloqueio otimista (`FilmeService`, `SerieService`) e execução assíncrona (`HistoricoService`). |
| `repository` | 14 interfaces | Acesso ao banco via Spring Data `JpaRepository` com queries derivadas, `@EntityGraph` e `@Modifying @Query`. |
| `entities` | 14 entidades + 1 enum | Mapeamento ORM JPA/Hibernate (`@Entity`), herança `JOINED` em `Conteudo`, `@Version` para controle de concorrência otimista. |
| `config` | 4 classes | `AsyncConfig` (pool `historicoExecutor`), `CacheConfig` (`RedisCacheManager`, TTL com jitter, `CacheErrorHandler`), `CacheNames` (constantes de cache) e `DataSeeder` (arquivo vazio). |
| `exception` | 3 classes | `GlobalExceptionHandler` (`@RestControllerAdvice`), `RecursoNaoEncontradoException` (404) e `ConflitoDeEdicaoException` (409). |
| `util` / raiz | 3 classes | `BadPlayApplication` (`@SpringBootApplication`, `@EnableAsync`), `DawException` e `Util` (legados não utilizados pela API). |

### Outros diretórios relevantes no repositório
- `sql/`: scripts DDL, políticas RLS e trigger de autenticação do Supabase (ver [rls-seguranca.md](./rls-seguranca.md)). **Não são executados automaticamente pelo Spring Boot.**
- `scripts/`: `testes.sh` e `README.md` para testes E2E via `curl`.
- `Esquemas/`: diagramas conceituais, relacionais e Supabase em PNG.
- `docs/`: relatório original e esta LLM Wiki (`docs/raw/` e `docs/wiki/`).

## 2. Fluxo de uma Requisição

A API possui três padrões distintos de fluxo conforme o tipo de operação (fontes: `FilmeController.java`, `FilmeService.java`, `SerieService.java`, `HistoricoController.java`, `HistoricoService.java`, `GlobalExceptionHandler.java`):

```mermaid
flowchart TD
    Client["Cliente HTTP (REST / Swagger)"] --> Controller["Controller (@RestController + @Valid)"]
    Controller -->|Erro de validação| GEH["GlobalExceptionHandler (400 / 404 / 409)"]

    Controller -->|GET /api/filmes ou /api/filmes/id| Cache{"Redis Cache-Aside (badplay:*)"}
    Cache -->|Hit| Client
    Cache -->|Miss / Redis fora| ServiceSync["Service (@Transactional)"]
    Cache -.->|Erro Redis: log WARN| ServiceSync

    Controller -->|CRUD Síncrono e PUT Catálogo| ServiceSync
    ServiceSync --> Repo["Spring Data JPA Repository"]
    Repo --> PG[("PostgreSQL 17")]
    ServiceSync -->|Mutação em Filmes pós-COMMIT| Evict["Evict Redis (.transactionAware)"]
    ServiceSync -->|Conflito @Version / versao| GEH

    Controller -->|POST /api/historico| Async["HistoricoService.@Async('historicoExecutor')"]
    Controller -->|Resposta imediata HTTP 202| Client
    Async --> Pool["ThreadPool historico-async-* (fila 500)"]
    Pool --> Repo
```

### 2.1 Fluxo CRUD Síncrono Padrão
1. O `Controller` recebe o JSON e dispara `@Valid` sobre o `*RequestDTO`. Falhas de validação são convertidas em `HTTP 400` (`Map<campo, mensagem>`) por `GlobalExceptionHandler.handleValidationExceptions`.
2. O `Service` executa regras de negócio dentro de `@Transactional` (para escritas) e invoca os `Repository` correspondentes.
3. Em edições de `Filme` e `Serie`, aplica-se o controle de versão otimista ([bloqueio-otimista.md](./bloqueio-otimista.md)): ausência de `versao` gera `400`, divergência ou `ObjectOptimisticLockingFailureException` gera `409 Conflict`.
4. Entidades são convertidas em `*ResponseDTO` (Java `record`) antes de retornar ao cliente.

### 2.2 Fluxo de Leitura com Cache-Aside (`GET /api/filmes`, `GET /api/filmes/{id}`)
1. `FilmeService` intercepta via `@Cacheable(..., sync = true)` e consulta o Redis (`CacheConfig.java`).
2. Em *cache hit*, o JSON tipado é desserializado diretamente em `FilmeResponseDTO` ou `FilmesPageResponseDTO`, sem tocar no PostgreSQL.
3. Em *cache miss* (ou erro no Redis tratado silenciosamente por `CacheErrorHandler`), executa-se a consulta JPA dentro de `@Transactional(readOnly = true)` e popula-se o Redis com TTL + jitter de ±10%.
4. Se o filme não existir, `FilmeService.buscarPorId` retorna `FilmeResponseDTO.AUSENTE` (sentinela cacheado contra *cache penetration*), e `FilmeController` traduz `dto.idConteudo() == null` em `RecursoNaoEncontradoException` (`404`).
5. Detalhes completos em [cache-redis.md](./cache-redis.md).

### 2.3 Fluxo Assíncrono (`POST /api/historico`)
1. `HistoricoController.registrar` valida o `HistoricoRequestDTO` (`@Valid`), dispara `historicoService.registrar(dto)` (`@Async("historicoExecutor")`) e retorna imediatamente **`202 Accepted`** sem tocar no banco.
2. Uma thread `historico-async-*` (core=2, max=4, queue=500, `CallerRunsPolicy`, shutdown gracioso de 10s conforme `AsyncConfig.java`) abre transação, busca usuário/conteúdo e faz upsert do histórico.
3. Erros na execução assíncrona (banco indisponível, IDs inexistentes) são capturados, logados em `WARN` e não propagados ao cliente.
4. Detalhes completos em [acid-cap.md](./acid-cap.md).

## 3. Tratamento Global de Exceções

Fonte: `src/main/java/br/edu/ifpb/es/daw/exception/GlobalExceptionHandler.java`.

| Exceção | HTTP Status | Corpo retornado |
|---|---|---|
| `MethodArgumentNotValidException` | `400 Bad Request` | `{ "<campo>": "<mensagem>" }` |
| `IllegalArgumentException` | `400 Bad Request` | `{ "erro": "<mensagem>" }` |
| `RecursoNaoEncontradoException` | `404 Not Found` | `{ "erro": "<mensagem>" }` |
| `ConflitoDeEdicaoException` | `409 Conflict` | `{ "erro": "<mensagem>" }` |
| `ObjectOptimisticLockingFailureException` | `409 Conflict` | `{ "erro": "Conflito de edição: outro administrador já atualizou este conteúdo. Recarregue os dados e tente novamente." }` |

## 4. Segurança e Limitações Arquiteturais Atuais

Fonte: inspeção de `pom.xml` e `src/main/java/br/edu/ifpb/es/daw/controller/*.java`.
- **Sem autenticação/autorização na API Java:** não há `spring-boot-starter-security`, JWT nem integração com Supabase Auth no back-end.
- **CORS irrestrito:** todos os 14 controllers declaram `@CrossOrigin(origins = "*")`.
- **Senhas em texto puro:** `UsuarioService.salvar` e `AdministradorService.salvar/atualizar` gravam `dto.senha()` diretamente sem hash.
- **Migrações:** não há Flyway ou Liquibase; o schema local é mantido por `spring.jpa.hibernate.ddl-auto=update` (`application.properties`).

## Páginas Relacionadas
- [Visão Geral](./visao-geral.md)
- [Modelo de Dados](./modelo-de-dados.md)
- [Catálogo de Endpoints](./endpoints.md)
- [Cache Aside com Redis](./cache-redis.md)
- [ACID, CAP e PACELC](./acid-cap.md)
- [Bloqueio Otimista](./bloqueio-otimista.md)
