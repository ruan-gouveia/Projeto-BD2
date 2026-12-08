---
type: topic
title: Cache Aside com Redis e Spring Boot
description: Implementação completa de cache distribuído em memória para o catálogo de filmes com TTL com jitter, anti-stampede, cache negativo e fallback gracioso.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java
sources:
  - src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java
  - src/main/java/br/edu/ifpb/es/daw/config/CacheNames.java
  - src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java
  - src/main/java/br/edu/ifpb/es/daw/controller/FilmeController.java
  - src/main/java/br/edu/ifpb/es/daw/dto/FilmeResponseDTO.java
  - src/main/java/br/edu/ifpb/es/daw/dto/FilmesPageResponseDTO.java
  - docker-compose.yml
  - src/main/resources/application.properties
  - docs/raw/relatorio-projeto-bd2.md
tags:
  - redis
  - cache-aside
  - spring-cache
  - filmes
  - cap-ap
timestamp: 2026-12-08T14:20:00-03:00
---

# Cache Aside com Redis e Spring Boot

> **Status:** `implementado` — totalmente operacional para **Filmes** (`GET /api/filmes` e `GET /api/filmes/{id}`).  
> **Escopo real no código:** não aplicado a `SerieService`, `ConteudoService` nem a outros recursos.

## 1. Infraestrutura Redis (`docker-compose.yml` e `application.properties`)

- **Container:** `badplay-redis` usando imagem `redis:7-alpine`, exposto somente em loopback (`127.0.0.1:6379:6379`).
- **Modo estritamente volátil:** `--save "" --appendonly no` (sem RDB/AOF em disco).
- **Política de memória:** `--maxmemory 256mb --maxmemory-policy allkeys-lru`.
- **Healthcheck:** `redis-cli ping` a cada 10s.
- **Cliente Spring Boot (`application.properties`):** host `localhost`, porta `6379`, `timeout=2s`, `connect-timeout=2s`, `spring.data.redis.repositories.enabled=false` e `logging.level.org.springframework.cache=TRACE` (para observar hit/miss no console).

## 2. Configuração do `RedisCacheManager` (`CacheConfig.java` e `CacheNames.java`)

- **`@EnableCaching`** habilita o proxy Spring Cache; `CacheConfig` implementa `CachingConfigurer` apenas para registrar um `CacheErrorHandler` customizado, enquanto o `RedisCacheManager` é exposto como `@Bean`.
- **Prefixo:** `badplay:` (`prefixCacheNameWith("badplay:")`).
- **Serialização JSON tipada:** `Jackson2JsonRedisSerializer` configurado por classe (`FilmeResponseDTO.class` e `FilmesPageResponseDTO.class`) com `ObjectMapper` próprio (`JavaTimeModule` registrado e `WRITE_DATES_AS_TIMESTAMPS` desabilitado). Sempre serializa DTOs (Java `record`), evitando proxies Hibernate/LAZY e limitações de `GenericJackson2JsonRedisSerializer` com classes `final`.
- **TTL com Jitter (±10%):** função `comJitter(Duration base, double pct)` sorteia variação aleatória com `ThreadLocalRandom` para evitar expiração sincronizada em massa.
- **Nulls desabilitados:** `disableCachingNullValues()` (compensado pelo sentinela explícito `FilmeResponseDTO.AUSENTE`).
- **Consciência transacional:** `.transactionAware()` adia evictions até o `COMMIT` da transação no PostgreSQL.
- **Degradação graciosa (`CacheErrorHandler`):** erros de `get`, `put`, `evict` ou `clear` são logados em `WARN` sem interromper a requisição, permitindo fallback transparente para o PostgreSQL.

## 3. Caches Ativos e Regras de Invalidação

Fontes: `CacheNames.java`, `CacheConfig.java`, `FilmeService.java`, `FilmeController.java`.

| Cache / Padrão de Chave | Tipo Serializado | TTL Base (±10%) | Método `@Cacheable` | Invalidação (`@Caching(evict=...)`) |
|---|---|---|---|---|
| `badplay:filmes::<id>` | `FilmeResponseDTO` | **15 min** | `FilmeService.buscarPorId(Long id)` (`sync = true`) | `salvar` (`key = "#result.idConteudo()"`), `atualizar` (`key = "#id"`), `deletar` (`key = "#id"`) |
| `badplay:filmes-lista::<page>:<size>:<sort>` | `FilmesPageResponseDTO` | **5 min** | `FilmeService.listarTodos(Pageable)` (`sync = true`) | `salvar`, `atualizar`, `deletar` (`allEntries = true`) |

## 4. Proteções Implementadas

1. **Anti-Cache Stampede (`sync = true`):** serializa chamadas concorrentes na JVM para uma mesma chave em *cache miss*, evitando múltiplos `SELECT` simultâneos ao PostgreSQL (`FilmeService.java`).
2. **Anti-Cache Penetration (Cache Negativo com Sentinela):** quando o ID não existe no banco, `FilmeService.buscarPorId` retorna `FilmeResponseDTO.AUSENTE` (campos nulos + lista vazia), armazenado no Redis mesmo com `disableCachingNullValues()`. O `FilmeController.buscarPorId` detecta `dto.idConteudo() == null` e lança `RecursoNaoEncontradoException` (`HTTP 404`). Ao salvar um novo filme, o evict em `#result.idConteudo()` remove qualquer sentinela prévio.
3. **Paginação Serializável:** `FilmesPageResponseDTO` encapsula `content`, `number`, `size`, `totalElements` e `totalPages`, contornando o fato de `org.springframework.data.domain.Page` ser interface sem construtor padrão para Jackson.

## 5. Relação com CAP

Fonte: `docs/raw/relatorio-projeto-bd2.md` (seções 2.4 e 2.6.5).  
A camada de cache adota perfil **AP**: prioriza disponibilidade e baixa latência (inclusive degradando para o PostgreSQL se o Redis cair), tolerando inconsistência temporária até o vencimento do TTL caso uma invalidação falhe.

## Páginas Relacionadas
- [Arquitetura](./arquitetura.md)
- [Catálogo de Endpoints](./endpoints.md)
- [ACID, CAP e PACELC](./acid-cap.md)
- [Escalabilidade de Banco de Dados](./escalabilidade.md)
