# Campanha de disponibilidade: atualizações, falhas parciais e *rollback*

**Autor:** Rafael Brandão · **Issue:** [`#56`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/56) (`ISSUE-27`) · **Requisitos:** ODSOFT NFR 6 (*rollback* automático) e NFR 7 (continuidade durante uma atualização e falhas parciais controladas) · **Campanha:** `C-AVAIL` do [protocolo de medição](measurement-protocol.md) · **Interpretação arquitetural (ARQSOFT):** [availability-experiments](../../ARQSOFT/evaluation/availability-experiments.md)

| Artefacto | Função |
|---|---|
| [`stack.yml`](../../../campaigns/availability/stack.yml), [`env-up.sh`](../../../campaigns/availability/env-up.sh) | Ambiente Swarm só da campanha: Traefik, PostgreSQL, RabbitMQ, MongoDB e 2 réplicas de `lms-authnusers`, `lms-readers`, `lms-books` *command* e *query* |
| [`run-availability.sh`](../../../campaigns/availability/run-availability.sh) | Uma execução medida: ambiente, *warm-up*, tráfego, falha e análise |
| [`run-campaign.sh`](../../../campaigns/availability/run-campaign.sh) | A campanha preliminar toda. Retoma onde parou |
| [`run-official.sh`](../../../campaigns/availability/run-official.sh) | A campanha oficial (`v1.0-frozen`): os mesmos cenários e mais dois, numa cópia descartável do *Staging* da `#43`, já com o `lms-lendings` |
| [`gateway_view.py`](../../../campaigns/availability/gateway_view.py) | Réplicas que cada instância do Traefik considera ativas |
| [`scenario.py`](../../../campaigns/availability/scenario.py) | Provoca a falha, marca os instantes e verifica os critérios |
| [`availability-traffic.js`](../../../campaigns/availability/availability-traffic.js) | Tráfego k6 contínuo |
| [`baseline_dual_write.py`](../../../campaigns/availability/baseline_dual_write.py) | O `lms-books` fornecido, sem Outbox, com o RabbitMQ em baixo |
| [`run-notification-failure.sh`](../../../campaigns/availability/run-notification-failure.sh) | Um canal de notificação em baixo durante empréstimos reais (secção 3.4). Corre num ambiente da `#43`, não no *stack* da campanha |
| [`results/campaign-summary.md`](../../../campaigns/availability/results/campaign-summary.md) | Tabela gerada com todas as execuções e ligação aos dados brutos |

## 1. Desenho

**Tráfego:** 12 req/s a ritmo constante, com um grupo de pedidos por serviço, para se ver quem é afetado por cada falha: 8/s leituras do catálogo, 1/s criação de livros, 2/s leitores e 1/s *login*. Um pedido sem resposta em 10 s conta como falhado.

**Cada execução:** *warm-up* de 30 s fora da medição, 30 s de tráfego normal, a falha, a recuperação e mais 30 s. No fim comparam-se todas as escritas confirmadas com o PostgreSQL e com o modelo de leitura. Duas repetições por cenário.

| Cenário | O que acontece | Critério principal |
|---|---|---|
| `replica-kill` | `SIGKILL` a 1 de 2 réplicas | ≤ 1 % de erros nas operações do serviço; réplica reposta em ≤ 30 s |
| `service-update` | *Rolling update* dos dois papéis do `lms-books` | ≤ 1 % de erros; atualização concluída |
| `health-rollback` | Atualização para uma versão que nunca passa o *health check* | *Rollback* automático, ≤ 1 % de erros, configuração anterior reposta |
| `undetected-release` | A mesma versão avariada, com um *health check* que não vê o problema | O Swarm deteta a versão avariada |
| `broker-down` | RabbitMQ morto durante 40 s, com escritas e uma Saga RF1 | 0 erros, 0 eventos perdidos, reconciliação em ≤ 15 s |
| `auth-down` | Todas as réplicas do `lms-authnusers` mortas durante 40 s | Só o *login* falha |
| `mongo-down`, `mongo-empty` | MongoDB morto durante 40 s; volta com ou sem os dados | Só falham leituras do catálogo, com `503` e `Retry-After`; modelo refeito em ≤ 25 s |
| `gateway-kill` | `SIGKILL` à única instância do Traefik | 0 escritas perdidas (com uma só instância não há limite de erros a cumprir) |

