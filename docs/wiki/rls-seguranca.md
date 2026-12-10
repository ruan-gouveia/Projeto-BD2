---
type: topic
title: Row Level Security (RLS) e Segurança no Banco
description: Políticas RLS, trigger de integração com auth.users no Supabase e confronto com o estado atual da API Spring Boot.
status: parcial
resource: sql/2_rls_politicas.sql
sources:
  - sql/1_ddl_tabelas.sql
  - sql/2_rls_politicas.sql
  - sql/3_triggers_auth.sql
  - README.md
  - docs/raw/relatorio-projeto-bd2.md
  - src/main/java/br/edu/ifpb/es/daw/entities/Usuario.java
  - src/main/java/br/edu/ifpb/es/daw/entities/Administrador.java
  - pom.xml
tags:
  - rls
  - seguranca
  - supabase
  - postgresql
  - rbac
timestamp: 2026-12-08T14:42:00-03:00
---

# Row Level Security (RLS) e Segurança no Banco

> **Status:** `parcial` *(atividade realizada à parte no ambiente externo do Supabase; os scripts SQL estão versionados neste repositório em `sql/`, mas a API Spring Boot local não integra com o Supabase)*
> - **Scripts SQL (Supabase):** `implementado` em `sql/1_ddl_tabelas.sql`, `sql/2_rls_politicas.sql` e `sql/3_triggers_auth.sql` (15 tabelas com RLS habilitado, 26 políticas e 1 trigger).
> - **Integração na API Spring Boot deste repositório:** `fora de escopo` — a API local foca nos laboratórios de Redis, bloqueio otimista e ACID/CAP, usando schema JPA próprio.

## 1. Arquitetura de Defesa em Profundidade (Scripts SQL / Supabase)

Fontes: `docs/raw/relatorio-projeto-bd2.md` (seção 2.1), `README.md`, `sql/1_ddl_tabelas.sql`, `sql/2_rls_politicas.sql`, `sql/3_triggers_auth.sql`.

A proposta do laboratório de RLS usa o **Supabase (PostgreSQL)** para aplicar controle de acesso diretamente no SGBD via `auth.uid()` (extraído do token JWT do usuário autenticado) e roles `anon` e `authenticated`:

1. **Provisionamento automático de usuário (`sql/3_triggers_auth.sql`):**
   - Função `public.cadastrar_usuario_automaticamente()` (`SECURITY DEFINER`) acionada pelo trigger `on_auth_user_created` (`AFTER INSERT ON auth.users`).
   - Espelha cada novo registro de `auth.users` em `public.tb_usuario`, usando `new.id` (`uuid`), `new.email`, `COALESCE(new.raw_user_meta_data->>'nome', 'Novo Usuário')` e `cargo = 'CLIENTE'`.
2. **Habilitação global de RLS (`sql/2_rls_politicas.sql`):**
   - `ENABLE ROW LEVEL SECURITY` aplicado a todas as **15 tabelas** de `public` definidas em `sql/1_ddl_tabelas.sql`.

## 2. Catálogo Completo das 26 Políticas RLS (`sql/2_rls_politicas.sql`)

| Categoria | Tabela | Política | Roles | Ação | Regra (`USING` / `WITH CHECK`) |
|---|---|---|---|---|---|
| Perfil | `tb_usuario` | `Privacidade de Perfil` | `authenticated` | `ALL` | `USING (id_usuario = auth.uid())` |
| Catálogo (Leitura) | `tb_conteudo`, `tb_filme`, `tb_serie`, `tb_temporada`, `tb_episodio`, `tb_genero`, `tb_plano`, `tb_conteudo_genero` | `Leitura Publica ...` (8 políticas) | `anon`, `authenticated` | `SELECT` | `USING (true)` |
| Catálogo (Escrita RBAC) | `tb_conteudo`, `tb_filme`, `tb_serie`, `tb_temporada`, `tb_episodio`, `tb_genero`, `tb_plano`, `tb_conteudo_genero` | `Admin Modifica ...` (8 políticas) | `authenticated` | `ALL` | `USING (EXISTS (SELECT 1 FROM tb_usuario WHERE id_usuario = auth.uid() AND cargo = 'ADMIN'))` |
| Isolamento Estrito | `tb_assinatura` | `Isolamento Assinatura` | `authenticated` | `ALL` | `USING (id_usuario = auth.uid())` |
| Isolamento Estrito | `tb_lista_desejo` | `Isolamento Lista` | `authenticated` | `ALL` | `USING (id_usuario = auth.uid())` |
| Isolamento Estrito | `tb_lista_conteudo` | `Isolamento Conteudo da Lista` | `authenticated` | `ALL` | `USING (EXISTS (SELECT 1 FROM tb_lista_desejo l WHERE l.id_lista = tb_lista_conteudo.id_lista AND l.id_usuario = auth.uid()))` |
| Isolamento Estrito | `tb_recomendacao` | `Isolamento Recomendacoes` | `authenticated` | `ALL` | `USING (id_usuario = auth.uid())` |
| Histórico | `tb_historico` | `Leitura do Historico` | `authenticated` | `SELECT` | `USING (id_usuario = auth.uid())` |
| Histórico | `tb_historico` | `Delecao do Historico` | `authenticated` | `DELETE` | `USING (id_usuario = auth.uid())` |
| Histórico (Regra de Assinatura) | `tb_historico` | `Assinante Ativo Assiste` | `authenticated` | `INSERT` | `WITH CHECK (id_usuario = auth.uid() AND EXISTS (SELECT 1 FROM tb_assinatura a WHERE a.id_usuario = auth.uid() AND a.status = 'ATIVA' AND a.data_fim >= CURRENT_DATE))` |
| Avaliações | `tb_avaliacao` | `Leitura Publica Avaliacoes` | `anon`, `authenticated` | `SELECT` | `USING (true)` |
| Avaliações | `tb_avaliacao` | `Escrita Privada Avaliacoes` | `authenticated` | `ALL` | `USING (id_usuario = auth.uid())` |

> **Detalhe SQL:** Em `sql/2_rls_politicas.sql`, políticas `FOR ALL` definem `USING (...)` sem `WITH CHECK` explícito; no PostgreSQL, quando `WITH CHECK` é omitido, a expressão de `USING` também é usada para checar `INSERT`/`UPDATE`. Note ainda que `tb_historico` não possui política de `UPDATE` (apenas `SELECT`, `DELETE` e `INSERT`).

## 3. Diferenças em relação à API Spring Boot Deste Repositório

Fontes: `pom.xml`, `application.properties`, `entities/Usuario.java`, `entities/Administrador.java`, `service/HistoricoService.java`.

Como o laboratório de RLS foi executado à parte diretamente no Supabase:
1. Os scripts de `sql/` **não são executados** pelo Docker Compose nem pelo Spring Boot deste repositório (que usa `ddl-auto=update`).
2. `Usuario.java` usa `Long` autoincremental e não possui coluna `cargo`; administradores ficam em tabela separada `tb_administrador`.
3. A API deste repositório não tem `spring-boot-starter-security`, autenticação JWT nem propagação de `auth.uid()` ao PostgreSQL.
4. `HistoricoService.registrar()` **não** verifica se o usuário possui assinatura ativa, ao contrário da política `Assinante Ativo Assiste` no SQL.
5. O `README.md` resume 16 das 26 políticas definidas em `sql/2_rls_politicas.sql`.

## Páginas Relacionadas
- [Modelo de Dados](./modelo-de-dados.md)
- [Arquitetura](./arquitetura.md)
