---
type: data-model
title: Modelo de Dados
description: Entidades JPA, tabelas reais no PostgreSQL, diagrama ER em Mermaid e comparativo com o schema SQL do Supabase.
status: implementado
resource: src/main/java/br/edu/ifpb/es/daw/entities
sources:
  - src/main/java/br/edu/ifpb/es/daw/entities/Administrador.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Assinatura.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Avaliacao.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Conteudo.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Episodio.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Filme.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Genero.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Historico.java
  - src/main/java/br/edu/ifpb/es/daw/entities/ListaDesejo.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Plano.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Recomendacao.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Serie.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Temporada.java
  - src/main/java/br/edu/ifpb/es/daw/entities/TipoPlano.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Usuario.java
  - sql/1_ddl_tabelas.sql
  - README.md
  - docs/raw/relatorio-projeto-bd2.md
tags:
  - modelo-de-dados
  - jpa
  - postgresql
  - mermaid
  - heranca-joined
timestamp: 2026-12-08T14:35:00-03:00
---

# Modelo de Dados

> **Status:** `implementado` no código JPA (`ddl-auto=update`, 16 tabelas no PostgreSQL) com **divergência estrutural relevante** em relação ao schema SQL do Supabase (`sql/1_ddl_tabelas.sql`, 15 tabelas + `auth.users`).

## 1. Diagrama de Entidade-Relacionamento (Código JPA — Verdade da API)

Fonte: entidades em `src/main/java/br/edu/ifpb/es/daw/entities/*.java`.

```mermaid
erDiagram
    tb_usuario {
        bigint id_usuario PK
        varchar nome
        varchar email UK
        varchar senha
        date data_nascimento
    }

    tb_administrador {
        bigint id_administrador PK
        varchar nome
        varchar email UK
        varchar senha
    }

    tb_plano {
        bigint id_assinatura PK
        numeric valor
        varchar tipo_plano
    }

    tb_assinatura {
        bigint id_assinatura PK
        date data_inicio
        date data_fim
        varchar status
        bigint id_usuario FK
        bigint id_plano FK
    }

    tb_conteudo {
        bigint id_conteudo PK
        bigint versao
        varchar titulo
        text descricao
        varchar tipo
        bigint id_administrador FK
    }

    tb_filme {
        bigint id_conteudo PK, FK
        varchar url_filme
        int duracao_minutos
    }

    tb_serie {
        bigint id_conteudo PK, FK
    }

    tb_temporada {
        bigint id_temporada PK
        int numero_temporada
        bigint id_serie FK
    }

    tb_episodio {
        bigint id_episodio PK
        varchar nome_episodio
        int numero_episodio
        int duracao_minutos
        varchar url_episodio
        bigint id_temporada FK
    }

    tb_genero {
        bigint id_genero PK
        varchar nome UK
        varchar descricao
    }

    tb_conteudo_genero {
        bigint id_conteudo FK
        bigint id_genero FK
    }

    tb_lista_desejo {
        bigint id_lista PK
        varchar nome
        timestamp data_criacao
        bigint id_usuario FK
    }

    tb_lista_conteudo {
        bigint id_lista FK
        bigint id_conteudo FK
    }

    tb_avaliacao {
        bigint id PK
        double nota
        bigint id_usuario FK
        bigint id_conteudo FK
    }

    tb_historico {
        bigint id PK
        timestamp timestamp
        bigint id_usuario FK
        bigint id_conteudo FK
    }

    tb_recomendacao {
        bigint id PK
        varchar motivo
        bigint id_usuario FK
        bigint id_conteudo FK
    }

    tb_usuario ||--o{ tb_assinatura : "contrata"
    tb_plano ||--o{ tb_assinatura : "define"
    tb_administrador ||--o{ tb_conteudo : "gerencia"
    tb_conteudo ||--o| tb_filme : "especializa (JOINED)"
    tb_conteudo ||--o| tb_serie : "especializa (JOINED)"
    tb_serie ||--o{ tb_temporada : "possui"
    tb_temporada ||--o{ tb_episodio : "contem"
    tb_conteudo ||--o{ tb_conteudo_genero : "classificado"
    tb_genero ||--o{ tb_conteudo_genero : "agrupa"
    tb_usuario ||--o{ tb_lista_desejo : "cria"
    tb_lista_desejo ||--o{ tb_lista_conteudo : "contem"
    tb_conteudo ||--o{ tb_lista_conteudo : "listado_em"
    tb_usuario ||--o{ tb_avaliacao : "avalia"
    tb_conteudo ||--o{ tb_avaliacao : "recebe"
    tb_usuario ||--o{ tb_historico : "assiste"
    tb_conteudo ||--o{ tb_historico : "assistido_em"
    tb_usuario ||--o{ tb_recomendacao : "recebe_ou_cria"
    tb_conteudo ||--o{ tb_recomendacao : "recomendado_em"
```

