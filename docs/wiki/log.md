---
type: log
title: Log de Atualizações da Wiki
description: Registro cronológico append-only de ingestões, atualizações e revisões da LLM Wiki do BadPlay.
status: ativo
resource: docs/wiki/log.md
sources:
  - docs/wiki/index.md
tags:
  - log
  - historico
  - governanca
timestamp: 2026-12-12T09:51:00-03:00
---

# Log de Atualizações da Wiki

Registro cronológico das operações realizadas sobre `docs/raw/` e `docs/wiki/`. Novas entradas devem ser adicionadas no topo ou ao final de forma consistente (mais recente primeiro abaixo).

---

## [2026-12-12] update | Remoção de referências ao relatório local

- Atualizados o índice e o escopo registrado no log para apontar somente a cópia sanitizada `docs/raw/relatorio-projeto-bd2.md`.

---

## [2026-12-12] update | Sincronização da modelagem MongoDB com relatório e diagrama atualizados

- Comparada a seção 2.2 do relatório atualizado com a página `mongodb-nosql.md` e o novo diagrama `Esquemas/esquema-documentos-mongo.jpeg`.
- Atualizada a documentação das quatro coleções, campos, tipos, dados embutidos e referências entre documentos; a página agora exibe o diagrama.
- Registradas as diferenças e lacunas visíveis entre o texto do relatório e a figura, incluindo `conteudos_ids` versus IDs de filmes e os campos de assinatura não exibidos.
- Mantido `status: planejado`, pois o MongoDB não está integrado nem provisionado neste repositório.

---

## [2026-12-12] update | Substituição da cópia sanitizada do relatório

- Regenerado `docs/raw/relatorio-projeto-bd2.md` a partir do relatório atualizado.
- Omitido o identificador do projeto Supabase e substituídos os blobs base64 por referências relativas aos diagramas do repositório, incluindo o novo esquema MongoDB.

---

## [2026-12-09] update | Validação de IDs de gênero em filmes e séries

- `GeneroService.buscarEntidadesPorIds()` agora detecta todos os IDs solicitados que não existem e lança `IllegalArgumentException`; o handler global os converte em `400 Bad Request`.
- Como a busca ocorre dentro de operações transacionais de criação e atualização de filmes/séries, a exceção reverte a operação. Atualizados `acid-cap.md` e `endpoints.md` para documentar o comportamento.

---

## [2026-12-08] update | Verificação da apresentação de Escalabilidade (13 slides)

- Extraído e verificado o conteúdo completo dos 13 slides da apresentação externa `Escalando Banco de Dados (1).pptx` (*"Escalando Bancos de Dados — Princípios e Práticas"*).
- Atualizado `escalabilidade.md` para `status: implementado` (atividade de pesquisa e apresentação concluída), incorporando as métricas, exemplos (`PARTITION BY RANGE`, `hash(user_id)`, RabbitMQ/Kafka, réplicas assíncronas vs. síncronas, poliglotismo e escala econômica) e o mapeamento das técnicas exercitadas no ecossistema BadPlay.
- Sincronizados `visao-geral.md` e `index.md`.

---

## [2026-12-08] update | Verificação externa via `gh` (Object Storage) e escopo das atividades à parte

- Inspecionados os repositórios externos de DAW III `ruan-gouveia/badplay-backend` (`pom.xml`, `MinioConfig.java`, `FileService.java`, `ArquivoController.java`, `FilmeController.java`, `FilmeService.java`, `SerieController.java`, `Conteudo.java`, `application.properties`) e `ruan-gouveia/badplay-frontend` (`CardConteudo.tsx`, `ModalImportarSerie.tsx`) via GitHub CLI (`gh`).
- Atualizado `object-storage.md` para `status: implementado` (em repositório externo de DAW III) com detalhes reais do código (SDK `io.minio:minio:8.5.7`, bucket `badplay-imagens`, `capaUrlMinio`, upload `multipart/form-data` com TMDb e leitura direta via `NEXT_PUBLIC_R2_URL`).
- Atualizados `rls-seguranca.md`, `mongodb-nosql.md`, `acid-cap.md`, `visao-geral.md` e `index.md` deixando explícito que RLS/Supabase, MongoDB e Object Storage foram atividades feitas à parte fora deste repositório.

---

## [2026-12-08] update | Remoção da página de pendências

- Removido `docs/wiki/pendencias.md` conforme solicitação do usuário.
- Removidas todas as referências e links para `pendencias.md` em `index.md`, `visao-geral.md`, `arquitetura.md`, `modelo-de-dados.md`, `acid-cap.md`, `bloqueio-otimista.md`, `rls-seguranca.md`, `mongodb-nosql.md`, `object-storage.md` e `AGENTS.md`.

---

## [2026-12-08] ingest | Criação inicial da LLM Wiki (OKF)

- **Escopo inspecionado:** `README.md`, `docs/raw/relatorio-projeto-bd2.md` (cópia sanitizada do relatório), `pom.xml`, `docker-compose.yml`, `src/main/resources/application*.properties`, `sql/*.sql`, `scripts/*` e todas as 76 classes/interfaces Java em `src/main/java/br/edu/ifpb/es/daw/`.
- **Arquivos criados em `docs/raw/`:** `README.md` e `relatorio-projeto-bd2.md` (cópias sanitizadas sem credenciais/strings de conexão e com referência relativa à figura conceitual).
- **Arquivos criados em `docs/wiki/`:** `index.md`, `log.md`, `visao-geral.md`, `arquitetura.md`, `modelo-de-dados.md`, `endpoints.md`, `cache-redis.md`, `bloqueio-otimista.md`, `acid-cap.md`, `rls-seguranca.md`, `escalabilidade.md`, `mongodb-nosql.md`, `object-storage.md` e `pendencias.md` — todos em Markdown com YAML frontmatter no padrão OKF (`type`, `title`, `description`, `status`, `resource`, `sources`, `tags`, `timestamp`).
- **Governança:** criado `AGENTS.md` na raiz do repositório com as regras de manutenção contínua e o comando de revisão (`"revisar wiki"`).
- **Principais achados registrados na criação inicial:** incompatibilidade entre schema JPA (`Long` + `tb_administrador` + `versao`) e scripts SQL Supabase (`UUID` + `cargo`, sem `versao`), ausência de MongoDB/Object Storage/Spring Security no código, discrepância de políticas RLS no README (16 vs. 26 reais), ausência de validação de `idGenero` inexistente com rollback em `FilmeService.salvar()` e presença de credenciais em `application-neon.properties` (omitidas da wiki).
