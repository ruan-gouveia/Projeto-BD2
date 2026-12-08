---
type: topic
title: Bloqueio Otimista (Optimistic Locking)
description: Controle de concorrência otimista via @Version na hierarquia Conteudo/Filme/Serie para evitar atualização perdida em edições simultâneas.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw/entities/Conteudo.java
sources:
  - src/main/java/br/edu/ifpb/es/daw/entities/Conteudo.java
  - src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java
  - src/main/java/br/edu/ifpb/es/daw/service/SerieService.java
  - src/main/java/br/edu/ifpb/es/daw/dto/FilmeRequestDTO.java
  - src/main/java/br/edu/ifpb/es/daw/dto/SerieRequestDTO.java
  - src/main/java/br/edu/ifpb/es/daw/exception/ConflitoDeEdicaoException.java
  - src/main/java/br/edu/ifpb/es/daw/exception/GlobalExceptionHandler.java
  - scripts/testes.sh
  - docs/raw/relatorio-projeto-bd2.md
tags:
  - bloqueio-otimista
  - optimistic-locking
  - version
  - concorrencia
  - cap-cp
timestamp: 2026-12-08T14:35:00-03:00
---

# Bloqueio Otimista (Optimistic Locking)

> **Status:** `implementado` — ativo na superclasse `Conteudo` e aplicado nos endpoints `PUT /api/filmes/{id}` e `PUT /api/series/{id}`, com testes automatizados em `scripts/testes.sh`.

## 1. Problema Resolvido

Fonte: `docs/raw/relatorio-projeto-bd2.md` (seção 2.6.3).

No nível de isolamento padrão do PostgreSQL (`READ COMMITTED`), dois administradores podem ler a mesma versão de um conteúdo e enviar atualizações concorrentes, gerando **atualização perdida (*lost update*)** caso a segunda gravação sobrescreva silenciosamente a primeira. O bloqueio otimista previne isso sem manter locks de banco durante a leitura/edição humana.

## 2. Como Está Implementado no Código

Fontes: `Conteudo.java`, `FilmeService.java`, `SerieService.java`, `GlobalExceptionHandler.java`.

1. **Coluna de versão na superclasse (`Conteudo.java`):**
   - `@Version @Column(name = "versao") private Long versao;`
   - Como `Filme` e `Serie` herdam de `Conteudo` via `@Inheritance(strategy = InheritanceType.JOINED)`, ambos compartilham a coluna `versao` em `tb_conteudo` (iniciada em `0` pelo Hibernate no `INSERT`).
2. **Contrato nos DTOs:**
   - `FilmeResponseDTO`, `SerieResponseDTO` e `ConteudoResponseDTO` expõem `Long versao`.
   - `FilmeRequestDTO` e `SerieRequestDTO` aceitam `Long versao` (opcional no `POST`, obrigatório na lógica de `PUT`).
3. **Dupla barreira de validação em `FilmeService.atualizar()` e `SerieService.atualizar()`:**
   - **Campo ausente (`dto.versao() == null`):** lança `IllegalArgumentException("O campo 'versao' é obrigatório na atualização")` -> `GlobalExceptionHandler` retorna **`400 Bad Request`**.
   - **Versão já desatualizada antes do UPDATE (`!Objects.equals(entidade.getVersao(), dto.versao())`):** lança `ConflitoDeEdicaoException` -> `GlobalExceptionHandler` retorna **`409 Conflict`**.
   - **Corrida concorrente simultânea no banco:** ao chamar `saveAndFlush()`, o Hibernate gera `UPDATE tb_conteudo SET ..., versao = ? WHERE id_conteudo = ? AND versao = ?`. Se outra transação já incrementou a versão, 0 linhas são afetadas -> Hibernate/Spring lança `ObjectOptimisticLockingFailureException` -> `GlobalExceptionHandler` retorna **`409 Conflict`** e a transação perdedora sofre rollback.

## 3. Escopo e Limitações Observadas

- **Coberto:** `Filme` (`PUT /api/filmes/{id}`) e `Serie` (`PUT /api/series/{id}`).
- **Não coberto:** demais entidades editáveis (`Temporada`, `Episodio`, `Genero`, `Plano`, `Administrador`) não possuem `@Version`.
- **Divergência com SQL Supabase:** a coluna `versao` existe apenas na entidade JPA (`Conteudo.java`), **não** constando em `sql/1_ddl_tabelas.sql` nem no dicionário do `README.md`.

## 4. Cenários Validados (`scripts/testes.sh`)

Fontes: `scripts/testes.sh`, `docs/raw/relatorio-projeto-bd2.md` (seção 2.6.7).

| Cenário | Requisição | Resultado Esperado |
|---|---|---|
| 1 | `POST /api/filmes` | `201 Created`, `versao = 0` |
| 2 | `PUT /api/filmes/{id}` com `versao = 0` | `200 OK`, `versao = 1` |
| 3 | `PUT /api/filmes/{id}` repetido com `versao = 0` | `409 Conflict` |
| 4 | `PUT /api/filmes/{id}` sem campo `versao` | `400 Bad Request` |
| 5 | `PUT /api/series/{id}` com `versao = 0` | `200 OK`, `versao = 1` |
| 6 | `PUT /api/series/{id}` repetido com `versao = 0` | `409 Conflict` |

## Páginas Relacionadas
- [ACID, CAP e PACELC](./acid-cap.md)
- [Modelo de Dados](./modelo-de-dados.md)
- [Catálogo de Endpoints](./endpoints.md)