Em todos: 0 escritas confirmadas perdidas, 0 livros desatualizados e Outbox vazia no fim.

**Campanha oficial.** Repete os cenários com o protocolo congelado, no ambiente que a `#43` provisiona, e não num *stack* só da campanha:

| | Preliminar (`v0.9-pre-freeze`) | Oficial (`v1.0-frozen`, prefixo `staging-`) |
|---|---|---|
| Ambiente | [`stack.yml`](../../../campaigns/availability/stack.yml) da campanha | Cópia de [`infra/environments/stack.yml`](../../../infra/environments/stack.yml), com a configuração do *Staging* |
| Serviços | `lms-authnusers`, `lms-readers`, `lms-books` | Os quatro, com 2 réplicas cada |
| *Gateway* | 1 Traefik | 2 Traefik: a queda de um tem os limites de uma réplica (≤ 1 % de erros, ≤ 30 s) |
| PostgreSQL | Um contentor para todos | Um por serviço |
| Tráfego | 12 req/s | Mais 1 empréstimo e a respetiva devolução por segundo |
| Pedido falhado | Conta o `404` em recursos que existem | Conta qualquer resposta `4xx` ou `5xx` inesperada (M4u) |
| Catálogo | Cresce de uma execução para a outra | Cheio com 6 000 livros antes dos cenários do MongoDB |

Cenários novos:

| Cenário | O que acontece | Critério principal |
|---|---|---|
| `lendings-down` | Todas as réplicas do `lms-lendings` mortas durante 40 s, logo depois de aceitar uma RF3; a RF2 é pedida já sem ele | Só falham os empréstimos; as duas Sagas acabam aplicadas em todos os serviços ou em nenhum |
| `postgres-down` | PostgreSQL do `lms-books` morto durante 40 s | As leituras do catálogo e os outros serviços continuam; 0 escritas confirmadas perdidas |

No fim de cada execução comparam-se também os empréstimos confirmados com o `lms-readers` e com o inventário do `lms-books`, e as Outbox dos quatro serviços.

**Antes e depois.** As execuções `before` usam a imagem publicada `2.0.2-c0c29b8` e o *gateway* como estava. As restantes têm as correções da secção 4. Os sufixos `before-paging`, `before-fallback` e `before-batch-confirms` são versões intermédias, guardadas porque mostram o efeito de cada correção.

## 2. Execução reproduzível

Na pasta `Projeto_2/`, com Docker em modo Swarm, Python 3.8+ e Git Bash no Windows:

```bash
docker build -t lms-books-local:<tag> services/lms-books
./campaigns/availability/run-campaign.sh lms-books-local:<tag>                    # tudo, cerca de 2 h
./campaigns/availability/run-campaign.sh lms-books-local:<tag> '^mongo-'          # só alguns cenários
./campaigns/availability/run-availability.sh replica-kill lms-books-local:<tag> 1 # uma execução
./campaigns/availability/env-up.sh down --volumes

# Campanha oficial: precisa de cerca de 4,5 GB no Docker, por isso sem outro ambiente ligado
export BOOKS_IMAGE=... AUTHNUSERS_IMAGE=... READERS_IMAGE=... LENDINGS_IMAGE=...  # as publicadas pelo CI
./campaigns/availability/run-official.sh up
./campaigns/availability/run-official.sh all                                      # retoma onde parou
./campaigns/availability/run-official.sh down

# Secção 3.4: numa cópia descartável do ambiente de Dev, 5 minutos por execução
export STACK=lms-notif GATEWAY_PORT=8500
./infra/environments/environment.sh up development
./campaigns/availability/run-notification-failure.sh development 1
./infra/environments/environment.sh destroy development
```

Cada pasta de `results/` tem os ficheiros do protocolo (`run-meta.json`, `k6-timeseries.csv`, `container-metrics.csv`, `events.csv`, `summary.md`) e ainda:
- `criteria.csv`: cada critério, o valor medido e se foi cumprido;
- `platform-events.csv`: os eventos do Docker e do Swarm;
- `gateway-servers.csv`: as réplicas que o Traefik considera ativas.

## 3. Resultados

Valores das duas repetições (r1 · r2). Os tempos contam a partir da falha, salvo indicação.

### 3.1 Queda de uma réplica

