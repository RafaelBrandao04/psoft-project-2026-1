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

A campanha correu a `2027-01-01` em duas partes (01:10–05:07 e 12:48–13:31 UTC), com o PC suspenso no intervalo e a mesma cópia do ambiente. As 30 execuções usaram o mesmo *commit* (`651c6b2`), sem alterações por gravar. O `notification-failure` foi o último cenário.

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

Valores das duas repetições (r1 · r2). Os tempos contam a partir da falha, salvo indicação. **Os resultados que contam são os da secção 3.5, a campanha oficial.** As secções 3.1 a 3.4 são da campanha preliminar e mostram o efeito de cada correção.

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

**Critérios não cumpridos na campanha preliminar:**
- **Atraso dos outros canais (secção 3.4):** o limite que fixámos para o ensaio era de 5 s no p95.
- **`mongo-empty`, tempo de reconstrução** (r2: 30,6 s, limite 25 s). O *snapshot* demorou cerca de 20,5 s para 6 100–6 300 livros, e a réplica só deu pela volta do MongoDB 9 s depois (verifica de 10 em 10 s). O tempo cresce com o catálogo, que passou de 10 livros para mais de 6 000 por causa das escritas da própria campanha.
- **`mongo-empty`, respostas `404`.** Enquanto o modelo está a ser refeito, um livro que ainda não chegou parece não existir.
- **`undetected-release`**, analisado na secção 5.

### 3.5 Campanha oficial (`v1.0-frozen`)

15 cenários com 2 repetições, todas válidas ([resumo gerado](../../../campaigns/availability/results/campaign-summary.md)). **Nas 28 execuções que comparam as bases de dados não se perdeu nenhuma das 5 199 criações de livros nem nenhum dos 5 149 empréstimos confirmados**, e os serviços acabaram sempre de acordo entre si.

| Cenário | Pedidos falhados | O que falhou | Recuperação | Critérios |
|---|---:|---|---|---:|
| `replica-kill`, `lms-books` *query* | 0/431 · 0/424 | Nada | 2.ª réplica em **30,7 · 30,4 s** | 8/9 · 8/9 |
| `replica-kill`, `lms-books` *command* | 1/504 · 0/486 | 1 criação de livro (`504`) | **36,0 · 34,6 s** | 7/9 · 8/9 |
| `replica-kill`, `lms-readers` | 1/493 · 0/439 | 1 leitura (`504`) | **35,2 · 31,4 s** | 7/9 · 8/9 |
| `replica-kill`, `lms-lendings` | 1/416 · 1/418 | 1 escrita de empréstimo (`504`) | 29,8 · 29,9 s | 8/9 · 8/9 |
| `gateway-kill`, 1 de 2 | 1/156 · 1/157 | 1 pedido em curso | 11,2 · 11,2 s | 8/8 · 8/8 |
| `broker-down` | 0/820 · 0/731 | Nada; a RF1 terminou `COMPLETED` | Eventos publicados 3,7 · 11,0 s depois de o broker voltar | 9/9 · 9/9 |
| `auth-down` | 71/1024 · 72/1049 | Só o *login*, com `503` e 1 a 2 `504` | *Login* 33,3 · 34,5 s depois da ordem de arranque | 8/8 · 8/8 |
| `lendings-down` | 66/900 · 66/902 | Só os empréstimos, com `503` e 1 `504` | 29,0 · 29,0 s depois da ordem; RF2 e RF3 aplicadas em todos os serviços | 10/10 · 10/10 |
| `postgres-down` | 40/762 · 30/639 | Só a criação de livros, sem resposta em 10 s | 5,9 · 5,8 s depois da ordem; 0 eventos na DLQ | 8/8 · 8/8 |
| `mongo-down` | 353/649 · 360/662 | Só leituras do catálogo, sempre `503` com `Retry-After` | Modelo completo 9,6 · 10,7 s depois de o MongoDB voltar | 10/10 · 10/10 |
| `mongo-empty`, 8 863 · 9 040 livros | 406/783 · 378/690 | Só leituras do catálogo, das quais **52 · 18 com `404`** | Modelo completo em **36,3 · 28,7 s** | 8/10 · 8/10 |
| `service-update` | 0/5822 · 0/5894 | Nada | Atualização em 415,9 · 421,0 s | 8/8 · 8/8 |
| `health-rollback` | 0/4508 · 0/4503 | Nada | Detetada em 316,9 · 316,4 s, revertida 5,2 s depois | 8/8 · 8/8 |
| `undetected-release` | 2899/6716 · 2937/6773 | Leituras do catálogo (`503`) | **O Swarm não deteta**; *rollback* manual | 7/8 · 7/8 |
| `notification-failure` | 0/462 · 0/460 | Nenhum empréstimo; 129 · 129 emails | SMS e *webhook* atrasados, p95 **39,8 · 39,5 s** | 4/5 · 4/5 |

