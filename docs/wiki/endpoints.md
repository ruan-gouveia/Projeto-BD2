---
type: api-reference
title: Catálogo de Endpoints REST
description: Referência completa dos 14 controllers e 52 endpoints REST implementados na API BadPlay, com DTOs, validações e comportamentos especiais.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw/controller
sources:
  - src/main/java/br/edu/ifpb/es/daw/controller/AdministradorController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/AssinaturaController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/AvaliacaoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/ConteudoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/EpisodioController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/FilmeController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/GeneroController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/HistoricoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/ListaDesejoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/PlanoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/RecomendacaoController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/SerieController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/TemporadaController.java
  - src/main/java/br/edu/ifpb/es/daw/controller/UsuarioController.java
  - src/main/java/br/edu/ifpb/es/daw/dto
  - src/main/java/br/edu/ifpb/es/daw/service
  - src/main/java/br/edu/ifpb/es/daw/exception/GlobalExceptionHandler.java
tags:
  - endpoints
  - api-rest
  - swagger
  - dto
timestamp: 2026-12-09T21:17:02-03:00
---

# Catálogo de Endpoints REST

> **Status:** `implementado` — 14 controllers, **52 endpoints** expostos em `http://localhost:8080` e documentados via Swagger UI (`http://localhost:8080/swagger-ui.html`).  
> **Fonte da verdade:** `src/main/java/br/edu/ifpb/es/daw/controller/*.java`, `dto/*.java` e `service/*.java`.

Todos os endpoints possuem `@CrossOrigin(origins = "*")` e **não** exigem autenticação (ver [arquitetura.md](./arquitetura.md)).

---

## 1. Usuários (`/api/usuarios`)
Fonte: `UsuarioController.java`, `UsuarioService.java`, `UsuarioRequestDTO.java`, `UsuarioResponseDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/usuarios` | `200 OK` | Lista todos os usuários (`List<UsuarioResponseDTO>`). |
| `GET` | `/api/usuarios/{id}` | `200 OK` / `404` | Busca usuário por `Long id`. |
| `POST` | `/api/usuarios` | `201 Created` / `400` | Cria usuário. Valida `nome` (`@NotBlank`), `email` (`@NotBlank`, `@Email`, único -> `400`), `senha` (`@NotBlank`, min 6), `dataNascimento` (`@NotNull`, `@Past`). |
| `DELETE` | `/api/usuarios/{id}` | `204 No Content` / `404` | Remove usuário pelo ID. |

*(Não há `PUT /api/usuarios/{id}`.)*

---

## 2. Administradores (`/api/administradores`)
Fonte: `AdministradorController.java`, `AdministradorService.java`, `AdministradorRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/administradores` | `200 OK` | Lista todos os administradores. |
| `POST` | `/api/administradores` | `201 Created` / `400` | Cria administrador. Valida `nome`, `email` único (`@Email`), `senha` (min 6). |
| `PUT` | `/api/administradores/{id}` | `200 OK` / `404` | Atualiza nome, e-mail e senha do administrador. |

*(Não há `GET /{id}` nem `DELETE /{id}`.)*

---

## 3. Planos (`/api/planos`)
Fonte: `PlanoController.java`, `PlanoService.java`, `PlanoRequestDTO.java`, `PlanoResponseDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/planos` | `200 OK` | Lista todos os planos (`idAssinatura`, `tipo`, `valor`). |
| `POST` | `/api/planos` | `201 Created` / `400` | Cria plano (`tipo`: `BASICO`/`PADRAO`/`PREMIUM`, `valor`: `@Positive`). |
| `PUT` | `/api/planos/{id}` | `200 OK` / `404` | Atualiza tipo e valor do plano. |

---

## 4. Assinaturas (`/api/assinaturas`)
Fonte: `AssinaturaController.java`, `AssinaturaService.java`, `AssinaturaRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/assinaturas` | `200 OK` | Lista todas as assinaturas. |
| `POST` | `/api/assinaturas` | `201 Created` / `404` | Cancela assinaturas anteriores com status `"ATIVA"` do usuário e cria nova assinatura `"ATIVA"` com `dataInicio = hoje` e `dataFim = hoje + 30 dias`. |

> **Observação verificada no código:** `AssinaturaRequestDTO` valida `idPlano`, `idUsuario`, `numeroCartao` (min 16), `nomeTitular` e `cvv` (min 3), mas `AssinaturaService.assinar()` não processa nem armazena os dados de cartão.

---