| Configuração | Leituras do catálogo falhadas | Traefik deixa de usar a réplica | 2.ª réplica de volta |
|---|---:|---:|---:|
| Antes, 1 réplica | 73,0 % · 76,4 % | 2,0 s · 3,5 s | 22,3 s · 13,4 s |
| Antes, 2 réplicas | 7,0 % · 8,8 % | 2,7 s · 3,5 s | 17,8 s · 18,3 s |
| **Depois, 2 réplicas** | **0 % · 0 %** | 0,4 s · 1,7 s | 17,2 s · 13,4 s |
| Depois, `lms-readers` | 0 % · 0 % (leitores) | 2,2 s · 2,2 s | 13,9 s · 13,7 s |

**Ter duas réplicas não chegava para cumprir o limite de 1 %.** Uma réplica morta não recusa a ligação: o Traefik ficava à espera dela, e todos os pedidos falhados são de 10 s sem resposta. Com um *dial timeout* de 500 ms e a repetição das leituras na outra réplica, o utilizador deixa de notar a falha.

### 3.2 Atualização e *rollback*

| Cenário | Pedidos falhados | Deteção | Fim | Livros confirmados fora do catálogo de leitura |
|---|---:|---:|---:|---:|
| `service-update`, antes | 0/659 · 0/597 | — | 54,9 s · 49,7 s | 0 · 0 |
| `service-update`, depois | 0/671 · 0/658 | — | 55,9 s · 54,7 s | 0 · 0 |
| `health-rollback`, antes | 0/1380 · 0/2651 | 109,9 s · 215,7 s | 115,0 s · 220,8 s | **3 · 7** |
| `health-rollback`, depois | 0/1259 · 0/1337 | 99,6 s · 106,3 s | 104,8 s · 111,4 s | **0 · 0** |
| `undetected-release` | 519/1245 · 518/1300 | o Swarm não deteta | 103,7 s · 108,2 s, com *rollback* manual | 0 · 0 |

- **A atualização não interrompe o serviço**, porque a réplica nova só substitui a antiga depois de ficar saudável (`start-first`, uma de cada vez). O *drain* no encerramento não trouxe um ganho mensurável: a 12 req/s já não havia erros sem ele.
- **O *rollback* automático funcionou nas quatro execuções**, sem um único pedido falhado, e a configuração anterior ficou reposta. A deteção demora cerca de 100 s: 60 s de `start_period` mais 5 verificações falhadas. É o preço de não confundir um arranque lento da JVM com uma avaria, e só custa tempo, porque a versão avariada nunca recebe pedidos.
- Numa das execuções antigas (r2) o Swarm substituiu a réplica falhada por outra igual antes de desistir, o que duplicou o tempo. Não determinámos a causa.

### 3.3 Dependências em baixo

| Cenário | O que falhou | O que continuou sem erros | Recuperação depois de a dependência voltar |
|---|---|---|---|
| `broker-down` | Nada: 0/684 · 0/654 | Tudo; a Saga RF1 foi aceite com `202` e terminou `COMPLETED` | Outbox escoada em 0,7 s · 2,0 s |
| `auth-down` | Só o *login*: 61/61 · 58/58 | Catálogo, escritas e leitores (os *tokens* emitidos continuam válidos) | *Login* de volta 20,9 s · 17,5 s depois da ordem de arranque (tempo de arranque da JVM) |
| `mongo-down` | Só leituras do catálogo: 333/333 · 343/343, todas `503` com `Retry-After` | Criação de livros, leitores e *login* | Leituras em 0,5 s · 1,8 s; modelo completo em 2,4 s · 10,2 s |
| `mongo-empty` | Só leituras do catálogo: 349/363 · 389/431, das quais 16 · 49 com `404` | Idem | Leituras do tráfego em 1,0 s · 9,4 s; modelo completo em 21,9 s · **30,6 s** |
| `gateway-kill` | Tudo o que foi enviado nos primeiros 8,5 s · 8,8 s (84 · 85 pedidos) | Nada passa sem o *gateway* | 8,5 s · 8,8 s até o Swarm dar o novo Traefik como saudável |

**O `lms-books` fornecido, no mesmo cenário do RabbitMQ:** das 52 escritas enviadas durante a queda, só 1 foi confirmada antes de o broker voltar (nas duas execuções). Outras 21 · 20 ficaram até 29 s à espera, e 30 · 31 falharam, das quais 10 em cada execução ficaram gravadas apesar do erro. As 10 correspondem às ligações do *pool* da BD, todas presas à espera do broker. Com a Outbox, não falhou nenhuma.

