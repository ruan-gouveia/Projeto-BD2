---
type: topic
title: Escalabilidade de Banco de Dados
description: Pesquisa arquitetural e apresentação de 13 slides ("Escalando Bancos de Dados — Princípios e Práticas") sobre a escada de decisões de escalabilidade em SGBDs.
status: implementado
resource: docs/raw/relatorio-projeto-bd2.md
sources:
  - docs/raw/relatorio-projeto-bd2.md
  - Escalando Banco de Dados (1).pptx (apresentação externa de 13 slides produzida pela equipe)
  - src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java
  - src/main/java/br/edu/ifpb/es/daw/config/AsyncConfig.java
  - docker-compose.yml
tags:
  - escalabilidade
  - system-design
  - apresentacao
  - sharding
  - particionamento
  - cache
  - assincronismo
timestamp: 2026-12-08T14:48:00-03:00
---

# Escalabilidade de Banco de Dados

> **Status:** `implementado` *(atividade de pesquisa concluída com entrega da apresentação de **13 slides** "Escalando Bancos de Dados — Princípios e Práticas" + documentação na seção 2.3 do relatório)*.  
> No código do ecossistema BadPlay, três das técnicas estudadas também foram exercitadas na prática: **Cache em memória com Redis** ([cache-redis.md](./cache-redis.md)), **processamento assíncrono** ([acid-cap.md](./acid-cap.md)) e **Object Storage** ([object-storage.md](./object-storage.md)).

## 1. Princípio Central: A Escada de Decisões (Slides 1–3)

Fontes: apresentação *"Escalando Bancos de Dados — Princípios e Práticas"* (slides 1–3) e `docs/raw/relatorio-projeto-bd2.md` (seção 2.3).

- **Tese central (Slide 1):** *"Comece simples e deixe a demanda real ditar a próxima peça da arquitetura."* (Equipe: Arthur Henrique, José Arthur, Mateus Miranda e Ruan Gouveia.)
- **Ciclo de evolução em 3 passos (Slide 2):**
  1. **Aparece uma pressão** (gargalo mensurável).
  2. **Entra uma técnica** (a mais barata e reversível).
  3. **Surge um novo limite** (novos trade-offs).
- **Dia 1 — Tudo em um só lugar (Slide 3):** aplicação única enviando leitura e escrita ao mesmo banco; sob estresse ilustrado, CPU chega a **97%** e latência p95 sobe para **2.500 ms**.

## 2. Roteiro dos 13 Slides e Blocos Estratégicos

Fontes: slides 4–13 da apresentação e `docs/raw/relatorio-projeto-bd2.md` (seção 2.3).

### Bloco 01 — Esgote o Barato (Slides 4–7)
- **Scale-Up + Connection Pool (Slide 4):** reaproveitar um conjunto limitado de sessões e escalar verticalmente o servidor alivia o gargalo inicial (exemplo nos slides: CPU cai de **97% -> 50%** e latência p95 de **2.500 ms -> 150 ms**), mas esbarra no teto físico e de custo do hardware.
- **Índices B-Tree vs. Sequential Scan (Slide 5):** sem índice, uma consulta por `email` percorre todas as páginas do disco (*sequential scan*); com índice B-Tree (`CREATE INDEX`), a busca ocorre em poucos saltos lógicos. Trade-off: espaço em disco e custo maior em `INSERT`/`UPDATE`/`DELETE` devido à reordenação da árvore.
- **Cache em Memória com Redis — Cache-Aside (Slides 6–7):** atende leituras repetitivas direto da RAM (exemplo: 100k requisições poupando o SGBDR). No Slide 7, destaca-se o problema de **coerência, invalidação e expiração (TTL)** (citando Phil Karlton) e a ineficiência do cache em dados hiperdinâmicos (ex.: cotações em tempo real, posições GPS), onde a taxa de *cache miss* se aproxima de 100%.

