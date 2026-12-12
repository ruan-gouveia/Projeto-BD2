---
type: topic
title: Object Storage (Cloudflare R2 e Protocolo S3)
description: Implementação de armazenamento de capas/imagens com Cloudflare R2, SDK MinIO e CDN no projeto externo de DAW III (badplay-backend e badplay-frontend).
status: implementado
resource: https://github.com/ruan-gouveia/badplay-backend
sources:
  - docs/raw/relatorio-projeto-bd2.md
  - https://github.com/ruan-gouveia/badplay-backend (pom.xml, MinioConfig.java, FileService.java, ArquivoController.java, FilmeController.java, FilmeService.java, SerieController.java, Conteudo.java, application.properties)
  - https://github.com/ruan-gouveia/badplay-frontend (CardConteudo.tsx, ModalImportarSerie.tsx)
tags:
  - object-storage
  - cloudflare-r2
  - s3
  - minio
  - cdn
  - daw3
timestamp: 2026-12-08T14:42:00-03:00
---

# Object Storage (Cloudflare R2 e Protocolo S3)

> **Status:** `implementado` *(atividade realizada à parte, fora deste repositório, no projeto de DAW III: [badplay-backend](https://github.com/ruan-gouveia/badplay-backend) e [badplay-frontend](https://github.com/ruan-gouveia/badplay-frontend))*.

## 1. Contexto e Arquitetura Geral

Fontes: `docs/raw/relatorio-projeto-bd2.md` (seção 2.5) e verificação direta via GitHub CLI (`gh`) nos repositórios `ruan-gouveia/badplay-backend` e `ruan-gouveia/badplay-frontend`.

Para evitar armazenar arquivos binários (posters/capas de filmes e séries) no PostgreSQL, o projeto de DAW III adota **Object Storage** compatível com o protocolo **AWS S3**:

- **Provedor:** Cloudflare R2 (acesso público de leitura atuando como CDN).
- **Bucket:** `badplay-imagens` (`minio.bucket.name=badplay-imagens`).
- **Cliente S3 no back-end:** SDK oficial do MinIO (`io.minio:minio:8.5.7` no `pom.xml` do `badplay-backend`, Spring Boot 4.0.5 + Java 21).
- **Segurança das credenciais S3:** injetadas por variáveis de ambiente no `application.properties` do `badplay-backend` (`${MINIO_URL}`, `${MINIO_ACCESS_KEY}`, `${MINIO_SECRET_KEY}`), com limite de upload de `10MB` (`spring.servlet.multipart.max-file-size=10MB`).

## 2. Implementação Verificada no Back-end (`ruan-gouveia/badplay-backend`)

- **`src/main/java/com/badplay/config/MinioConfig.java`:** instancia o bean `MinioClient` com endpoint e credenciais vindas de `minio.url`, `minio.access.key` e `minio.access.secret`.
- **`src/main/java/com/badplay/service/FileService.java`:**
  - `uploadArquivo(MultipartFile arquivo)`: verifica a existência do bucket (`bucketExists`) e cria caso necessário (`makeBucket`), gera nome único no formato `UUID.randomUUID() + "-" + arquivo.getOriginalFilename()` e envia o stream via `putObject` preservando `contentType`.
  - `buscarArquivo(String nomeArquivo)`: recupera o objeto via `getObject` retornando `InputStream`.
- **`src/main/java/com/badplay/controller/FilmeController.java` e `SerieController.java`:** recebem `POST` e `PUT` em `multipart/form-data` com `@RequestPart("dados")` e `@RequestPart("capa") MultipartFile` (opcional no `PUT`).
- **`src/main/java/com/badplay/service/FilmeService.java`:** chama `fileService.uploadArquivo(capa)` e persiste apenas o nome do arquivo retornado no campo `capaUrlMinio`.
- **`src/main/java/com/badplay/entity/Conteudo.java`:** superclasse `abstract` (`@Inheritance(strategy = InheritanceType.JOINED)`) que guarda o metadado `capaUrlMinio` em `tb_conteudo` (além de `anoLancamento` e `planoMinimo`).
- **`src/main/java/com/badplay/controller/ArquivoController.java`:** expõe `GET /api/arquivos/{nomeArquivo}` (`@Hidden` no Swagger) como rota auxiliar de leitura via `InputStreamResource`.

## 3. Implementação Verificada no Front-end (`ruan-gouveia/badplay-frontend`)

- **Upload via integração TMDb (`src/components/admin/ModalImportarSerie.tsx`):** busca dados na API do TMDb (`NEXT_PUBLIC_TMDB_API_KEY`), baixa o pôster (`https://image.tmdb.org/t/p/w500...`) como `File`, monta um `FormData` com as partes `dados` (JSON) e `capa` (imagem) e envia via `multipart/form-data` para o back-end.
- **Consumo direto via CDN (`src/components/shared/CardConteudo.tsx`):** monta a URL pública diretamente com `` `${process.env.NEXT_PUBLIC_R2_URL}/${nome}` `` (usando `capaUrlMinio`), entregando as imagens pela CDN do Cloudflare R2 sem passar pelo servidor Java.

## 4. Relação com Este Repositório (`Projeto-BD2`)

Este repositório (`Projeto-BD2`) concentra os laboratórios de **Cache Aside com Redis**, **Bloqueio Otimista** e **ACID/CAP com Histórico Assíncrono** sobre a API Spring Boot local; por isso, não duplica o código de Object Storage, que vive nos repositórios de DAW III citados acima.

## Páginas Relacionadas
- [Visão Geral](./visao-geral.md)
- [Modelo de Dados](./modelo-de-dados.md)
- [Escalabilidade de Banco de Dados](./escalabilidade.md)
- [ACID, CAP e PACELC](./acid-cap.md)