### 3.4 Um canal de notificação em baixo

Medido a `2026-12-30`, já com o `lms-lendings`: 1 empréstimo e 1 devolução por segundo, com os três canais ligados a um recetor de teste. O servidor de email primeiro recusa as ligações e depois aceita-as sem responder; SMS e *webhook* funcionam sempre. Uma réplica por serviço, duas execuções ([r1](../../../campaigns/availability/results/20261230-192607_notification-failure_r1/summary.md) · [r2](../../../campaigns/availability/results/20261230-193110_notification-failure_r2/summary.md)).

| Servidor de email | Empréstimos e devoluções falhados | p50 dos empréstimos | SMS e *webhook* entregues | Atraso do *webhook*, p95 | Emails entregues |
|---|---:|---:|---:|---:|---:|
| Normal (45 s) | 0/90 · 0/90 | 11,9 · 12,3 ms | 90/90 · 90/90 | 0,5 · 0,5 s | 88/90 · 88/90 |
| Recusa a ligação (45 s) | 0/90 · 0/90 | 12,2 · 12,6 ms | 90/90 · 90/90 | 0,5 · 0,5 s | 1/90 · 2/90 |
| Aceita e não responde (60 s) | 0/120 · 0/120 | 12,4 · 12,8 ms | 120/120 · 120/120 | **48,7 · 48,7 s** | 102/120 · 102/120 |

- **Os empréstimos não dão por nada**, porque só esperam pela Outbox. Nenhum dos 460 pedidos de cada execução falhou.
- **SMS e *webhook* chegam todos, mas podem chegar tarde.** O consumidor trata um evento de cada vez e tenta os canais em série: com 3 s de *timeout* por email e 2 eventos por segundo, a fila cresce enquanto a avaria durar. Depois recupera em cerca de 1 s.
- **Um email que falha não volta a ser tentado:** perderam-se 111 · 110 dos 460. Os 2 que faltam na fase normal são eventos tratados já com o servidor a recusar.

**Critérios não cumpridos:**
- **Atraso dos outros canais (secção 3.4):** o limite que fixámos para o ensaio era de 5 s no p95.
- **`mongo-empty`, tempo de reconstrução** (r2: 30,6 s, limite 25 s). O *snapshot* demorou cerca de 20,5 s para 6 100–6 300 livros, e a réplica só deu pela volta do MongoDB 9 s depois (verifica de 10 em 10 s). O tempo cresce com o catálogo, que passou de 10 livros para mais de 6 000 por causa das escritas da própria campanha.
- **`mongo-empty`, respostas `404`.** Enquanto o modelo está a ser refeito, um livro que ainda não chegou parece não existir.
- **`undetected-release`**, analisado a seguir.

## 4. Problemas encontrados e corrigidos

Os ensaios e as primeiras execuções revelaram defeitos que os testes do CI não tinham apanhado:

| Problema | Correção | Efeito medido |
|---|---|---|
| Uma réplica *query* sem MongoDB consumia da fila partilhada e mandava eventos para a DLQ | Só consome enquanto o MongoDB responde; numa falha, o evento volta à fila | Livros em falta: de 3 · 7 para 0 · 0 |
| O Traefik esperava por réplicas mortas | *Dial timeout* de 500 ms, `retry` só nas leituras, *health checks* de 2 s | De 7,0 % · 8,8 % de erros para 0 % |
| *Snapshot* numa só transação e *relay* lento: os eventos novos ficavam atrás dele | *Snapshot* por páginas; *relay* em contínuo, com confirmações por lote | Maior espera na Outbox: de 76,9 s · 78,5 s para 40,2 s · 40,7 s (páginas) e 1,1 s · 1,0 s (lotes) |
| Sem nenhuma réplica, a rota desaparecia e o *login* respondia `404` | Rota de recurso sem servidores | `404` no *login*: de 55 · 55 para 0 · 0, agora `503`/`504` |
| O PostgreSQL esgotava as 100 ligações: o Swarm esquece as que não têm tráfego há 15 min | `tcp_keepalives_idle=60` | 60 ligações estáveis ao fim de 52 min |

A espera de 78 s era mais grave do que parece: ultrapassa os 60 s do *timeout* da Saga RF1, por isso uma reconstrução do catálogo podia cancelar uma consolidação de género saudável.

## 5. Análise

