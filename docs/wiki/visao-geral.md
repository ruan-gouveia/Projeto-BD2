---
type: overview
title: Visão Geral — BadPlay
description: Minimundo, equipe, stack tecnológica verificada no código e instruções de execução do projeto BadPlay.
status: implementado
resource: pom.xml
sources:
  - README.md
  - docs/raw/relatorio-projeto-bd2.md
  - pom.xml
  - docker-compose.yml
  - src/main/resources/application.properties
  - src/main/resources/application-local.properties
  - scripts/README.md
tags:
  - visao-geral
  - minimundo
  - stack
  - execucao
timestamp: 2026-12-08T14:48:00-03:00
---

# Visão Geral — BadPlay

> **Status geral da API principal:** `implementado` (API REST Spring Boot + PostgreSQL + Redis Cache-Aside em Filmes + Bloqueio Otimista + Histórico Assíncrono).  
> **Status do ecossistema poliglota descrito no relatório:** `parcial` — veja a matriz de status no [índice](./index.md).

## 1. Minimundo e Contexto

O **BadPlay** é um sistema de streaming de conteúdo audiovisual (filmes e séries) desenvolvido para a disciplina de **Banco de Dados II** (com origem de código no pacote `br.edu.ifpb.es.daw`, artefato `crud-jpa-template`, conforme `pom.xml`).

**Equipe** (fontes: `README.md`, `docs/raw/relatorio-projeto-bd2.md`):
- Arthur Henrique Firmino de Souza (`4rthurhr`)
- José Arthur de Araujo Almeida (`JoseArthurAlmeida`)
- Mateus Miranda da Silva (`Mateus23-silva`)
- Ruan Gouveia dos Santos (`ruan-gouveia`)

**Domínio descrito no relatório** (fonte: `docs/raw/relatorio-projeto-bd2.md`, seção 1.1):
- **Usuários** cadastram dados pessoais (nome, e-mail, senha e data de nascimento) e podem contratar uma assinatura mensal (planos `BASICO`, `PADRAO`, `PREMIUM`), com data de início, data de fim e status (`ATIVA` ou `CANCELADA`).
- **Catálogo** composto por **Filmes** e **Séries** (especialização disjunta e total de `Conteudo`). Séries organizam-se em **Temporadas** e **Episódios**. Todo conteúdo possui título e descrição e associa-se a um ou mais **Gêneros**.
- **Interações**: usuários registram **Histórico** de reproduções, criam **Avaliações** (nota de 1,0 a 5,0), organizam **Listas de Desejos** personalizadas e registram **Recomendações** de conteúdos com motivo.
- **Administradores** gerenciam o catálogo de conteúdos.

> **Atenção (Código vs. Relatório):** alguns atributos citados no minimundo (como *ano de lançamento* em `Conteudo`, *comentário* e destinatário em `Recomendacao`) não existem no código nem nos scripts SQL.

## 2. Stack Tecnológica

### 2.1 Implementada neste repositório (confirmada no código)

| Camada | Tecnologia / Versão | Evidência (Fonte) |
|---|---|---|
| Linguagem | Java 21 | `pom.xml` (`java.version=21`) |
| Framework Web / API | Spring Boot 3.3.0 (`spring-boot-starter-web`, `validation`) | `pom.xml`, `BadPlayApplication.java` |
| Persistência ORM | Spring Data JPA / Hibernate (`ddl-auto=update`) | `pom.xml`, `application.properties` |
| Banco Relacional | PostgreSQL 17 (`postgres:17-alpine` local; driver `org.postgresql:postgresql`) | `docker-compose.yml`, `pom.xml` |
| Cache Distribuído | Redis 7 (`redis:7-alpine`) + `spring-boot-starter-data-redis` + `spring-boot-starter-cache` | `docker-compose.yml`, `CacheConfig.java`, `pom.xml` |
| Assincronismo | Spring `@EnableAsync` + `ThreadPoolTaskExecutor` (`historicoExecutor`) | `BadPlayApplication.java`, `AsyncConfig.java` |
| Documentação OpenAPI | `springdoc-openapi-starter-webmvc-ui` 2.5.0 (Swagger UI) | `pom.xml`, Controllers (`@Tag`, `@Operation`) |
| Build | Maven Wrapper (`mvnw` / `mvnw.cmd`) | `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` |
| Testes E2E | Shell script (`bash` + `curl`) | `scripts/testes.sh`, `scripts/README.md` |