### Bloco 02 — Distribua a Leitura (Slide 8)
- **Réplicas de Leitura (Slide 8):** topologia **1 Primário (100% das escritas)** + múltiplas **Réplicas (leituras)** quando leituras superam escritas (~10×).
  - **Replicação assíncrona vs. síncrona:** assíncrona tem baixa latência mas introduz *replication lag* típico de **10–500 ms** (podendo chegar a segundos sob carga — consistência eventual); síncrona garante consistência à custa de maior latência.
  - **Teto de escrita:** mesmo com 20 réplicas, 100% das escritas continuam afuniladas no nó primário.

### Bloco 03 — Reorganize o Dado (Slides 9–12)
- **Filas e Workers — Processamento Assíncrono (Slide 9):** retira etapas pesadas (analytics, cálculo de ranking, notificações) do caminho síncrono da requisição. Ilustração dos slides: fluxo síncrono bloqueia por **2.500 ms**; fluxo assíncrono gravando a ação principal + publicando evento em broker durável (**RabbitMQ / Kafka**) responde em **< 50 ms** e escala *workers* independentemente.
- **Particionamento de Tabelas (Slide 10):** divisão física **dentro do mesmo servidor**, ex.: tabela `events` com **3,2 bilhões de linhas** particionada por mês via `PARTITION BY RANGE (created_at)`. O **partition pruning** permite ler apenas 1 de 4 partições (redução ilustrada de **-85%** de linhas varridas) e possibilita `VACUUM`, backup e arquivamento cirúrgicos por partição.
- **Sharding (Slide 11):** divisão horizontal **entre múltiplos servidores** por chave de roteamento (ex.: `hash(user_id)`), único caminho para escalar escritas horizontalmente. Trade-offs: risco de **Hot Shard** (chave desequilibrada concentrando tráfego) e **consultas cross-shard** (exigem fan-out e agregação de resultados).
- **Poliglotismo de Dados (Slide 12):** escolher o motor certo para cada carga:
  - **PostgreSQL:** transações e integridade relacional;
  - **Redis:** sessões e leitura rápida em RAM;
  - **Elasticsearch:** busca textual (índice invertido);
  - **Object Storage:** arquivos/blobs fora do banco relacional;
  - **Banco colunar:** analytics e agregações massivas.

### Síntese: A Escala Econômica (Slide 13)
Ordem recomendada de evolução (preservando soluções simples e reversíveis pelo maior tempo possível):
1. **Consultas e índices**;
2. **Cache** em memória;
3. **Réplicas de leitura**;
4. **Partições e filas**;
5. **Sharding** (apenas quando as técnicas anteriores não atenderem mais à demanda real).

## 3. Técnicas da Pesquisa Aplicadas no Ecossistema BadPlay

| Técnica da Apresentação | Onde foi exercitada na prática no BadPlay |
|---|---|
| *Connection Pool* (Bloco 01) | HikariCP padrão do Spring Boot em `Projeto-BD2` (sem tuning customizado em `application.properties`). |
| Cache em Memória com Redis — Cache-Aside (Bloco 01) | Implementado em `FilmeService` / `CacheConfig` neste repositório ([cache-redis.md](./cache-redis.md)). |
| Processamento Assíncrono (Bloco 03) | Implementado em memória via `ThreadPoolTaskExecutor` (`AsyncConfig.java`) em `POST /api/historico` ([acid-cap.md](./acid-cap.md)). |
| Object Storage — Persistência Poliglota (Bloco 03) | Implementado com Cloudflare R2 + SDK MinIO nos repositórios externos de DAW III ([object-storage.md](./object-storage.md)). |
| Réplicas de leitura, Particionamento, Sharding, Broker externo (RabbitMQ/Kafka), Elasticsearch e Colunares | Abordados no escopo da pesquisa/apresentação (não requisitados como código do projeto). |

## Páginas Relacionadas
- [Visão Geral](./visao-geral.md)
- [Cache Aside com Redis](./cache-redis.md)
- [ACID, CAP e PACELC](./acid-cap.md)
- [Object Storage](./object-storage.md)
- [Modelagem NoSQL (MongoDB)](./mongodb-nosql.md)