## 5. Conteúdos Genéricos (`/api/conteudos`)
Fonte: `ConteudoController.java`, `ConteudoService.java`, `ConteudoResponseDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/conteudos/buscar?q={termo}` | `200 OK` | Busca case-insensitive por parte do título, ordenada por título. Retorna lista vazia se `termo` for nulo ou tiver `< 2` caracteres. |
| `GET` | `/api/conteudos/{id}` | `200 OK` / `404` | Retorna detalhes básicos (`id`, `titulo`, `descricao`, `tipo`, `versao`). |

---

## 6. Filmes (`/api/filmes`) — Cache Redis + Bloqueio Otimista
Fonte: `FilmeController.java`, `FilmeService.java`, `FilmeRequestDTO.java`, `FilmeResponseDTO.java`, `FilmesPageResponseDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/filmes` | `200 OK` | Listagem paginada (`Pageable` -> `FilmesPageResponseDTO`). **Cacheado no Redis** (`badplay:filmes-lista`, TTL 5 min ±10%). |
| `GET` | `/api/filmes/{id}` | `200 OK` / `404` | Busca por ID. **Cacheado no Redis** (`badplay:filmes`, TTL 15 min ±10%), com cache negativo via `FilmeResponseDTO.AUSENTE`. |
| `POST` | `/api/filmes` | `201 Created` / `400` / `404` | Cria filme (`tipo = "FILME"`, `versao = 0`). Valida `titulo`, `urlFilme`, `duracaoMinutos > 0`, `idAdministrador`. Invalida cache de lista e chave do novo ID. |
| `PUT` | `/api/filmes/{id}` | `200 OK` / `400` / `404` / `409` | Atualiza filme exigindo `versao` (bloqueio otimista: sem `versao` -> `400`; `versao` divergente -> `409`). Invalida cache do ID e da lista. |
| `DELETE` | `/api/filmes/{id}` | `204 No Content` / `404` | Deleta filme e invalida cache do ID e da lista. |

Veja [cache-redis.md](./cache-redis.md) e [bloqueio-otimista.md](./bloqueio-otimista.md).

---

## 7. Séries (`/api/series`) — Bloqueio Otimista (sem Cache Redis)
Fonte: `SerieController.java`, `SerieService.java`, `SerieRequestDTO.java`, `SerieResponseDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/series` | `200 OK` | Listagem paginada (`Page<SerieResponseDTO>`). **Sem cache Redis.** |
| `GET` | `/api/series/{id}` | `200 OK` / `404` | Busca série por ID. |
| `POST` | `/api/series` | `201 Created` / `400` / `404` | Cria série (`tipo = "SERIE"`, `versao = 0`). Valida `titulo`, `idAdministrador`. |
| `PUT` | `/api/series/{id}` | `200 OK` / `400` / `404` / `409` | Atualiza série com bloqueio otimista (`versao` obrigatória -> `400` se ausente, `409` se desatualizada). |
| `DELETE` | `/api/series/{id}` | `204 No Content` / `404` | Deleta série pelo ID. |

---

## 8. Temporadas (`/api/temporadas`)
Fonte: `TemporadaController.java`, `TemporadaService.java`, `TemporadaRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/temporadas` | `200 OK` | Lista todas as temporadas. |
| `GET` | `/api/temporadas/{id}` | `200 OK` / `404` | Busca temporada por ID. |
| `POST` | `/api/temporadas` | `201 Created` / `400` / `404` | Cria temporada vinculada a uma série (`numeroTemporada > 0`, `idSerie`). |
| `PUT` | `/api/temporadas/{id}` | `200 OK` / `404` | Atualiza número e série da temporada. |
| `DELETE` | `/api/temporadas/{id}` | `204 No Content` / `404` | Deleta temporada pelo ID. |

---

## 9. Episódios (`/api/episodios`)
Fonte: `EpisodioController.java`, `EpisodioService.java`, `EpisodioRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/episodios` | `200 OK` | Lista todos os episódios. |
| `POST` | `/api/episodios` | `201 Created` / `400` / `404` | Cria episódio vinculado a uma temporada (`numeroEpisodio > 0`, `duracaoMinutos > 0`, `urlEpisodio`, `idTemporada`). |
| `PUT` | `/api/episodios/{id}` | `200 OK` / `404` | Atualiza episódio. |
| `DELETE` | `/api/episodios/{id}` | `204 No Content` / `404` | Deleta episódio pelo ID. |

---