### 2.2 Atividades realizadas à parte (fora deste repositório) ou em estudo teórico

| Tecnologia | Status / Onde está | Página dedicada |
|---|---|---|
| PostgreSQL / Supabase RLS (`auth.users`, policies, trigger) | `parcial` — atividade à parte no Supabase; scripts SQL arquivados em `sql/`, sem integração na API Java local | [rls-seguranca.md](./rls-seguranca.md) |
| MongoDB (NoSQL orientado a documentos) | `planejado` neste repositório — atividade de modelagem feita à parte e documentada no relatório | [mongodb-nosql.md](./mongodb-nosql.md) |
| Object Storage (Cloudflare R2 + SDK MinIO + Next.js + TMDb) | `implementado` em repositórios externos de DAW III ([badplay-backend](https://github.com/ruan-gouveia/badplay-backend) e [badplay-frontend](https://github.com/ruan-gouveia/badplay-frontend)) | [object-storage.md](./object-storage.md) |
| Escalabilidade de Banco de Dados (pesquisa e apresentação) | `implementado` — atividade de pesquisa concluída com apresentação de 13 slides (*Escalando Bancos de Dados — Princípios e Práticas*); Redis, `@Async` e Object Storage também aplicados em código | [escalabilidade.md](./escalabilidade.md) |

## 3. Como Executar Localmente

Fontes: `README.md`, `docker-compose.yml`, `src/main/resources/application.properties`, `scripts/README.md`.

### Pré-requisitos
- Docker e Docker Compose
- JDK 21 (para execução via Maven Wrapper)
- `bash` e `curl` (opcionais, para rodar `scripts/testes.sh`)

### Passo a passo

1. **Subir PostgreSQL 17 e Redis 7:**
   ```bash
   docker compose up -d
   ```
   - `badplay-postgres` na porta `5432` (volume persistente `badplay_badplay-pgdata`; banco e credenciais locais definidos em `docker-compose.yml` e `application-local.properties`).
   - `badplay-redis` na porta local `127.0.0.1:6379` (modo volátil sem persistência em disco, limite de 256 MB com política `allkeys-lru`).

2. **Iniciar a API Spring Boot (perfil `local` é o padrão em `application.properties`):**
   ```bash
   # Linux / macOS
   ./mvnw spring-boot:run

   # Windows (PowerShell / CMD)
   .\mvnw.cmd spring-boot:run
   ```
   - **API:** `http://localhost:8080` (`server.port=8080`)
   - **Swagger UI:** `http://localhost:8080/swagger-ui.html`

3. **Executar o script de testes E2E (bloqueio otimista e histórico assíncrono):**
   ```bash
   bash scripts/testes.sh
   ```

4. **Zerar o banco local (remove o volume de dados):**
   ```bash
   docker compose down -v
   ```

### Perfis Spring disponíveis

Fonte: `src/main/resources/application.properties`, `README.md`.

- `local` (padrão): usa o PostgreSQL do `docker-compose.yml` (configurado em `src/main/resources/application-local.properties`).
- `neon`: aponta para um banco PostgreSQL remoto no Neon (configurado em `src/main/resources/application-neon.properties`). Ativação via `-Dspring-boot.run.profiles=neon` ou `--spring.profiles.active=neon`. *(Credenciais e strings de conexão são omitidas desta wiki por política de segurança.)*

## Páginas Relacionadas
- [Índice da Wiki](./index.md)
- [Arquitetura da Aplicação](./arquitetura.md)
- [Modelo de Dados](./modelo-de-dados.md)
- [Catálogo de Endpoints](./endpoints.md)