## 2. Dicionário de Tabelas (Entidades JPA)

Todas as tabelas abaixo são geradas/atualizadas pelo Hibernate (`spring.jpa.hibernate.ddl-auto=update` em `src/main/resources/application.properties`):

| Tabela | Entidade Java | Chave Primária | Colunas / Restrições Principais | Relacionamentos |
|---|---|---|---|---|
| `tb_usuario` | `Usuario.java` | `id_usuario` (`Long`, IDENTITY) | `nome` (NOT NULL, 100), `email` (NOT NULL, UNIQUE, 100), `senha` (NOT NULL, 50), `data_nascimento` (`LocalDate`) | 1:N com `Assinatura`, `ListaDesejo`, `Avaliacao`, `Historico`, `Recomendacao` |
| `tb_administrador` | `Administrador.java` | `id_administrador` (`Long`, IDENTITY) | `nome` (NOT NULL), `email` (NOT NULL, UNIQUE), `senha` (NOT NULL) | 1:N com `Conteudo` |
| `tb_plano` | `Plano.java` | `id_assinatura` (`Long`, IDENTITY) *(ver nota)* | `valor` (`BigDecimal(10,2)`, NOT NULL), `tipo_plano` (`EnumType.STRING`: `BASICO`, `PADRAO`, `PREMIUM`, NOT NULL) | 1:N com `Assinatura` |
| `tb_assinatura` | `Assinatura.java` | `id_assinatura` (`Long`, IDENTITY) | `data_inicio` (`LocalDate`), `data_fim` (`LocalDate`), `status` (`String`) | N:1 `Usuario` (`id_usuario`), N:1 `Plano` (`id_plano`) |
| `tb_conteudo` | `Conteudo.java` | `id_conteudo` (`Long`, IDENTITY) | `versao` (`@Version Long`), `titulo` (NOT NULL), `descricao` (`TEXT`), `tipo` (`String`) | `@Inheritance(JOINED)` pai de `Filme` e `Serie`; N:1 `Administrador` (`id_administrador`); N:M `Genero`; N:M `ListaDesejo`; 1:N `Avaliacao`, `Historico` |
| `tb_filme` | `Filme.java` | `id_conteudo` (`Long`, PK+FK `tb_conteudo`) | `url_filme` (`String`), `duracao_minutos` (`Integer`) | Herda de `Conteudo` |
| `tb_serie` | `Serie.java` | `id_conteudo` (`Long`, PK+FK `tb_conteudo`) | *(somente chave herdada)* | Herda de `Conteudo`; 1:N `Temporada` |
| `tb_temporada` | `Temporada.java` | `id_temporada` (`Long`, IDENTITY) | `numero_temporada` (`Integer`, NOT NULL) | N:1 `Serie` (`id_serie`); 1:N `Episodio` |
| `tb_episodio` | `Episodio.java` | `id_episodio` (`Long`, IDENTITY) | `nome_episodio`, `numero_episodio`, `duracao_minutos`, `url_episodio` | N:1 `Temporada` (`id_temporada`) |
| `tb_genero` | `Genero.java` | `id_genero` (`Long`, IDENTITY) | `nome` (NOT NULL, UNIQUE), `descricao` | N:M `Conteudo` (`mappedBy = "genero"`) |
| `tb_conteudo_genero` | `@JoinTable` em `Conteudo.java` | Join table | `id_conteudo` (FK), `id_genero` (FK) | Liga `tb_conteudo` e `tb_genero` |
| `tb_lista_desejo` | `ListaDesejo.java` | `id_lista` (`Long`, IDENTITY) | `nome` (NOT NULL), `data_criacao` (`LocalDateTime`) | N:1 `Usuario` (`id_usuario`); N:M `Conteudo` |
| `tb_lista_conteudo` | `@JoinTable` em `ListaDesejo.java` | Join table | `id_lista` (FK), `id_conteudo` (FK) | Liga `tb_lista_desejo` e `tb_conteudo` |
| `tb_avaliacao` | `Avaliacao.java` | `id` (`Long`, IDENTITY) | `nota` (`Double`) | N:1 `Usuario` (`id_usuario`), N:1 `Conteudo` (`id_conteudo`) |
| `tb_historico` | `Historico.java` | `id` (`Long`, IDENTITY) | `timestamp` (`LocalDateTime`) | N:1 `Usuario` (`id_usuario`), N:1 `Conteudo` (`id_conteudo`) |
| `tb_recomendacao` | `Recomendacao.java` | `id` (`Long`, IDENTITY) | `motivo` (`String`) | N:1 `Usuario` (`id_usuario`), N:1 `Conteudo` (`id_conteudo`) |

