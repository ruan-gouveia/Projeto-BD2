---
type: index
title: Índice da LLM Wiki — BadPlay (BD2)
description: Catálogo central de todas as páginas da wiki técnica do projeto BadPlay, organizado no padrão OKF (Open Knowledge Format).
status: ativo
resource: docs/wiki
sources:
  - README.md
  - docs/raw/relatorio-projeto-bd2.md
  - src/main/java/br/edu/ifpb/es/daw
  - sql
tags:
  - index
  - okf
  - llm-wiki
  - badplay
timestamp: 2026-12-08T14:48:00-03:00
---

# Índice da LLM Wiki — BadPlay (Banco de Dados II)

Base de conhecimento compilada segundo a abordagem **LLM Wiki** (Karpathy) e o padrão **OKF (Open Knowledge Format)** — Markdown puro, arquivos versionados em Git e metadados YAML frontmatter. O **código-fonte** é a fonte da verdade sobre o que está implementado.

## Páginas Fundamentais

- [Visão Geral](./visao-geral.md) (`implementado`) — Minimundo do BadPlay, equipe, stack verificada no código e passo a passo para executar com Docker e Maven.
- [Arquitetura](./arquitetura.md) (`implementado`) — Módulos e pacotes Spring Boot, tratamento global de exceções e fluxos de requisição síncrono, cacheado e assíncrono.
- [Modelo de Dados](./modelo-de-dados.md) (`implementado`) — Diagrama ER em Mermaid, dicionário das 16 tabelas JPA e comparativo com o schema SQL do Supabase.
- [Catálogo de Endpoints](./endpoints.md) (`implementado`) — Referência dos 14 controllers e 52 endpoints REST reais do código, com DTOs, validações e status HTTP.

## Páginas Temáticas (Projeto e Relatório)

- [Cache Aside com Redis](./cache-redis.md) (`implementado`) — Cache distribuído em memória para Filmes (`badplay:filmes` e `badplay:filmes-lista`), TTL com jitter, anti-stampede, cache negativo e fallback gracioso.
- [Bloqueio Otimista](./bloqueio-otimista.md) (`implementado`) — Controle de concorrência com `@Version` em `Conteudo`, herdado por Filmes e Séries, prevenindo *lost update* com HTTP 409/400.
- [ACID, CAP e PACELC](./acid-cap.md) (`implementado`) — Garantias transacionais no PostgreSQL, divisão CP (catálogo) × AP (histórico assíncrono via `historicoExecutor`, Redis e Object Storage externo) e análise PACELC.
- [Object Storage (Cloudflare R2 / S3)](./object-storage.md) (`implementado`) — Armazenamento de capas com Cloudflare R2 + SDK MinIO + CDN verificado nos repositórios externos de DAW III (`badplay-backend` e `badplay-frontend`).
- [Row Level Security (RLS)](./rls-seguranca.md) (`parcial`) — Atividade realizada à parte no Supabase com 26 políticas RLS e trigger `auth.users` arquivados em `sql/`.
- [Escalabilidade de Banco de Dados](./escalabilidade.md) (`implementado`) — Atividade de pesquisa concluída com apresentação de 13 slides (*Esgote o Barato*, *Distribua a Leitura*, *Reorganize o Dado*) e mapeamento das técnicas aplicadas no BadPlay.
- [Modelagem NoSQL (MongoDB)](./mongodb-nosql.md) (`planejado`) — Atividade de modelagem documental em 4 coleções (`usuarios`, `conteudos`, `avaliacoes`, `historico`) feita à parte e descrita no relatório.

## Governança e Fontes Brutas

- [Log de Atualizações](./log.md) (`ativo`) — Histórico cronológico das ingestões, criações e revisões da wiki.
- [Fonte Bruta: README original (sanitizado)](../raw/README.md) — Cópia de referência do `README.md` sem credenciais.
- [Fonte Bruta: Relatório BD2 (sanitizado)](../raw/relatorio-projeto-bd2.md) — Cópia de referência do relatório de Banco de Dados II sem identificadores sensíveis nem blob base64.
- [Manual de Manutenção (AGENTS.md)](../../AGENTS.md) — Regras operacionais de governança da wiki para agentes e contribuidores.
