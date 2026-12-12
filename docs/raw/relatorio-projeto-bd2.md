# Relatório do Projeto de Banco de Dados II

## Sistema de Streaming BadPlay

Equipe:

* Arthur Henrique Firmino \- Github: [4rthurhr](https://github.com/4rthurhr)  
* José Arthur \- Github: [JoseArthurAlmeida](https://github.com/JoseArthurAlmeida)  
* Mateus Miranda \- Github: [Mateus23-silva](https://github.com/Mateus23-silva)  
* Ruan Gouveia \- Github: [ruan-gouveia](https://github.com/ruan-gouveia)

# **1\. Introdução do Minimundo**

## **1.1. Descrição do Projeto**

## O **BadPlay** é um sistema de streaming de conteúdo digital que oferece filmes e séries a usuários assinantes. O sistema gerencia o cadastro de usuários, as assinaturas, o catálogo de conteúdos, o histórico de reproduções, as avaliações, as listas de desejos e as recomendações entre usuários.

## Minimundo. Cada usuário se cadastra informando seus dados pessoais (nome, e-mail, senha e data de nascimento) e pode contratar uma assinatura mensal, escolhendo entre os planos básico, padrão e premium. A assinatura possui data de início, data de fim e um status, que pode ser ativa ou cancelada.

## O catálogo é formado por filmes e séries. As séries são organizadas em temporadas, e cada temporada em episódios. Todo conteúdo possui título, descrição e ano de lançamento, e pode pertencer a um ou mais gêneros, como comédia, drama, ação e documentário.

## Os usuários podem assistir aos conteúdos, e o sistema registra o histórico das reproduções. Também podem avaliá-los com uma nota de 1,0 a 5,0 estrelas, criar listas de desejos com o nome que preferirem para organizar os conteúdos, e recomendar conteúdos a outros usuários, informando o motivo e um comentário. O administrador gerencia o catálogo, adicionando, removendo e classificando os conteúdos.

**Atores:** Usuário (assinante) e Administrador.

**Regras de negócio principais:** (1) todo conteúdo é obrigatoriamente um filme ou uma série; (2) toda temporada pertence a uma única série e todo episódio a uma única temporada; (3) a nota de avaliação fica entre 1,0 e 5,0; (4) uma lista de desejos pertence a um único usuário; (5) apenas o administrador altera o catálogo.

## Tecnologias: PostgreSQL/Supabase (Row Level Security), MongoDB, Redis (cache aside), Spring Boot e Object Store. O uso de cada uma é detalhado nas seções por laboratório

## 

## **1.2. Modelo Conceitual**

*Figura 1 – Modelo conceitual do BadPlay.*

![Modelo conceitual do BadPlay](../../Esquemas/esquema-conceitual.png)

O modelo é composto por dez entidades: **Usuario, Plano, Administrador, Conteudo, Genero, Lista\_Desejo, Filmes, Series, Temporada e Episodio**. Conteudo concentra os dados comuns (título, descrição, tipo e ano de lançamento) e se especializa em Filmes ou Series, de forma disjunta e total: todo conteúdo é exatamente um dos dois. Uma série possui uma ou mais temporadas, e cada temporada possui um ou mais episódios. A duração fica nos subtipos: no filme e em cada episódio.

**2\. Relatório por Laboratório**

## **2.1 Row Level Security (RLS)**

**Responsáveis:** Arthur Henrique Firmino, José Arthur, Mateus Miranda e Ruan Gouveia.

O presente tópico descreve a implementação de segurança a nível de linha aplicada ao banco de dados do BadPlay na disciplina de Desenvolvimento de Aplicações Web II. Devido à natureza da plataforma, que lida com dados sensíveis de usuários como histórico de visualização, informações de assinaturas e listas privadas, garantir o isolamento das informações diretamente na camada de banco de dados tornou-se um requisito fundamental para a segurança da aplicação.

A ferramenta escolhida para hospedar o banco de dados PostgreSQL foi o Supabase, que oferece integração nativa entre seu sistema de autenticação (auth.users) e as políticas do banco de dados (Policies). A adoção do RLS permitiu criar uma arquitetura de "Defesa em Profundidade", onde as regras de negócio são aplicadas não apenas no back-end, mas também interceptadas e validadas pelo próprio SGBD, mitigando riscos de acesso indevido.

Implementação e Arquitetura:

A tabela tb\_usuario foi estruturada para utilizar o identificador único universal (UUID) gerado pelo provedor de identidade do Supabase como sua Chave Primária. Para automatizar o processo, foi desenvolvido um Gatilho de Banco de Dados (Database Trigger) acionado no evento de AFTER INSERT na tabela interna auth.users, que reflete automaticamente o novo usuário na tabela pública tb\_usuario, atribuindo-lhe o cargo (Role) padrão de 'CLIENTE'.

As políticas de acesso foram divididas em três grandes categorias de regras de negócio:

1. Isolamento Total (Privacidade Estrita): Tabelas como tb\_historico, tb\_lista\_desejo e tb\_assinatura receberam políticas restritivas onde a operação só é permitida se o ID do usuário da linha corresponder ao ID do usuário autenticado no token JWT (auth.uid()). Isso torna fisicamente impossível que um usuário acesse o histórico ou os dados de pagamento de outro.

2. Role-Based Access Control (RBAC) no Catálogo: Para as tabelas do catálogo (Conteúdos, Filmes, Séries, Temporadas e Episódios), implementou-se uma política de leitura pública (USING (true)). No entanto, para as operações de modificação (Insert, Update, Delete), a política do RLS realiza uma subconsulta para verificar se o usuário logado possui a coluna cargo definida como 'ADMIN', barrando alterações de clientes comuns nativamente.

3. Leitura Pública e Escrita Privada (Avaliações): Na entidade de avaliações, aplicou-se o padrão em que qualquer usuário (até mesmo anônimos) possui permissão de SELECT para visualizar as notas dos filmes, mas as operações de escrita, atualização e exclusão são restritas estritamente ao autor da avaliação.

[identificador do dashboard Supabase omitido]

**Scripts SQL (Supabase):**

* [1\_ddl\_tabelas.sql](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/sql/1_ddl_tabelas.sql) — estrutura das tabelas.  
* [2\_rls\_politicas.sql](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/sql/2_rls_politicas.sql) — políticas de Row Level Security.  
* [3\_triggers\_auth.sql](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/sql/3_triggers_auth.sql) — trigger de integração entre auth.users e tb\_usuario.

## **2.2 Modelagem NoSQL Orientada a Documentos \- MongoDB**

**Responsável:** Ruan Gouveia dos Santos

Esta seção detalha o processo de adaptação do modelo relacional do BadPlay para um esquema flexível orientado a documentos, utilizando o MongoDB. Enquanto o modelo relacional exige um alto grau de normalização, resultando em cerca de 15 tabelas, a modelagem NoSQL exigiu uma mudança de paradigma focada nos padrões de acesso aos dados.

A estratégia arquitetural adotada seguiu a regra de ouro da modelagem de documentos: "dados que são acessados juntos, devem ser armazenados juntos". Com base nisso, o diagrama relacional foi otimizado e condensado em apenas quatro coleções principais: usuarios, conteudos, avaliacoes e historico.

*Figura 2 – Diagrama da modelagem orientada a documentos do BadPlay.*  
![Diagrama da modelagem orientada a documentos do BadPlay](../../Esquemas/esquema-documentos-mongo.jpeg)

Implementação e Arquitetura: 

Para estruturar as coleções, foram aplicados dois conceitos fundamentais do MongoDB: Embedding (Embutimento) e Referencing (Referenciamento).

1. Estratégia de Embedding: Utilizada para dados com forte relação de dependência e cardinalidade finita.

   * Catálogo (conteudos): Em vez de realizar múltiplos JOINs entre tabelas de Série, Temporada, Episódio e Gêneros, o modelo foi unificado. Um documento da coleção conteudos (quando do tipo Série) possui um array interno de temporadas, que por sua vez contém um array embutido de episódios. Os gêneros foram simplificados para um array de Strings dentro do próprio documento.

   * Usuários (usuarios): Os dados da assinatura (plano, valor, data de término e status) e as listas de desejos (com seus respectivos arrays de IDs de filmes) foram embutidos diretamente no documento do usuário, garantindo que o carregamento do perfil retorne todas as informações vitais em uma única consulta ao banco.

2. Estratégia de Referencing: Utilizada para lidar com dados de alta cardinalidade e crescimento ilimitado (Unbounded Arrays).

   * Histórico e Avaliações: Caso o histórico de visualizações ou os comentários fossem embutidos nos documentos de usuarios ou conteudos, o tamanho do documento cresceria indefinidamente a cada nova interação, correndo o risco de ultrapassar o limite rígido de 16MB por documento imposto pelo MongoDB, além de degradar a performance de leitura. Portanto, optou-se por criar as coleções separadas historico e avaliacoes. Esses documentos guardam apenas as informações da ação (timestamp, nota, etc.) e as referências (ObjectIDs) apontando para qual usuário realizou a ação e em qual conteúdo, equilibrando a flexibilidade do NoSQL com a performance em operações de escrita intensiva.

## **2.3 Pesquisa Escalando BD**

**Responsáveis:** Arthur Henrique Firmino, José Arthur, Mateus Miranda e Ruan Gouveia.  
**Link para apresentação:** [https\://canva.link/t590kj249xcnl0l](https://canva.link/t590kj249xcnl0l)

O presente tópico documenta a pesquisa arquitetural sobre estratégias de escalabilidade em Sistemas Gerenciadores de Banco de Dados Relacionais (SGBDR), fundamentada nos princípios de *System Design* e na evolução progressiva de infraestruturas de dados. Um dos postulados centrais dessa abordagem estabelece que a arquitetura não deve ser concebida como uma listagem indiscriminada de tecnologias pré-adotadas, mas sim como uma **escada de decisões** contínua. Nesse modelo, a complexidade computacional e operacional possui um custo elevado e só deve ser incorporada quando um gargalo real e mensurável se manifestar na infraestrutura.

A progressão arquitetural dá-se invariavelmente em um ciclo de três passos:

1. **Aparecimento da Pressão**: Um limite concreto e monitorado é atingido no sistema (como saturação de CPU, enfileiramento de requisições de escrita ou degradação da latência $p95$);  
2. **Entrada da Técnica**: Introduz-se estritamente a peça de menor custo e maior facilidade de reversão capaz de sanar aquela pressão específica;  
3. **Surgimento de um Novo Limite**: Nenhuma intervenção estrutural é isenta de *trade-offs*; cada degrau implementado engendra sua respectiva classe de problemas e custos operacionais.

A evolução divide-se em três grandes blocos estratégicos ordenados pelo custo de implementação e pelo grau de irreversibilidade:

##### **Bloco 01 \- Esgote o Barato**

No ponto de partida habitual (Dia 1), a arquitetura concentra leitura e escrita em um único servidor relacional. Sob estresse de carga, a CPU do servidor pode atingir patamares críticos (ex.: 97%) e a latência de percentil $p95$ elevar-se bruscamente (ex.: 2.500 ms). Antes de fragmentar a topologia, priorizam-se otimizações locais e recursos de baixo atrito:

* **Escalabilidade Vertical (*Scale-Up*) e *Connection Pools*:** Consiste no incremento de hardware da máquina atual (CPU e memória RAM) somado à introdução de um *connection pool* — mecanismo que reutiliza um conjunto controlado de sessões persistentes, extinguindo o custo de abrir e encerrar conexões a cada requisição. Embora reduza expressivamente a contenção de recursos e baixe os tempos de resposta, esse degrau esbarra no teto físico de hardware e no aumento desproporcional de custos dos servidores.  
* **Indexação (B-Tree vs. *Sequential Scan*):** A ausência de índices compele o banco a realizar varreduras sequenciais completas (*sequential scans*), lendo bloco por bloco do disco até localizar a linha desejada. A estruturação de índices baseados em árvores balanceadas (B-Tree) permite que as consultas naveguem diretamente ao registro em poucos saltos lógicos. Grande parte das queixas de lentidão em bancos de dados origina-se em consultas mal indexadas, tendo como contrapartida o consumo adicional de armazenamento e o encarecimento das operações de escrita (`INSERT`, `UPDATE`, `DELETE`), visto que a árvore do índice necessita de constante reordenação.  
* **Camada de Cache em Memória:** Quando o sistema passa a receber centenas de milhares de requisições repetitivas, torna-se ineficiente consultar o disco repetidamente. A inserção de uma camada de cache em memória (como o Redis) posicionada à frente do banco intercepta as leituras idênticas e as responde instantaneamente a partir da memória volátil. O SGBD só é acionado quando o dado não está presente no cache (*cache miss*). O custo desse degrau reside na manutenção da coerência dos dados (desafios de expiração e invalidação na alteração da fonte da verdade), além de sua ineficácia para dados de alta volatilidade que sofrem mutação constante.

##### **Bloco 02 \- Distribua a Leitura**

Em cenários nos quais o perfil de tráfego é amplamente dominado por operações de leitura em relação às de escrita, a carga pode ser distribuída sem a necessidade de romper com o modelo relacional:

* **Réplicas de Leitura:** A topologia é dividida entre um nó **Primário** (exclusivo para absorver transações de escrita) e múltiplos nós secundários (**Réplicas**). As réplicas recebem cópias assíncronas do nó primário e atendem exclusivamente às consultas de leitura roteadas pela camada de aplicação.  
* **Replication Lag e o Limite de Escrita:** A sincronização assíncrona introduz o *replication lag*, período em que o dado retornado por uma réplica pode divergir temporariamente daquilo que acabou de ser persistido no primário. Adicionalmente, esse modelo revela o limite insolúvel de escrita: mesmo diante de inúmeras réplicas, a totalidade das operações de gravação contínua afunilada obrigatoriamente em um único nó. Dispersar escritas mantendo consistência transacional é qualitativamente mais complexo do que balancear leituras.

##### **3\. Bloco 03 \- Reorganize o Dado**

Esgotadas as possibilidades de ajustes superficiais e isolamento de leituras, torna-se imperativo alterar a própria arquitetura e a física de armazenamento dos dados:

* ***Sharding*** **(Particionamento Horizontal Multi-Nó):** Constitui a divisão da base de dados em fatias físicas distintas e distribuídas por múltiplos nós computacionais independentes a partir de uma chave de roteamento (ex.: *hash* do identificador do usuário). Trata-se da única abordagem viável para escalar horizontalmente a capacidade de escrita de um banco relacional, pois distribui a persistência física das linhas e não apenas cópias. Seus custos operacionais, contudo, são rigorosos:  
  * *Hot Shards*: Ocorre quando determinada chave ou partição recebe tráfego desproporcional, concentrando a sobrecarga e recriando o gargalo original de forma isolada em um único nó;  
  * *Consultas Cross-Shard*: Qualquer consulta que não utilize a chave de partição precisa ser disparada simultaneamente contra todos os shards da malha, exigindo que a camada de aplicação agregue e ordene os resultados.  
* **Trabalho Assíncrono (Filas e *Workers*):** Visa retirar do caminho síncrono da requisição as etapas computacionalmente onerosas. Em vez de executar sequencialmente gravação, cálculos analíticos, rankings e notificações, a aplicação executa a gravação indispensável, enfileira o evento em uma fila de mensageria e devolve a resposta de imediato ao cliente, delegando as etapas posteriores a *workers* em segundo plano (*background*). Tal técnica alivia expressivamente a contenção no banco sem exigir a adição de novos servidores de banco.  
* **Particionamento de Tabelas:** Diferente do *sharding*, o particionamento opera dentro dos limites de um mesmo servidor relacional. Tabelas massivas que acumulam bilhões de registros são segmentadas fisicamente (por exemplo, por intervalos de datas ou meses). As consultas que restringem o período varrem exclusivamente a partição solicitada, ignorando o volume integral da tabela e reduzindo consideravelmente a sobrecarga de I/O.  
* **Armazenamento Especializado (Persistência Poliglota):** Consiste em cessar a sobrecarga forçada de um único banco relacional para finalidades para as quais ele não foi projetado. A infraestrutura passa a distribuir as cargas em motores otimizados:  
  * *Contas e Transações:* PostgreSQL (focado em integridade relacional e transações com garantias estritas);  
  * *Sessões e Acesso Rápido:* Redis (chave-valor de leitura rápida em memória RAM);  
  * *Busca Textual:* Elasticsearch (baseado em índices invertidos e algoritmos de relevância);  
  * *Arquivos Grandes e Mídias:* *Object Storage* (arquivos binários não devem ocupar linhas de tabelas relacionais);  
  * *Analytics e Métricas:* Bancos Colunares (otimizados para agregações massivas sobre bilhões de registros).

##### **4\. A Ordem da Evolução e o Custo da Complexidade**

A progressão arquitetural deve seguir rigorosamente a lógica econômica de mitigação de gargalos: 

1. Otimização de consultas e criação de índices;   
2. Adoção de cache em memória;   
3. Implementação de réplicas de leitura;   
4. Segmentação em partições e processamento assíncrono via filas;  
5. E, unicamente quando a densidade de escrita for incontornável, *Sharding*.

Ambientes distribuídos multi-nó não trazem apenas throughput: trazem complexidade operacional silenciosa. Exigem coordenação contínua (mecanismos de sincronização e retentativas), expõem o sistema a falhas parciais (onde componentes caem ou retornam em momentos díspares) e dificultam profundamente a depuração, visto que uma única requisição passa a transitar por múltiplos subsistemas. Portanto, a diretriz primordial de escalabilidade recomenda: inicie simples (aplicação \+ banco) e permita que apenas a demanda real mensurada governe as próximas transições arquiteturais.

## **2.4 Cache Aside com Redis e Spring boot**

**Responsável:**  Arthur Henrique Firmino, José Arthur, Mateus Miranda e Ruan Gouveia. 

Esta seção apresenta a camada de cache distribuído em memória aplicada ao catálogo de filmes do BadPlay, utilizando **Redis** integrado ao **Spring Boot** via Spring Cache (@EnableCaching e RedisCacheManager). Como os endpoints de leitura do catálogo (GET /api/filmes e GET /api/filmes/{id}) concentram o maior volume de requisições, adotou-se o padrão **Cache Aside** (*Lazy Loading*) para reduzir consultas SQL no PostgreSQL (incluindo o carregamento de gêneros em tb\_conteudo\_genero). No *cache hit*, o dado é retornado diretamente da memória do Redis; no *cache miss*, o serviço consulta o banco relacional, grava o resultado no Redis com tempo de expiração (TTL) e o devolve ao cliente.

**Infraestrutura e Configuração (docker-compose.yml e CacheConfig):**

* Provisionamento do Redis: O serviço badplay-redis usa a imagem redis:7-alpine, exposto localmente (127.0.0.1:6379:6379), com healthcheck via redis-cli ping e persistência em disco desativada (--save "" \--appendonly no). Definiu-se limite de 256 MB e política de despejo allkeys-lru (Least Recently Used).  
* Serialização JSON Tipada: Configurou-se o Jackson2JsonRedisSerializer tipado por DTO (FilmeResponseDTO.class e FilmesPageResponseDTO.class) com JavaTimeModule habilitado (WRITE\_DATES\_AS\_TIMESTAMPS desativado), evitando problemas de serialização com proxies lazy do Hibernate e records Java.  
* Caches Ativos e TTL com Jitter: A classe CacheNames define os dois caches sob o prefixo badplay:: filmes (TTL base de 15 minutos) e filmes-lista (TTL base de 5 minutos), ambos com jitter (comJitter) de ±10% para evitar expiração simultânea em massa.  
* Consciência Transacional e Degradação Graciosa: O RedisCacheManager usa .transactionAware(), adiando invalidações (evict) para após o COMMIT no PostgreSQL. Além disso, CacheConfig registra um CacheErrorHandler que apenas loga falhas (WARN) caso o Redis fique indisponível, mantendo o atendimento pelo banco relacional.

**Fluxo de Leitura, Proteções e Invalidação (FilmeService e FilmeController):**

1. Consulta por ID (buscarPorId): Anotado com @Cacheable(cacheNames \= CacheNames.FILMES, key \= "\#id", sync \= true) e @Transactional(readOnly \= true). O atributo sync \= true serializa requisições concorrentes para uma mesma chave ausente, prevenindo cache stampede. Para evitar cache penetration em IDs inexistentes (mantendo disableCachingNullValues() ativo), o serviço retorna o sentinela FilmeResponseDTO.AUSENTE, e o FilmeController responde 404 Not Found quando dto.idConteudo() \== null.  
2. Listagem Paginada (listarTodos): Utiliza o record concreto FilmesPageResponseDTO (já que Page\<T\> não possui construtor padrão para desserialização JSON), anotado com @Cacheable(cacheNames \= CacheNames.FILMES\_LISTA, key \= "\#pageable.pageNumber \+ ':' \+ \#pageable.pageSize \+ ':' \+ \#pageable.sort", sync \= true).  
3. Invalidação na Escrita (salvar, atualizar, deletar): Os métodos de mutação usam @Caching(evict \= ...) dentro de blocos @Transactional, limpando FILMES\_LISTA (allEntries \= true) e a chave correspondente em FILMES para evitar dados obsoletos.

| Cache / Chave no Redis | Tipo Serializado | TTL Base (±10%) | Invalidação |
| :---- | :---- | :---- | :---- |
| badplay:filmes::\<id\> | FilmeResponseDTO | 15 minutos | salvar, atualizar, deletar (por chave) |
| badplay:filmes-lista::\<pag\>:\<tam\>:\<ord\> | FilmesPageResponseDTO | 5 minutos | salvar, atualizar, deletar (allEntries \= true) |

Em termos do teorema CAP (detalhado na **seção 2.6.5**), a camada de cache opera sob uma escolha **AP**, priorizando disponibilidade e baixa latência mesmo diante de falhas no Redis e aceitando consistência eventual até a expiração pelo TTL.

**Arquivos da implementação (branch dev):**

**Núcleo do cache**

* [CacheConfig.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java): ativa o cache e configura Redis, serialização JSON, TTL com jitter e tratamento de falhas.  
* [CacheNames.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/config/CacheNames.java): define os nomes dos caches.  
* [FilmeService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java): aplica cache nas consultas e invalida entradas ao cadastrar, atualizar ou excluir filmes.  
* [FilmeController.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/controller/FilmeController.java): expõe os endpoints e trata o sentinela de filme inexistente.

**DTOs e suporte**

* [FilmeResponseDTO.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/dto/FilmeResponseDTO.java): DTO usado no cache por ID, incluindo o sentinela para resultado ausente.  
* [FilmesPageResponseDTO.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/dto/FilmesPageResponseDTO.java): DTO concreto usado para armazenar listas paginadas.  
* [FilmeRepository.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/repository/FilmeRepository.java): fonte das consultas ao banco quando ocorre cache miss.  
* [pom.xml](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/pom.xml): inclui a dependência do Redis.  
* [application.properties](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/resources/application.properties): configura conexão e logs do Redis.  
* [docker-compose.yml](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/docker-compose.yml): provisiona o Redis local.

## 

## **2.5 Object Storage no projeto**

**Responsável:** Ruan Gouveia dos Santos  
**Link para o repositório:** [https\://github.com/ruan-gouveia/badplay-backend](https://github.com/ruan-gouveia/badplay-backend)

O presente tópico descreve a implementação de armazenamento realizada no BadPlay, projeto desenvolvido de ponta a ponta para a disciplina de Desenvolvimento de Aplicações Web III. O BadPlay consiste em uma plataforma de streaming de vídeo baseada no modelo SaaS (Software as a Service), estruturada com regras de negócio reais do mercado. A aplicação contempla o gerenciamento de um vasto catálogo de filmes e séries, controle de acesso de usuários restrito por planos de assinatura (Básico, Padrão e Premium) e módulos de interação social, como criação de listas de desejos e sistema de avaliações.

Construída sob uma arquitetura moderna utilizando Next.js no front-end e Java com Spring Boot no back-end, a natureza da plataforma exige alta disponibilidade e o carregamento instantâneo de dezenas de imagens, como posters de filmes, simultaneamente. Por essa razão, a estratégia de persistência de dados tornou-se um ponto de atenção central, exigindo a separação entre dados textuais/relacionais e arquivos binários.

Para o gerenciamento de arquivos de mídia estáticos da plataforma, especificamente as imagens de capa dos conteúdos, optou-se por não armazenar os arquivos binários no banco de dados relacional PostgreSQL. Essa decisão arquitetural visa evitar a degradação de performance do banco, reduzir custos de armazenamento e garantir que a aplicação se mantenha leve e escalável. Em substituição, foi adotada a arquitetura de Object Storage.

A ferramenta escolhida para atuar como Object Store no projeto foi o Cloudflare R2, um serviço em nuvem de alto desempenho e latência zero, que possui compatibilidade nativa com o Protocolo S3 da Amazon Web Services (AWS). O uso do protocolo S3 garantiu a padronização e a segurança da comunicação entre a nossa API e o serviço de nuvem.

Implementação e Arquitetura: Foi criado um bucket dedicado no Cloudflare R2 denominado badplay-imagens. A integração com o back-end foi realizada através da biblioteca/SDK do MinIO, que implementa o padrão S3 de forma nativa e agnóstica.

A comunicação ocorre através do seguinte fluxo de dados:

1. Upload via S3 (Escrita): Quando o administrador da plataforma importa um novo filme ou série através da integração automatizada com a API do TMDb, o front-end envia o arquivo da imagem via MultipartFile. O serviço em Java intercepta o arquivo, gera um nome único (UUID) e utiliza o protocolo S3 (putObject) para enviar a imagem diretamente para o bucket badplay-imagens no Cloudflare R2.

2. Armazenamento de Metadados: Para manter a integridade relacional sem sobrecarregar o banco de dados, apenas a referência da imagem (o nome da string gerada) é salva na tabela tb\_conteudo no PostgreSQL.

3. Consumo via CDN (Leitura): Para maximizar a performance e reduzir a carga de  processamento e rede no back-end, a leitura das imagens pelo cliente final não passa pelo servidor Java. O bucket no Cloudflare R2 foi configurado para permitir acesso público de leitura, atuando como uma CDN (Content Delivery Network). O front-end monta a URL combinando o endpoint público do R2 com a string armazenada no PostgreSQL, entregando as capas dos filmes e séries aos usuários de forma distribuída e com tempo de resposta na casa de milissegundos.

Segurança: A conexão para escrita e exclusão de arquivos entre a aplicação Spring Boot e o Cloudflare R2 foi garantida utilizando as credenciais de autenticação do protocolo S3 (Access Key e Secret Key). Seguindo as boas práticas de segurança, essas chaves não foram fixadas (hardcoded) no código-fonte, sendo injetadas em tempo de execução de forma segura através de Variáveis de Ambiente mapeadas  no arquivo application.properties.

**Artefatos no Repositório:**

* Serviço de Upload via S3: [FileService.java](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/java/com/badplay/service/FileService.java)  
* Configuração de Conexão (MinIO SDK): [MinioConfig.java](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/java/com/badplay/config/MinioConfig.java)  
* Variáveis de Ambiente (Credenciais): [application.properties](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/resources/application.properties)  
* Dependência do SDK (MinIO): [pom.xml](https://github.com/ruan-gouveia/badplay-backend/blob/main/pom.xml)  
* Entidade com a referência da imagem: [Conteudo.java](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/java/com/badplay/entity/Conteudo.java)  
* Orquestração de upload de Filmes: [FilmeService.java](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/java/com/badplay/service/FilmeService.java)  
* Orquestração de upload de Séries: [SerieService.java](https://github.com/ruan-gouveia/badplay-backend/blob/main/src/main/java/com/badplay/service/SerieService.java)

## **2.6 ACID, CAP**

**Responsável:** José Arthur.

Esta seção analisa as garantias transacionais do núcleo relacional do BadPlay e a decisão de **teorema CAP** adotada em cada ponto do sistema. O núcleo relacional (usuários, catálogo, assinaturas, avaliações e histórico) roda em **PostgreSQL** (PostgreSQL 17 em container Docker no ambiente local), e todas as operações de escrita passam por serviços anotados com \`@Transactional\` do Spring. Sobre essa base foram feitos dois experimentos complementares: **bloqueio otimista** na edição do catálogo e **escrita assíncrona** do histórico de reprodução.

### **2.6.1 Atomicidade (A)**

Uma transação é atômica quando ou todas as suas escritas são efetivadas, ou nenhuma é. No BadPlay isso importa porque uma única operação de negócio grava em mais de uma tabela.

A entidade Conteudo usa @Inheritance(strategy \= InheritanceType.JOINED): cadastrar um filme grava uma linha em tb\_conteudo (título, descrição, tipo) e outra em tb\_filme (URL e duração). Além disso, os gêneros informados geram linhas na tabela de associação tb\_conteudo\_genero. Essas escritas acontecem dentro do mesmo @Transactional em FilmeService.salvar(). Antes de persistir o conteúdo, GeneroService.buscarEntidadesPorIds() verifica se todos os IDs de gênero informados existem; se algum estiver ausente, lança IllegalArgumentException, que é convertida pelo tratamento global em HTTP 400 Bad Request. A exceção causa o rollback da transação, e o banco não fica com um tb\_conteudo órfão, sem o respectivo tb\_filme. A mesma validação e o rollback se aplicam às operações de criação e atualização de séries e filmes.

O mesmo vale para FilmeService.atualizar() e SerieService.atualizar(): a verificação de versão e o UPDATE fazem parte da mesma transação, de modo que não existe estado intermediário em que a versão tenha sido checada mas a alteração não tenha sido gravada. 

**Implementação:** [FilmeService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java), [SerieService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/SerieService.java) e [GeneroService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/GeneroService.java).

### **2.6.2 Consistência (C)**

A consistência é garantida em duas camadas.

**Camada do banco:** o esquema do laboratório é criado pelo Hibernate a partir das entidades (spring.jpa.hibernate.ddl-auto=update), e o PostgreSQL materializa as restrições: chaves estrangeiras (tb\_filme.id\_conteudo → tb\_conteudo, tb\_conteudo.id\_administrador → tb\_administrador e as duas pontas de tb\_conteudo\_genero), colunas NOT NULL (como tb\_conteudo.titulo e tb\_usuario.email) e UNIQUE em tb\_usuario.email. O PostgreSQL recusa qualquer transação que tente deixar o banco em estado que viole essas regras, independentemente do que a aplicação faça.

**Camada da aplicação (regra de negócio):** a coluna \`versao\` em \`tb\_conteudo\`materializa a regra "só é permitido sobrescrever o conteúdo que o administrador leu". Se o cliente envia uma versão diferente da atual, a operação é recusada com 409 Conflict e o banco permanece no estado consistente anterior; não há sobrescrita silenciosa.

**Configuração:** [application.properties](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/resources/application.properties).

### **2.6.3 Isolamento (I)**

O PostgreSQL opera por padrão em **READ COMMITTED**, nível usado pelo BadPlay. Nesse nível, duas transações concorrentes conseguem ler a mesma linha, o que abre espaço para o fenômeno de **atualização perdida** (*lost update*): dois administradores abrem o mesmo filme, ambos leem versao \= 1, e o último UPDATE a ser confirmado apagaria a alteração do primeiro.

O bloqueio otimista resolve isso sem travar a linha durante a leitura. Com @Version em Conteudo, o Hibernate inclui a versão na cláusula WHERE:

```sql
UPDATE tb_conteudo
   SET titulo = ?, descricao = ?, ..., versao = 2
 WHERE id_conteudo = ? AND versao = 1;
```

Se outra transação já incrementou a versão, o UPDATE afeta **zero linhas**. O Hibernate interpreta isso como conflito e lança \`StaleObjectStateException\`, que o Spring reempacota em \`ObjectOptimisticLockingFailureException\`; o \`GlobalExceptionHandler\` converte em 409\. A transação perdedora é revertida inteira, então o vencedor não sofre interferência.

Resultado do teste com dois PUT simultâneos enviando \`versao \= 1\`:

| Requisição | Resultado | Versão final no banco |
| :---- | :---- | :---- |
| PUT A | 200 OK | 2 |
| PUT B | 409 Conflict | 2 |

O mesmo mecanismo foi aplicado a SerieService, já que Filme e Série herdam de Conteudo e compartilham a coluna de versão.

**Implementação:** [Conteudo.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/entities/Conteudo.java), [FilmeService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/FilmeService.java), [SerieService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/SerieService.java) e [GlobalExceptionHandler.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/exception/GlobalExceptionHandler.java).

### **2.6.4 Durabilidade (D)**

Depois do COMMIT, o PostgreSQL grava a transação no **WAL** (*Write-Ahead Log*) e só confirma ao cliente após o fsync (com synchronous\_commit \= on, padrão). Isso significa que a alteração sobrevive a uma queda do processo ou do container.

No ambiente local, os dados ficam no volume Docker badplay\_badplay-pgdata, montado em /var/lib/postgresql/data. Parar e reiniciar o container (docker stop / docker start) preserva o conteúdo; só há perda se o volume for removido explicitamente (docker compose down \-v).

Há, porém, um ponto em que a durabilidade **não** está amarrada à resposta HTTP: o endpoint POST /api/historico. Ele responde 202 Accepted antes de a escrita acontecer. A transação do histórico é aberta na thread do pool (historico-async-\*), e a resposta 202 significa "aceito para processamento", não "gravado". Se a aplicação cair antes de a fila em memória ser drenada, os registros pendentes são perdidos. O AsyncConfig mitiga o caso de *shutdown* ordenado (setWaitForTasksToCompleteOnShutdown(true) com 10 segundos de espera), mas não cobre queda abrupta. Esse é o preço consciente da estratégia AP descrita a seguir.

**Infraestrutura:** [docker-compose.yml](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/docker-compose.yml).

### **2.6.5 Teorema CAP**

O teorema CAP afirma que, diante de uma **partição de rede** (P), um sistema distribuído só pode garantir **consistência** (C) ou **disponibilidade** (A), não as duas. Como partições são inevitáveis em sistemas distribuídos, a decisão real é o que sacrificar quando elas ocorrem. O BadPlay é um sistema poliglota, e a escolha é feita **por operação**, não de forma global:

| Componente / operação | Escolha | Justificativa | Consequência |
| :---- | :---- | :---- | :---- |
| Catálogo: PUT /api/filmes/{id}, PUT /api/series/{id} | **CP** (consistência) | Um catálogo divergente é pior do que uma edição recusada: o administrador tenta de novo | Se o banco estiver indisponível, a escrita falha; se houver concorrência, uma das edições recebe 409 |
| Histórico: POST /api/historico | **AP** (disponibilidade) | A reprodução do usuário não pode travar porque o registro de histórico falhou | 202 imediato; o registro pode demorar segundos para aparecer (**consistência eventual**) |
| Cache de leitura (Redis, seção 2.4) | **AP** | Cache *aside* tolera dado desatualizado até o TTL/expiração | Leitura pode devolver versão anterior do conteúdo por um intervalo |
| Object Store (seção 2.5) | **AP** | Armazenamento de arquivos prioriza disponibilidade e durabilidade do objeto | Consistência de listagem/leitura é eventual |

O caso mais didático é o par catálogo × histórico. Os dois escrevem no mesmo PostgreSQL, mas com contratos opostos:

- **Catálogo (CP):** o endpoint espera o COMMIT e devolve 200 com a versão já incrementada. Se o banco estiver fora, o cliente recebe erro; é preferível recusar a edição a aceitá-la sem saber se foi gravada.  
- **Histórico (AP):** o endpoint devolve 202 sem tocar no banco. Com o container do PostgreSQL **parado**, o POST continua respondendo 202 em cerca de 220 ms; a escrita falha apenas na thread assíncrona, é registrada em log e descartada, sem afetar a experiência de reprodução.

Para que o comportamento AP fosse real, a validação dos identificadores (idUsuario, idConteudo) também precisou sair da thread da requisição. Se o endpoint consultasse o banco de forma síncrona, o PostgreSQL fora do ar derrubaria o POST com 500 e não haveria disponibilidade alguma. O trade-off aceito é que um idUsuario inválido **não** gera 404 para o cliente: a requisição é aceita e o erro aparece somente no log (Falha ao registrar histórico (async): Usuário não encontrado).

**Implementação:** [BadPlayApplication.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/BadPlayApplication.java), [AsyncConfig.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/config/AsyncConfig.java), [HistoricoController.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/controller/HistoricoController.java), [HistoricoService.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/service/HistoricoService.java) e [CacheConfig.java](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/src/main/java/br/edu/ifpb/es/daw/config/CacheConfig.java).

### **2.6.6 PACELC e o custo em latência**

O CAP descreve apenas o comportamento sob partição. O modelo **PACELC** complementa: **se** houver partição (P), escolhe-se A ou C; **senão** (*Else*), escolhe-se **latência (L) ou consistência (C)**.

É exatamente essa segunda metade que explica a escrita assíncrona do histórico. Mesmo com o banco saudável, esperar o INSERT custaria ao usuário o tempo de uma ida e volta ao PostgreSQL. Respondendo 202 imediatamente, o sistema escolhe **L** em troca de **C**, e o histórico passa a ser eventualmente consistente. No catálogo, a escolha é a oposta: prefere-se **C**, aceitando a latência do COMMIT e a possibilidade de 409, porque uma edição perdida não é recuperável.

Também não há transação distribuída (2PC) entre o PostgreSQL e a fila assíncrona: a gravação do histórico é *best-effort*. Introduzir 2PC eliminaria a latência baixa e a disponibilidade conquistadas, então a consistência forte foi deliberadamente limitada ao que o negócio exige: o catálogo.

### **2.6.7 Evidências de execução**

Os testes foram executados por um script automatizado ([testes.sh](https://github.com/ruan-gouveia/Projeto-BD2/blob/dev/scripts/testes.sh)) que cria os dados de preparação (administrador, gênero e usuário), executa os cenários de bloqueio otimista e histórico assíncrono, e imprime os resultados.

**Saída completa do script de testes:**

```
$ bash testes.sh
1) POST filme .......... versao=0  (esperado 0)
2) PUT versao correta .. HTTP 200 versao=1  (esperado 200 / 1)
3) PUT versao antiga ... HTTP 409  (esperado 409)
4) PUT sem versao ...... HTTP 400  (esperado 400)
5) PUT serie ........... HTTP 200 versao=1  (esperado 200 / 1)
6) PUT serie repetido .. HTTP 409  (esperado 409)
7) POST historico ...... HTTP 202 em 157 ms  (esperado 202)
8) GET historico ....... [{"id":1,"idConteudo":1,"tituloConteudo":"Filme v1",
   "idUsuario":1,"nomeUsuario":"Usuario Teste","timestamp":"2026-11-25T19:58:38"}]