> **Nota sobre `tb_plano`:** tanto em `Plano.java` quanto em `sql/1_ddl_tabelas.sql` e `README.md`, a coluna PK de `tb_plano` se chama `id_assinatura` (provável resquício de modelagem), embora a entidade represente um plano e `tb_assinatura` referencie `tb_plano(id_assinatura)` via `id_plano`.

### Herança `JOINED` em `Conteudo`
Em `Conteudo.java`, `@Inheritance(strategy = InheritanceType.JOINED)` cria `tb_conteudo` para atributos comuns e tabelas filhas `tb_filme` e `tb_serie` compartilhando `id_conteudo` como PK e FK. Isso faz com que `@Version` (`versao`) declarado em `Conteudo` proteja automaticamente tanto filmes quanto séries (ver [bloqueio-otimista.md](./bloqueio-otimista.md)). Observação: `Conteudo` ainda é uma classe concreta (não `abstract`), com comentário no código `//tlvz representar como classe abstrata dps...`.

## 3. Comparativo: Entidades JPA vs. Schema SQL do Supabase

Existem **dois modelos físicos diferentes** no mesmo repositório (fontes: `entities/*.java` vs. `sql/1_ddl_tabelas.sql` e `README.md`):

| Aspecto | Código JPA (usado pela API) | Scripts SQL Supabase (`sql/1_ddl_tabelas.sql`) |
|---|---|---|
| Chave de `tb_usuario` | `Long` (`IDENTITY`) | `uuid` (FK para `auth.users(id) ON DELETE CASCADE`) |
| Papéis / Administrador | Tabela separada `tb_administrador` | Coluna `cargo` em `tb_usuario` (`CLIENTE` / `ADMIN`); sem `tb_administrador` |
| Criador em `tb_conteudo` | `id_administrador` (`Long` -> `tb_administrador`) | `id_usuario` (`uuid` -> `tb_usuario`) |
| Coluna `versao` (`@Version`) | Presente em `tb_conteudo` (`Long`) | **Ausente** |
| Coluna `senha` em `tb_usuario` | `varchar(50) NOT NULL` | `varchar(255)` (nullable; omitida no `README.md`) |
| `CHECK` de `tipo_plano` | Validado via enum Java (`TipoPlano`) | `CHECK (tipo_plano IN ('BASICO', 'PADRAO', 'PREMIUM'))` no DDL |
| PK composta em join tables | Gerenciada pelo Hibernate (`@JoinTable`) | Explícita: `PRIMARY KEY (id_conteudo, id_genero)` e `PRIMARY KEY (id_lista, id_conteudo)` |
| `ON DELETE CASCADE` | Não configurado no mapeamento JPA | Explícito na maioria das FKs (`ON DELETE CASCADE` / `SET NULL`) |
| RLS e Trigger Auth | Não aplicados | 15 tabelas com RLS, 26 políticas (`sql/2_rls_politicas.sql`) e trigger (`sql/3_triggers_auth.sql`) |

## Páginas Relacionadas
- [Row Level Security (RLS)](./rls-seguranca.md)
- [Modelagem NoSQL (MongoDB)](./mongodb-nosql.md)
- [Bloqueio Otimista](./bloqueio-otimista.md)
- [Catálogo de Endpoints](./endpoints.md)