**O que mudou em relação à campanha preliminar:**

| | Preliminar | Oficial | Causa |
|---|---|---|---|
| Queda do *gateway* | 84 · 85 pedidos falhados; 8,5 · 8,8 s sem serviço | 1 · 1 pedido | Duas instâncias do Traefik |
| 2.ª réplica de volta | 13,4–17,2 s | 29,8–36,0 s | O limite de 1 CPU por réplica duplica o arranque da JVM (de 10 s para 21–26 s), e o Swarm espera 5 s antes de criar a réplica, em vez de 1 s |
| Deteção da versão avariada | 99,6–215,7 s | 316–317 s | Prazo de arranque de 300 s ([`#45`](../provisioning/remote-and-rollback.md)), para não condenar arranques lentos. Só custa tempo: 0 pedidos falhados |
| Duração da atualização | 50–56 s | 416–421 s | 120 s de vigilância depois de cada réplica |
| Uma Saga com um participante em baixo | Não ensaiado | RF2 e RF3 coerentes | `lms-lendings` no ambiente |

**Critérios não cumpridos na campanha oficial.** Nenhum limite foi alterado depois de ver os resultados:
- **Réplica reposta em ≤ 30 s:** falhou em 6 de 8 execuções, por 0,4 a 6,0 s. Sem o limite de CPU ou com 1 s de espera no Swarm ficaria mais perto do objetivo, mas o utilizador não nota a diferença: a outra réplica responde a tudo.
- **≤ 1 % de erros por operação na queda de uma réplica:** falhou em 4 de 8 execuções, sempre por **um só pedido**, em 36 a 71 dessa operação (no total de cada execução, no máximo 0,24 %). É o pedido que chega entre a morte da réplica e a verificação seguinte do Traefik, de 2 em 2 s. **Não é só efeito de haver poucos pedidos:** sem repetição, a 50 leituras por segundo falharam 2,5 a 4,3 % ([ensaio](#41-depois-da-campanha-oficial)). Nas leituras do `lms-readers` isso ficou corrigido. Nas escritas mantém-se, porque repetir o pedido podia fazê-lo duas vezes: o cliente recebe um erro e tem de voltar a tentar.
- **`mongo-empty`:** a reconstrução anda a 240–320 livros por segundo, e o catálogo tinha cerca de 9 000. O `QA-AVAIL-04` [só fixa o tempo para 10 livros](../../ARQSOFT/system-to-be/quality-scenarios.md#5-todos-os-cenários), por isso o valor conta como medida, e não como falha do requisito. Os `404` são um defeito real: nos 10 s depois de o MongoDB voltar, um livro ainda por copiar parece não existir.
- **`undetected-release`** e **atraso das notificações:** confirmam a campanha preliminar.

**Um efeito que os critérios não medem:** com o PostgreSQL em baixo, cada criação de livro fica 10 s sem resposta, até o cliente desistir. É a espera por uma ligação à BD (30 s por omissão). Um limite mais curto daria um `503` imediato, como já acontece com o MongoDB.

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

### 4.1 Depois da campanha oficial

| Problema | Correção | Efeito medido |
|---|---|---|
| O *gateway* dos ambientes repetia as leituras do catálogo e dos empréstimos, mas não as do `lms-readers` | Rota `readers-reads` com `retry`, em [`stack.yml`](../../../infra/environments/stack.yml) | 50 leituras por segundo e 3 quedas por configuração: de 2,5–4,3 % de falhas para 0,8–1,1 % com 2 tentativas e **0,08–0,40 % com 4**, o valor adotado. Com 2, a repetição podia cair outra vez na réplica morta; as leituras do `lms-lendings` também passaram de 2 para 4, sem medição própria ([ensaio](../provisioning/evidence/readers-retry.txt)) |
| O `run-official.sh` voltava a carregar os 6 000 livros antes de cada cenário do MongoDB. O serviço recusa um livro existente com `400`, e o carregamento repetia cada um durante segundos: a campanha parou duas horas | Só carrega quando faltam livros | — |
| A reposição provocada por um cenário era lida como avaria pelo seguinte, que não arrancava | O estado anterior é anotado antes de verificar o ambiente | — |

Os dois erros do script só atrasaram a campanha: nenhuma medição estava em curso. As execuções seguintes foram lançadas uma a uma, com os mesmos scripts.

## 5. Análise

**Fiabilidade do *rollback*.** O *rollback* do Swarm vale o que vale o *health check*:
- Em `health-rollback` a *readiness* inclui o MongoDB, o Swarm deteta e reverte, e ninguém dá por nada.
- Em `undetected-release` a versão é a mesma, mas a *readiness* é a normal do projeto, que não inclui dependências. O Swarm deu a atualização por concluída, retirou as réplicas boas e cerca de 40 % dos pedidos falharam até ao *rollback* manual, dado 20 s depois. Na campanha oficial, os 120 s de vigilância por réplica não ajudaram (43 %): o Swarm espera mais tempo, mas continua a olhar para o sinal errado. Em produção esse tempo depende de alguém reparar.

**Porque não incluir o MongoDB na *readiness*.** Uma queda do MongoDB tiraria todas as réplicas do *gateway* ao mesmo tempo, e o Swarm reiniciaria contentores saudáveis. A *readiness* responde a "esta réplica funciona?", não a "o sistema está bem?". A pergunta que falta, "esta versão funciona?", é a dos testes de validação da *release*: é o que faz o [canary](../rollout-release/canary-rollout.md), que com 10 % do tráfego revogou sozinho uma falha do mesmo tipo (configuração errada que passa os *health checks*). Recomendação para a `#45` e a `#50`: *rolling update* com *rollback* por *health check* **e** validação funcional depois do *deploy* (suite da `#46`).

**Falhas que nenhum pedido mostrou.** Nos *rollbacks* antigos a disponibilidade foi de 100 % e mesmo assim perderam-se livros do catálogo de leitura. Só a comparação das escritas confirmadas com as duas BD o revelou. Uma campanha que olhe só para códigos HTTP teria aprovado aquela versão.

**A métrica M4 também pode enganar.** Só conta `5xx` e erros de transporte. Com a única réplica em baixo, 48 % e 50 % dos pedidos falharam, mas a M4 só contava 6 % e 16 %: o resto eram `404` e `405` do *gateway*. Esta campanha conta também como falha um `404` em recursos que existem.

**Limites das duas campanhas:**
- Um só nó, com o gerador de carga na mesma máquina: não há falhas de rede nem de nó.
- Duas repetições e tráfego baixo (12 a 14 pedidos por segundo). 0 falhas em algumas centenas de pedidos não prova um erro abaixo de 1 % para qualquer carga.
- As execuções partilham as BD: o catálogo cresce de umas para as outras.
- O `gateway-kill` é medido de dentro da rede do stack, porque o Docker Desktop pode demorar minutos a voltar a encaminhar a porta publicada.

**Limites só da campanha preliminar**, resolvidos na oficial:
- As execuções não usaram todas a mesma imagem (coluna própria no resumo). `replica-kill` correu com a primeira correção; `auth-down`, `undetected-release`, `service-update` e `health-rollback` r2 com o *snapshot* por páginas; as restantes com a versão final. As diferenças entre estas imagens estão só na Outbox e no *snapshot*.
- O stack do canary esteve ligado ao lado, sem tráfego.
- Todos os serviços usavam o mesmo contentor PostgreSQL, com BD separadas, e a sua queda não foi ensaiada.
- Uma execução de `broker-down` foi repetida: o Swarm repôs o RabbitMQ ao fim de 18 s em vez de 40 s. O script passou a impedi-lo, e confirmou-se nos eventos do Docker que as outras não foram afetadas.

## 6. Pendentes

- **Queda do *gateway* vista de fora:** com 2 instâncias, de dentro da rede falha 1 pedido (secção 3.5). Falta medi-la pela porta publicada no servidor da `#45`. Um [primeiro ensaio](../provisioning/evidence/gateway-replica-kill.txt) deu 1 falha em 900 pedidos de dentro da rede e 36 a 49 pela porta publicada no Docker Desktop. Estas últimas não são conclusivas ([ADD, secção 3.6](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões)): falta repetir no servidor da `#45`.
- **Reconstrução do catálogo:** as duas réplicas *command* fazem cada uma o seu *snapshot* completo. Combinar entre elas quem o faz corta metade do trabalho. Falta também responder `503` em vez de `404` enquanto o modelo não está completo.
- **PostgreSQL em baixo:** responder `503` logo, com um limite curto para obter uma ligação à BD, em vez de deixar o pedido à espera.
- **Um nó só:** repetir a queda de uma réplica e do *gateway* no servidor da `#45`.