```

**Resumo dos resultados:**

| Teste | Cenário | Esperado | Obtido |
| :---- | :---- | :---- | :---- |
| 1 | Criação de filme (versão inicial) | 201, versao \= 0 | 201, versao \= 0 |
| 2 | PUT com a versão correta | 200, versao \= 1 | 200, versao \= 1 |
| 3 | PUT repetido com versão desatualizada (conflito) | 409 Conflict | 409 |
| 4 | PUT sem o campo versao | 400 Bad Request | 400 |
| 5 | PUT de série com versão correta (herança) | 200, versao \= 1 | 200, versao \= 1 |
| 6 | PUT de série repetido com versão antiga | 409 Conflict | 409 |
| 7 | POST histórico (resposta assíncrona) | 202 Accepted, baixa latência | 202, 157 ms |
| 8 | GET histórico (registro persistido após escrita async) | 200 com o registro | 200 com dados corretos |

**Análise dos resultados:**

- **Testes 1-4 (bloqueio otimista em filme):** a versão inicia em 0, incrementa a cada PUT bem-sucedido, e qualquer tentativa com versão desatualizada recebe 409 Conflict sem sobrescrever o dado. A ausência do campo versao resulta em 400\.  
- **Testes 5-6 (bloqueio otimista em série):** o mecanismo funciona para séries da mesma forma, confirmando que o @Version na superclasse Conteudo é herdado por Filme e Serie via @Inheritance(JOINED).  
- **Testes 7-8 (histórico assíncrono):** o POST respondeu 202 em 157 ms sem aguardar a escrita no banco. Dois segundos depois, o GET retornou o registro completo, confirmando a **consistência eventual** e a separação da escrita em thread assíncrona (historico-async-\*).

## **2.7 LLM Wiki do projeto**

**Responsável:** José Arthur, Ruan Gouveia

Para organizar o conhecimento técnico produzido durante o desenvolvimento do BadPlay, foi criada uma **LLM Wiki** em docs/wiki/. A wiki reúne em 12 páginas Markdown temáticas informações sobre a visão geral do sistema, a arquitetura, o modelo de dados, os endpoints da API, a configuração do ambiente e os temas específicos tratados nos laboratórios práticos (segurança com RLS, modelagem NoSQL no MongoDB, estratégias de escalabilidade, cache distribuído com Redis, armazenamento de objetos e garantias transacionais ACID/CAP).

A construção da wiki partiu da leitura das fontes originais do projeto, incluindo código-fonte Java, scripts SQL, arquivos de configuração, scripts de teste e documentação do repositório, consolidadas em docs/raw/ com sanitização prévia para não incluir credenciais. As informações foram compiladas em páginas temáticas interligadas por referências cruzadas e associadas diretamente aos artefatos técnicos que as sustentam. Quando uma atividade foi realizada fora deste repositório ou aparece apenas como estudo teórico, isso é indicado na página correspondente, evitando apresentar como implementação local algo que não está no código.

A organização segue o padrão **OKF (Open Knowledge Format)**. Cada página possui metadados no início do arquivo, como título, descrição, status, fontes consultadas e data de atualização. Um arquivo de índice central atua como catálogo e direciona para todas as páginas temáticas, um arquivo de log registra o histórico de atualizações e um guia de regras define os critérios de manutenção, ingestão e estrutura esperada da wiki.

A wiki é mantida junto ao repositório e pode ser atualizada sempre que o código, os scripts ou as fontes do projeto mudarem. Assim, as páginas servem como documentação navegável tanto para consulta por pessoas quanto para fornecer contexto organizado a ferramentas de LLM, mantendo cada afirmação vinculada à sua fonte.

As relações entre as regras de manutenção, o catálogo, o registro de atualizações, a base de fontes brutas, as 12 páginas temáticas compiladas e suas referências cruzadas estão representadas no grafo a seguir.

