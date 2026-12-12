---
type: topic
title: Modelagem NoSQL Orientada a Documentos (MongoDB)
description: Esquema documental proposto no relatório, com quatro coleções, estratégias de embedding e referencing e campos mostrados no diagrama atualizado.
status: planejado
resource: Esquemas/esquema-documentos-mongo.jpeg
sources:
  - docs/raw/relatorio-projeto-bd2.md
  - Esquemas/esquema-documentos-mongo.jpeg
  - pom.xml
  - docker-compose.yml
tags:
  - nosql
  - mongodb
  - modelagem-documentos
  - embedding
  - referencing
timestamp: 2026-12-12T09:56:00-03:00
---

# Modelagem NoSQL Orientada a Documentos (MongoDB)

> **Status:** `planejado` neste repositório. O relatório apresenta a modelagem e o diagrama, mas esta base não contém integração Spring Data MongoDB, container MongoDB ou scripts para criar as coleções. Portanto, esta página documenta a proposta, não uma implantação executável.

## 1. Estratégia de Modelagem

Fonte: `docs/raw/relatorio-projeto-bd2.md`, seção 2.2. A proposta aplica a regra de armazenar juntos os dados consultados juntos e organiza o domínio em quatro coleções principais: `usuarios`, `conteudos`, `avaliacoes` e `historico`.

![Diagrama atualizado da modelagem documental MongoDB](../../Esquemas/esquema-documentos-mongo.jpeg)

O modelo combina documentos embutidos para dados relacionados de cardinalidade finita com referências entre documentos para as interações que podem crescer continuamente.

## 2. Coleções e campos do diagrama

Os campos abaixo transcrevem o diagrama `Esquemas/esquema-documentos-mongo.jpeg`. Os tipos são os rótulos apresentados na figura.

### `conteudos`

- `_id`: `string`.
- `descricao`, `tipo` e `titulo`: `string`.
- `detalhes_filme`: objeto com `duracao_minutos` (`int`) e `url_filme` (`string`).
- `generos`: array embutido.
- `temporadas`: array embutido; cada temporada inclui `numero_temporada` (`int`) e array `episodios`. Cada episódio inclui `duracao_minutos` (`int`), `nome` (`string`), `numero_episodio` (`int`) e `url` (`string`).

O relatório descreve `temporadas` e `episodios` como dados de séries embutidos em `conteudos`; também informa que os gêneros são strings em um array. `detalhes_filme` agrupa os dados específicos do filme.

### `usuarios`

- `_id`: `string`; `nome`, `email` e `cargo`: `string`.
- `assinatura`: objeto com `data_fim` (`date`), `plano` (`string`), `status` (`string`) e `valor` (`double`).
- `listas_desejo`: array embutido com `nome` (`string`) e `conteudos_ids` (array de IDs).

O relatório descreve a assinatura e as listas como dados embutidos no usuário, visando carregar o perfil em uma consulta. O texto menciona arrays de IDs de filmes, enquanto o diagrama nomeia o campo como `conteudos_ids`; a proposta não esclarece essa diferença.

### `historico`

- `_id`: `ObjectId`.
- `conteudo_id` e `usuario_id`: `string`, referências aos documentos correspondentes.
- `timestamp`: `date`.

### `avaliacoes`

- `_id`: `ObjectId`.
- `comentario`: `string`.
- `conteudo_id` e `usuario_id`: `string`, referências aos documentos correspondentes.
- `nota`: `int`.

## 3. Embedding e Referencing

### Embedding

- **`conteudos`:** reúne os dados comuns, os detalhes do filme ou as temporadas e episódios de uma série, além dos gêneros.
- **`usuarios`:** reúne assinatura e listas de desejo. Cada lista mantém seus IDs de conteúdo em `conteudos_ids` no diagrama.

### Referencing

- **`historico` e `avaliacoes`:** ficam em coleções separadas e referenciam usuário e conteúdo por `usuario_id` e `conteudo_id`. O relatório justifica a separação pelo crescimento potencial das interações, pelo limite de 16 MB por documento citado para o MongoDB e pela preservação do desempenho de leitura.

## 4. Escopo neste repositório

Fontes: inspeção de `pom.xml`, `docker-compose.yml` e arquivos do projeto.

- Não há dependência Spring Data MongoDB, container MongoDB nem scripts `mongosh` nesta base.
- O diagrama não altera o modelo JPA/PostgreSQL implementado; consulte [Modelo de Dados](./modelo-de-dados.md) para o estado relacional.

## Páginas Relacionadas

- [Modelo de Dados](./modelo-de-dados.md)
- [Visão Geral](./visao-geral.md)
- [Escalabilidade de Banco de Dados](./escalabilidade.md)
