---
type: topic
title: Modelagem NoSQL Orientada a Documentos (MongoDB)
description: Adaptação conceitual do modelo relacional do BadPlay para 4 coleções MongoDB usando Embedding e Referencing.
status: planejado
resource: docs/raw/relatorio-projeto-bd2.md
sources:
  - docs/raw/relatorio-projeto-bd2.md
  - pom.xml
  - docker-compose.yml
tags:
  - nosql
  - mongodb
  - modelagem-documentos
  - embedding
  - referencing
timestamp: 2026-12-08T14:42:00-03:00
---

# Modelagem NoSQL Orientada a Documentos (MongoDB)

> **Status:** `só planejado` *(neste repositório)* — atividade de modelagem realizada **à parte, fora deste repositório**, documentada na seção 2.2 do relatório. Não há dependência Spring Data MongoDB no `pom.xml`, container no `docker-compose.yml` nem scripts MongoDB neste repositório.

## 1. Estratégia de Modelagem

Fonte: `docs/raw/relatorio-projeto-bd2.md` (seção 2.2).

Enquanto o modelo relacional normalizado utiliza cerca de 15–16 tabelas (ver [modelo-de-dados.md](./modelo-de-dados.md)), a proposta NoSQL aplica o princípio *"dados que são acessados juntos devem ser armazenados juntos"*, condensando o domínio em **4 coleções principais**:

1. `usuarios`
2. `conteudos`
3. `avaliacoes`
4. `historico`

## 2. Decisões de Embedding vs. Referencing

Fonte: `docs/raw/relatorio-projeto-bd2.md` (seção 2.2).

### 2.1 Embedding (Embutimento) — Cardinalidade finita e forte dependência
- **Coleção `conteudos`:** unifica conteúdo, filme/série, temporadas, episódios e gêneros em um único documento, eliminando múltiplos `JOIN`s.
  - Quando o conteúdo é do tipo **Série**, o documento embute um array de `temporadas`, e cada temporada embute um array de `episodios`.
  - Os **gêneros** são armazenados diretamente como um array de `String`.
- **Coleção `usuarios`:** embute diretamente no documento do usuário:
  - Dados da **assinatura** (plano, valor, data de término e status);
  - **Listas de desejos** com seus respectivos arrays de IDs de conteúdos.
  - Objetivo: carregar o perfil completo em uma única consulta.

### 2.2 Referencing (Referenciamento) — Crescimento ilimitado (*Unbounded Arrays*)
- **Coleções `historico` e `avaliacoes`:** mantidas separadas para evitar crescimento ilimitado de arrays dentro de `usuarios` ou `conteudos`, o que degradaria leituras e poderia atingir o limite de **16 MB por documento** do MongoDB.
- Cada documento guarda os dados da interação (`timestamp`, `nota`, etc.) e referências (`ObjectId`) para o usuário e o conteúdo correspondentes, favorecendo cargas de escrita intensiva.

## 3. Escopo em Relação a Este Repositório

Fontes: inspeção de `pom.xml`, `docker-compose.yml` e árvore de arquivos em `src/`.
- Por ter sido uma atividade feita à parte fora deste repositório, não existem artefatos executáveis MongoDB (schema JSON, scripts `mongosh` ou integração Java) nesta base de código.
- Na descrição da seção 2.2 do relatório, não há detalhamento explícito de como `Recomendacao` ou `Administrador` seriam representados nas 4 coleções.

## Páginas Relacionadas
- [Modelo de Dados](./modelo-de-dados.md)
- [Escalabilidade de Banco de Dados](./escalabilidade.md)