## 10. Gêneros (`/api/generos`)
Fonte: `GeneroController.java`, `GeneroService.java`, `GeneroRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/generos` | `200 OK` | Lista todos os gêneros. |
| `POST` | `/api/generos` | `201 Created` / `400` | Cria gênero (`nome` obrigatório e único case-insensitive -> `400` se duplicado). |
| `PUT` | `/api/generos/{id}` | `200 OK` / `404` | Atualiza nome e descrição do gênero. |

Ao criar ou atualizar filmes e séries, todos os IDs informados em `generosIds` precisam existir. IDs ausentes causam `400 Bad Request` com a lista de IDs não encontrados; a transação da operação é revertida. Fonte: `GeneroService.buscarEntidadesPorIds()`, `FilmeService.java`, `SerieService.java` e `GlobalExceptionHandler.java`.

---

## 11. Histórico (`/api/historico`) — Escrita Assíncrona (AP)
Fonte: `HistoricoController.java`, `HistoricoService.java`, `HistoricoRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `POST` | `/api/historico` | **`202 Accepted`** / `400` | Valida apenas presença de `idConteudo` e `idUsuario` e delega persistência para `@Async("historicoExecutor")`. Faz upsert por `(idUsuario, idConteudo)` atualizando `timestamp` (truncado em segundos). Não valida assinatura ativa. Erros assíncronos vão apenas para log (`WARN`). |
| `GET` | `/api/historico/usuario/{idUsuario}` | `200 OK` | Lista histórico do usuário ordenado por `timestamp` decrescente. |
| `DELETE` | `/api/historico/{id}` | `204 No Content` / `404` | Remove um registro de histórico. |

Veja [acid-cap.md](./acid-cap.md).

---

## 12. Avaliações (`/api/avaliacoes`)
Fonte: `AvaliacaoController.java`, `AvaliacaoService.java`, `AvaliacaoRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/avaliacoes` | `200 OK` | Lista todas as avaliações. |
| `GET` | `/api/avaliacoes/conteudo/{conteudoId}` | `200 OK` | Lista avaliações de um conteúdo específico. |
| `POST` | `/api/avaliacoes` | `201 Created` / `400` / `404` | Cria ou **atualiza** (upsert) a avaliação do par `(idUsuario, idConteudo)` com `nota` entre `1` e `5`. |
| `DELETE` | `/api/avaliacoes/{id}` | `204 No Content` / `404` | Remove avaliação por ID. |

---

## 13. Listas de Desejo (`/api/listas`)
Fonte: `ListaDesejoController.java`, `ListaDesejoService.java`, `ListaDesejoRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `GET` | `/api/listas` | `200 OK` | Lista todas as listas do sistema. |
| `GET` | `/api/listas/usuario/{idUsuario}` | `200 OK` | Lista as listas de desejo de um usuário. |
| `POST` | `/api/listas` | `201 Created` / `400` / `404` | Cria nova lista (`nome`, `idUsuario`, `dataCriacao = now`). |
| `PUT` | `/api/listas/{listaId}/adicionar/{conteudoId}` | `200 OK` / `404` | Adiciona conteúdo à lista (evita duplicata via `contains`). |
| `DELETE` | `/api/listas/{listaId}/remover/{conteudoId}` | `200 OK` / `404` | Remove conteúdo da lista e retorna a lista atualizada. |
| `DELETE` | `/api/listas/{listaId}` | `204 No Content` / `404` | Deleta a lista de desejos. |

---

## 14. Recomendações (`/api/recomendacoes`)
Fonte: `RecomendacaoController.java`, `RecomendacaoService.java`, `RecomendacaoRequestDTO.java`.

| Método | Rota | Status Sucesso | Descrição / Regras |
|---|---|---|---|
| `POST` | `/api/recomendacoes` | `201 Created` / `400` / `404` | Cria recomendação (`idConteudo`, `idUsuario`, `motivo`). |
| `GET` | `/api/recomendacoes/usuario/{idUsuario}` | `200 OK` | Lista recomendações de um usuário. |
| `DELETE` | `/api/recomendacoes/{id}` | `204 No Content` / `404` | Remove recomendação por ID. |

## Páginas Relacionadas
- [Arquitetura](./arquitetura.md)
- [Modelo de Dados](./modelo-de-dados.md)
- [Cache Aside com Redis](./cache-redis.md)
- [Bloqueio Otimista](./bloqueio-otimista.md)
- [ACID, CAP e PACELC](./acid-cap.md)
