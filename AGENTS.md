# AGENTS.md — Governança da LLM Wiki do Projeto BadPlay (BD2)

Este repositório mantém uma **LLM Wiki** em `docs/wiki/` baseada na arquitetura de **Karpathy (LLM Wiki)** e estruturada no padrão **OKF (Open Knowledge Format)**. Todo agente de IA que trabalhar neste repositório deve ler e obedecer às regras abaixo.

---

## 1. Estrutura da Base de Conhecimento

```text
docs/
  raw/      # Fontes originais arquivadas e sanitizadas (somente leitura; não editar manualmente)
  wiki/     # Camada compilada e mantida pelo agente
    index.md            # Catálogo com link e resumo de uma linha para cada página
    log.md              # Registro cronológico (data e resumo) de cada atualização
    visao-geral.md      # Minimundo, stack real e como rodar
    arquitetura.md      # Módulos, camadas e fluxo de requisição
    modelo-de-dados.md  # Tabelas, relacionamentos (Mermaid) e comparativo JPA vs. SQL
    endpoints.md        # Referência dos endpoints REST implementados
    <tema>.md           # Uma página por tema realmente presente no projeto ou no relatório
```

---

## 2. Padrão OKF (Open Knowledge Format)

Toda página em `docs/wiki/` deve iniciar com um bloco **YAML frontmatter** válido contendo:

```yaml
---
type: overview | architecture | data-model | api-reference | topic | index | log
title: Título legível da página
description: Resumo conciso em uma linha.
status: implementado | parcial | planejado | ativo
resource: caminho/relativo/no/repositorio
sources:
  - lista/de/arquivos/consultados
tags:
  - tag-1
  - tag-2
timestamp: YYYY-MM-DDTHH:MM:SS-03:00
---
```

- `type` é obrigatório em todos os documentos OKF.
- `timestamp` deve ser atualizado em ISO-8601 sempre que a página for modificada.

---

## 3. Regras Obrigatórias da Wiki

1. **O código é a verdade sobre o que está implementado.** Em caso de conflito entre código, scripts SQL, `README.md` e relatório, documente o comportamento real do código como estado atual e aponte a divergência na própria página do tema.
2. **Indique o status em cada tema:** deixe explícito no frontmatter e no corpo se o tema está `implementado`, `parcial` ou `só planejado`.
3. **Cite sempre a fonte de cada informação:** indique o arquivo do código, script SQL, `README.md` ou relatório de onde o dado foi extraído.
4. **Não invente:** qualquer informação que não possa ser confirmada nos arquivos do repositório deve ser explicitamente sinalizada como não confirmável na página correspondente (ou omitida se sem fonte).
5. **Use links Markdown relativos** entre as páginas da wiki (ex.: `[modelo-de-dados.md](./modelo-de-dados.md)`).
6. **Segurança estrita (zero segredos):** **nunca** copie senhas, tokens, chaves de API, credenciais ou strings de conexão (como URLs JDBC com host/usuário/senha de `application-neon.properties` ou credenciais de banco) para `docs/wiki/` nem para `docs/raw/`.
7. **Não altere fontes originais sem solicitação:** ao atualizar ou revisar a wiki, não modifique o código-fonte, o `README.md` da raiz nem o relatório original em `docs/Relatório do Projeto de Banco de Dados II.md`.

---

## 4. Gatilhos de Manutenção Automática

### 4.1 Mudanças no código que afetam a wiki
Sempre que uma mudança no código, configurações ou scripts SQL afetar qualquer informação documentada na wiki (entidades, endpoints, regras de negócio, cache, concorrência, assincronismo, RLS, stack ou divergências):
1. Atualize as páginas afetadas em `docs/wiki/` (incluindo o campo `timestamp` e `status` no frontmatter OKF).
2. Atualize `docs/wiki/index.md` caso páginas tenham sido criadas, renomeadas, removidas ou mudado de status/resumo.
3. Adicione uma nova entrada datada em `docs/wiki/log.md` resumindo o que mudou.

### 4.2 Comando `"revisar wiki"`
Quando o usuário pedir **`revisar wiki`**:
1. Leia `docs/wiki/index.md` e todas as páginas em `docs/wiki/`.
2. Compare cada afirmação, status, entidade, endpoint, configuração e script contra o estado atual do código-fonte e de `sql/`, `pom.xml`, `docker-compose.yml` e `application*.properties`.
3. Verifique **todos os links Markdown relativos** em `docs/wiki/` (internos entre páginas e para `../raw/` ou arquivos do projeto) procurando links quebrados ou páginas órfãs fora de `index.md`.
4. Verifique se há vazamento acidental de senhas, tokens ou strings de conexão em `docs/wiki/` ou `docs/raw/`.
5. Valide se todos os arquivos em `docs/wiki/` possuem frontmatter OKF completo e válido.
6. Corrija informações desatualizadas e links quebrados e registre a revisão em `docs/wiki/log.md`.
