---
type: topic
title: ACID, Teorema CAP, PACELC e Histórico Assíncrono
description: Garantias transacionais do PostgreSQL/Spring, divisão CP (catálogo) vs. AP (histórico assíncrono e cache Redis) e análise PACELC.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw/service/HistoricoService.java
sources:
  - docs/raw/relatorio-projeto-bd2.md
  - src/main/java/br/edu/ifpb/es/daw/BadPlayApplication.java
  - src/main/java/br/edu/ifpb/es/daw/config/AsyncConfig.java
  - src/main/java/br/edu/ifpb/es/daw/controller/HistoricoController.java
  - src/main/java/br/edu/ifpb/es/daw/service/HistoricoService.java
  - src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java
  - src/main/java/br/edu/ifpb/es/daw/service/SerieService.java
  - scripts/testes.sh
  - docker-compose.yml
tags:
  - acid
  - cap
  - pacelc
  - async
  - historico
  - transacoes
timestamp: 2026-12-09T21:13:00-03:00
---

# ACID, Teorema CAP, PACELC e Histórico Assíncrono

> **Status:** `implementado`
> - **Núcleo relacional ACID + Catálogo CP + Histórico Assíncrono AP + Cache Redis AP:** `implementado` neste repositório e validado por `scripts/testes.sh`.
> - **Componente Object Storage (AP):** `implementado` nos repositórios externos de DAW III ([badplay-backend](https://github.com/ruan-gouveia/badplay-backend) e [badplay-frontend](https://github.com/ruan-gouveia/badplay-frontend); ver [object-storage.md](./object-storage.md)).

## 1. Garantias ACID no Núcleo Relacional (PostgreSQL + Spring)

Fontes: `docs/raw/relatorio-projeto-bd2.md` (seções 2.6.1–2.6.4), `FilmeService.java`, `SerieService.java`, `HistoricoService.java`, `docker-compose.yml`.

### Atomicidade (A)
- Escritas multi-tabela ocorrem dentro de métodos anotados com `@Transactional`.
- Exemplo: `FilmeService.salvar()` grava em `tb_conteudo`, `tb_filme` (herança `JOINED`) e `tb_conteudo_genero` na mesma transação; em falha (ex.: `idAdministrador` inexistente ou erro de banco), o rollback desfaz todas as inserções.
  - **Validação de gêneros:** `GeneroService.buscarEntidadesPorIds()` compara os IDs únicos solicitados com os encontrados. Se faltar algum, lança `IllegalArgumentException` com os IDs ausentes; o handler global responde `400 Bad Request`. Como a validação é chamada dentro de operações `@Transactional` de filmes e séries, a transação é revertida.

### Consistência (C)
- **Camada do banco:** constraints geradas pelo Hibernate (`ddl-auto=update`) e aplicadas pelo PostgreSQL: FKs, `NOT NULL` (`tb_conteudo.titulo`, `tb_usuario.email`, etc.) e `UNIQUE` (`tb_usuario.email`, `tb_administrador.email`, `tb_genero.nome`).
- **Camada da aplicação:** `@Valid` nos DTOs e controle de versão (`versao` em `tb_conteudo`) impedindo sobrescrita silenciosa no catálogo ([bloqueio-otimista.md](./bloqueio-otimista.md)).

### Isolamento (I)
- Nível padrão do PostgreSQL: **`READ COMMITTED`**.
- Para evitar *lost update* (atualização perdida) no catálogo sem travas pessimistas durante a leitura, o projeto aplica **bloqueio otimista** com `@Version` em `Conteudo.java` (detalhado em [bloqueio-otimista.md](./bloqueio-otimista.md)).

### Durabilidade (D)
- **Operações síncronas:** garantidas pelo WAL (*Write-Ahead Log*) do PostgreSQL com `synchronous_commit = on` (padrão) e persistidas no volume Docker `badplay_badplay-pgdata` (`/var/lib/postgresql/data` em `docker-compose.yml`).
- **Exceção deliberada (`POST /api/historico`):** o endpoint responde `202 Accepted` antes do `COMMIT`. A tarefa fica em fila **em memória** (`queueCapacity = 500` em `AsyncConfig.java`). Em *shutdown* gracioso, `setWaitForTasksToCompleteOnShutdown(true)` aguarda até **10 segundos**; em queda abrupta do processo, eventos pendentes na fila são perdidos.

## 2. Escolhas do Teorema CAP por Operação

Fontes: `docs/raw/relatorio-projeto-bd2.md` (seção 2.6.5), `FilmeService.java`, `SerieService.java`, `HistoricoController.java`, `HistoricoService.java`, `CacheConfig.java`.

| Componente / Operação | Escolha CAP | Status no Código | Comportamento Verificado |
|---|---|---|---|
| Catálogo (`PUT /api/filmes/{id}`, `PUT /api/series/{id}`) | **CP** (Consistência) | `implementado` | Aguarda `COMMIT` (`saveAndFlush`); retorna `200` com versão incrementada ou `409 Conflict`; falha se o banco estiver fora. |
| Histórico (`POST /api/historico`) | **AP** (Disponibilidade) | `implementado` | Retorna `202 Accepted` imediatamente sem consultar o banco; persistência ocorre na thread `historico-async-*`. |
| Cache de leitura Redis (`GET /api/filmes*`) | **AP** (Disponibilidade) | `implementado` | TTL 5–15 min (±10%); se Redis cair, `CacheErrorHandler` loga `WARN` e segue no PostgreSQL ([cache-redis.md](./cache-redis.md)). |
| Object Storage (Cloudflare R2) | **AP** (Disponibilidade) | `implementado` (repo DAW III) | Implementado com MinIO SDK + Cloudflare R2 CDN em `ruan-gouveia/badplay-backend` e `badplay-frontend` ([object-storage.md](./object-storage.md)). |

## 3. Implementação da Escrita Assíncrona do Histórico (AP / PACELC-EL)

Fontes: `BadPlayApplication.java`, `AsyncConfig.java`, `HistoricoController.java`, `HistoricoService.java`.

1. **Habilitação:** `@EnableAsync` em `BadPlayApplication.java`.
2. **Pool dedicado (`AsyncConfig.java`):** bean `historicoExecutor` (`ThreadPoolTaskExecutor`):
   - `corePoolSize = 2`, `maxPoolSize = 4`, `queueCapacity = 500`
   - `threadNamePrefix = "historico-async-"`
   - `rejectedExecutionHandler = CallerRunsPolicy`
   - `waitForTasksToCompleteOnShutdown = true`, `awaitTerminationSeconds = 10`
3. **Controller (`HistoricoController.java`):** `POST /api/historico` valida apenas `@NotNull` de `idConteudo` e `idUsuario`, chama `historicoService.registrar(dto)` e devolve `ResponseEntity.accepted().build()` (**HTTP 202**).
4. **Service (`HistoricoService.java`):** `@Async("historicoExecutor")` + `@Transactional`:
   - Busca `Usuario` e `Conteudo` na thread assíncrona (não bloqueia nem falha a requisição HTTP se o PostgreSQL estiver fora do ar).
   - Realiza **upsert** por `(idUsuario, idConteudo)` via `findByUsuario_IdAndConteudo_Id`, atualizando `timestamp` truncado para segundos (`ChronoUnit.SECONDS`).
   - Qualquer exceção (inclusive usuário/conteúdo inexistente ou banco indisponível) é capturada em `catch (Exception e)` e registrada apenas em log `WARN` (`"Falha ao registrar histórico (async): ..."`).

## 4. Análise PACELC

Fonte: `docs/raw/relatorio-projeto-bd2.md` (seção 2.6.6).

- **Catálogo (`PA/EC` -> `PC/EC`):** sob partição prefere **Consistência (C)**; em operação normal prefere **Consistência (C)** mesmo pagando a latência do `COMMIT` e conflitos `409`.
- **Histórico (`PA/EL`):** sob partição prefere **Disponibilidade (A)**; em operação normal prefere **baixa Latência (L)** (`202 Accepted` imediato, consistência eventual) em vez de esperar o `INSERT` no PostgreSQL. Não há transação distribuída (2PC); a gravação é *best-effort*.

## 5. Evidências de Teste (`scripts/testes.sh`)

Fontes: `scripts/testes.sh`, `scripts/README.md`, `docs/raw/relatorio-projeto-bd2.md` (seção 2.6.7).

O script `scripts/testes.sh` valida (cenários 7 e 8):
- `POST /api/historico` retorna `HTTP 202` com baixa latência (157 ms registrado no relatório; ~220 ms com PostgreSQL parado segundo a seção 2.6.5).
- Após `sleep 2`, `GET /api/historico/usuario/{id}` retorna `HTTP 200` com o registro persistido.

## Páginas Relacionadas
- [Bloqueio Otimista](./bloqueio-otimista.md)
- [Cache Aside com Redis](./cache-redis.md)
- [Arquitetura](./arquitetura.md)
- [Catálogo de Endpoints](./endpoints.md)