**Fiabilidade do *rollback*.** O *rollback* do Swarm vale o que vale o *health check*:
- Em `health-rollback` a *readiness* inclui o MongoDB, o Swarm deteta e reverte, e ninguém dá por nada.
- Em `undetected-release` a versão é a mesma, mas a *readiness* é a normal do projeto, que não inclui dependências. O Swarm deu a atualização por concluída, retirou as réplicas boas e cerca de 40 % dos pedidos falharam até ao *rollback* manual, dado 20 s depois. Em produção esse tempo depende de alguém reparar.

**Porque não incluir o MongoDB na *readiness*.** Uma queda do MongoDB tiraria todas as réplicas do *gateway* ao mesmo tempo, e o Swarm reiniciaria contentores saudáveis. A *readiness* responde a "esta réplica funciona?", não a "o sistema está bem?". A pergunta que falta, "esta versão funciona?", é a dos testes de validação da *release*: é o que faz o [canary](../rollout-release/canary-rollout.md), que com 10 % do tráfego revogou sozinho uma falha do mesmo tipo (configuração errada que passa os *health checks*). Recomendação para a `#45` e a `#50`: *rolling update* com *rollback* por *health check* **e** validação funcional depois do *deploy* (suite da `#46`).

**Falhas que nenhum pedido mostrou.** Nos *rollbacks* antigos a disponibilidade foi de 100 % e mesmo assim perderam-se livros do catálogo de leitura. Só a comparação das escritas confirmadas com as duas BD o revelou. Uma campanha que olhe só para códigos HTTP teria aprovado aquela versão.

**A métrica M4 também pode enganar.** Só conta `5xx` e erros de transporte. Com a única réplica em baixo, 48 % e 50 % dos pedidos falharam, mas a M4 só contava 6 % e 16 %: o resto eram `404` e `405` do *gateway*. Esta campanha conta também como falha um `404` em recursos que existem.

**Limites desta medição:**
- Um só nó, com o gerador de carga na mesma máquina: não há falhas de rede nem de nó. O stack do canary esteve ligado ao lado, sem tráfego.
- Duas repetições e tráfego baixo. 0 falhas em 161–208 pedidos por execução não prova um erro abaixo de 1 % para qualquer carga.
- As execuções não usaram todas a mesma imagem (coluna própria no resumo). `replica-kill` correu com a primeira correção; `auth-down`, `undetected-release`, `service-update` e `health-rollback` r2 com o *snapshot* por páginas; as restantes com a versão final. As diferenças entre estas imagens estão só na Outbox e no *snapshot*.
- As execuções partilham as BD: o catálogo cresce de umas para as outras, e a reconstrução final é medida com mais livros do que a inicial.
- Todos os serviços usam o mesmo contentor PostgreSQL, com BD separadas. A queda do PostgreSQL não foi ensaiada.
- Uma execução de `broker-down` foi repetida: o Swarm repôs o RabbitMQ ao fim de 18 s em vez de 40 s. O script passou a impedi-lo, e confirmou-se nos eventos do Docker que as outras não foram afetadas.
- O `gateway-kill` é medido de dentro da rede do stack, porque o Docker Desktop pode demorar minutos a voltar a encaminhar a porta publicada.

## 6. Pendentes

- **Traefik com mais de uma instância** nos ambientes da `#43` e no servidor da `#45`: das falhas ensaiadas, é a única que para tudo. Um *health check* mais frequente (5 s aqui) reduz a paragem, mas não a elimina. Os ambientes da `#43` já têm 2 réplicas; um [primeiro ensaio](../provisioning/evidence/gateway-replica-kill.txt) deu 1 falha em 900 pedidos de dentro da rede e 36 a 49 pela porta publicada no Docker Desktop. Estas últimas não são conclusivas ([ADD, secção 3.6](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões)): falta repetir no servidor da `#45`.
- **Reconstrução do catálogo:** as duas réplicas *command* fazem cada uma o seu *snapshot* completo. Combinar entre elas quem o faz corta metade do trabalho. Falta também responder `503` em vez de `404` enquanto o modelo não está completo.
- **`lms-lendings`** (`#39`) ainda fora do stack da campanha: chegou ao repositório no dia das medições. Entrou só no ensaio das notificações (secção 3.4). Falta incluí-lo e ensaiar a queda durante a RF2 e a RF3.
- Repetir depois do congelamento do protocolo (`v1.0-frozen`): estas execuções usaram o `v0.9-pre-freeze`.
