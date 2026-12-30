# *Rolling Update* do `lms-lendings`

**Autor:** Gonçalo Neto · **Issue:** [`#50`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/50) (`ISSUE-21`) · **Critério:** ODSOFT `3.8` (estratégia de rollout individual) · **Campanha:** `C-REL-TEAM` do [protocolo de medição](../measurement/measurement-protocol.md)

As réplicas são trocadas uma a uma. Durante alguns minutos as duas versões respondem ao mesmo tempo e, se a nova falhar, o Swarm volta sozinho à anterior.

| Artefacto | Função |
|---|---|
| [`stack.yml`](../../../infra/environments/stack.yml) | Política de atualização, *health checks* e encaminhamento no Traefik |
| [`environment.sh`](../../../infra/environments/environment.sh) | `deploy <ambiente> <serviço> <imagem>`: o *deployment* normal, o mesmo que é medido aqui |
| [`ShutdownDrain`](../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/configuration/ShutdownDrain.java) | A réplica que sai continua a responder até o *gateway* deixar de a usar |
| [`campaigns/rollout-release/rolling/`](../../../campaigns/rollout-release/rolling/) | `run-rolling.sh` (uma execução medida) e resultados |

## 1. Mecanismo

```mermaid
sequenceDiagram
    participant G as Traefik
    participant A as Réplicas antigas
    participant N as Réplicas novas
    Note over G,A: 2 antigas a responder
    G->>N: 1.ª nova fica saudável e recebe pedidos
    Note over A: 1.ª antiga sai: responde mais 5 s e acaba os pedidos em curso
    Note over A,N: Vigilância de 120 s, com as duas versões a responder
    alt A nova falha
        N--xG: deixa de responder ao health check
        Note over A,N: O Swarm repõe a versão anterior
    else A nova aguenta
        G->>N: 2.ª nova fica saudável
        Note over A: 2.ª antiga sai
        Note over N: Mais 120 s antes de aceitar a atualização
    end
```

A política e o porquê de cada valor estão em [remote-and-rollback.md](../provisioning/remote-and-rollback.md#2-health-checks-e-política-de-rollback). Para o *Rolling Update* contam sobretudo três decisões:

| Decisão | Alternativa | Porquê |
|---|---|---|
| A nova entra antes de a antiga sair (`start-first`) | Parar primeiro a antiga | Há sempre 2 réplicas a responder. Custa a memória de uma terceira durante a troca |
| Uma réplica de cada vez, com 120 s de vigilância | Trocar as duas seguidas | Uma versão que bloqueia depois de arrancar ainda encontra uma réplica antiga em serviço |
| Paragem ordenada na aplicação | Só o encerramento do Spring | O Swarm manda parar a réplica antes de o Traefik saber. Sem os 5 s de espera, os pedidos dessa janela perdem-se |

**As duas versões têm de poder coexistir.** Partilham a base de dados e o RabbitMQ. A versão com a [funcionalidade nova](dark-launch-kill-switch.md) só acrescenta duas tabelas, que a anterior ignora, e não altera mensagens nem rotas existentes. Uma mudança que não seja aditiva tem de ser feita em duas versões: primeiro acrescentar, depois retirar.

## 2. Resultados

Ensaios de 29/12/2026 no *staging* local (Swarm, 2 réplicas do `lms-lendings`), com cerca de 10 pedidos por segundo: consultas, empréstimos e devoluções reais pelo *gateway*. Reproduzir: `./campaigns/rollout-release/rolling/run-rolling.sh staging <update|faulty|back> <de> <para> <n>`, 5 a 10 min.

| Versão | O que é |
|---|---|
| v1 | A anterior a esta issue: sem paragem ordenada nem funcionalidade nova |
| v2 | Com ambas |
| v3 | O código da v2 com outra etiqueta: isola a troca de réplicas |
| v3-hangs | A v3, que bloqueia 20 s depois de ficar pronta |

### 2.1 Com a política atual (vigilância de 120 s)

| Troca | Execução | Resultado | Duração | Réplicas saudáveis | Pedidos falhados | Empréstimos confirmados e perdidos |
|---|---|---|---:|---:|---:|---:|
| v1 → v2 | [r1](../../../campaigns/rollout-release/rolling/results/20261229-193524_rolling-update-v1-v2_r1/rolling.md) | Aceite | 449 s | 2 a 3 | 0 de 5145 | 0 de 515 |
| v1 → v2 | [r2](../../../campaigns/rollout-release/rolling/results/20261229-200752_rolling-update-v1-v2_r2/rolling.md) | Aceite | 465 s | 2 a 3 | 0 de 5296 | 0 de 528 |
| v2 → v3 | [r1](../../../campaigns/rollout-release/rolling/results/20261229-194412_rolling-update-v2-v3_r1/rolling.md) | Aceite | 481 s | 2 a 3 | 0 de 5457 | 0 de 546 |
| v2 → v3 | [r2](../../../campaigns/rollout-release/rolling/results/20261229-201705_rolling-update-v2-v3_r2/rolling.md) | Aceite | 503 s | 2 a 3 | 0 de 5674 | 0 de 565 |
| v3 → v1 (regresso) | [r1](../../../campaigns/rollout-release/rolling/results/20261229-192642_rolling-back-v3-v1_r1/rolling.md) | Aceite | 444 s | 2 a 3 | 0 de 5095 | 0 de 510 |
| v3 → v1 (regresso) | [r2](../../../campaigns/rollout-release/rolling/results/20261229-195839_rolling-back-v3-v1_r2/rolling.md) | Aceite | 466 s | 2 a 3 | 0 de 5314 | 0 de 532 |
| v3 → v3-hangs | [r1](../../../campaigns/rollout-release/rolling/results/20261229-192215_rolling-faulty-v3-v3-hangs_r1/rolling.md) | Revertida | 191 s | 1 a 3 | 27 de 2544 (1,1 %) | 0 de 253 |
| v3 → v3-hangs | [r2](../../../campaigns/rollout-release/rolling/results/20261229-195337_rolling-faulty-v3-v3-hangs_r2/rolling.md) | Revertida | 217 s | 1 a 3 | 24 de 2810 (0,9 %) | 0 de 279 |

- **Continuidade.** Nas seis trocas entre versões boas não falhou nenhum dos 31 981 pedidos, e as duas versões responderam em simultâneo durante 162 a 210 s.
- **Regresso à versão anterior.** A v1 funcionou com a base de dados já alterada pela v2 e pela v3: as tabelas novas ficam lá e são ignoradas.
- **Falha controlada.** O Swarm reverteu sozinho cerca de 140 s depois do pedido de atualização. Uma réplica antiga esteve sempre em serviço. Entretanto, o Swarm ainda arranca outra réplica da versão má no lugar da que falhou; na r2 chegou a responder a pedidos durante 5 s, antes de ser retirada. Os pedidos perdidos concentram-se em cerca de 8 s: são os que foram enviados à réplica bloqueada antes de o Traefik a retirar.

| Momento na falha controlada (r1) | Desde o pedido de atualização |
|---|---:|
| A réplica nova fica pronta | 51 s |
| Bloqueia | cerca de 71 s |
| O Swarm dá-a como não saudável | 114 s |
| Começa a reposição da v3 | 138 s |
| As duas réplicas da v3 estão prontas | 185 s |

### 2.2 O que os ensaios mudaram

A primeira ronda usou a vigilância de 90 s definida na [`#45`](../provisioning/remote-and-rollback.md#43-o-que-os-ensaios-mudaram-na-política).

| Troca, com 90 s | Resultado | Duração | Pedidos falhados |
|---|---|---:|---:|
| [v1 → v2](../../../campaigns/rollout-release/rolling/results/20261229-140311_rolling-update-v1-v2_r1-soak90/rolling.md) | Aceite | 403 s | 2 de 4686 |
| [v2 → v3](../../../campaigns/rollout-release/rolling/results/20261229-184803_rolling-update-v2-v3_r1-soak90/rolling.md) | Aceite | 361 s | 0 de 4262 |
| [v3 → v3-hangs](../../../campaigns/rollout-release/rolling/results/20261229-185522_rolling-faulty-v3-v3-hangs_r1-soak90/rolling.md) | Revertida tarde | 365 s | **1097 de 4122 (26,6 %)** |

**A vigilância acabava no instante em que a falha era conhecida.** Uma versão que bloqueia 20 s depois de pronta só conta como falhada ao fim de cerca de 88 s: 20 até bloquear, 48 de deteção e 20 de paragem. A falha já não contou, o Swarm trocou a segunda réplica e as duas versões novas bloquearam. O serviço esteve cerca de 110 s sem réplicas. O ensaio da `#45` não o mostrou porque a versão usada bloqueava 5 s depois de pronta.

Com 120 s, o mesmo caso passou de 1097 pedidos falhados para 27 e 24. O preço é cerca de 1 min a mais por atualização.

**Paragem ordenada.** Quando a versão que sai não a tem (v1), perderam-se 2 pedidos em 15 127, ambos numa das três execuções e no momento em que a última réplica saiu. Quando a tem (v2 e v3), nenhum em 25 802. A diferença aponta no sentido esperado, mas com tão poucas falhas não prova, por si só, o efeito.

**Execuções excluídas.** Três execuções da primeira ronda ficaram de fora: duas porque a falha acima deixou empréstimos por devolver, e o serviço recusou, com razão, os seguintes; uma porque foi interrompida. O script passou a devolver os empréstimos abertos antes de cada execução.

## 3. Riscos e compromissos

| Risco | Controlo | O que fica por resolver |
|---|---|---|
| Versão nova bloqueia depois de aceite | Vigilância de 120 s | Só cobre bloqueios até cerca de 50 s depois de a réplica ficar pronta. Mais tarde, o Swarm reinicia as réplicas mas não volta atrás |
| Versão nova responde mal, mas está saudável | [*Kill switch*](dark-launch-kill-switch.md) para a funcionalidade nova; testes pós-*deployment* | O Swarm não vê respostas erradas. Durante a troca, uma parte dos clientes já as recebe |
| Versões incompatíveis em simultâneo | Só alterações aditivas à base de dados e às mensagens | Nada o verifica automaticamente: depende da revisão do código |
| Capacidade reduzida durante a falha | Uma réplica de cada vez | Com 2 réplicas, sobra uma durante cerca de 2 min. Se também falhar, o serviço pára |
| Pedidos sem resposta | O Traefik verifica as réplicas de 2 em 2 s | Um empréstimo pode ter sido criado sem o cliente o saber. O ensaio confirma que nenhum empréstimo **confirmado** se perdeu, não o contrário |

**Comparação com as outras estratégias**

| | *Rolling Update* | [Canary](canary-rollout.md) | *Blue/Green* |
|---|---|---|---|
| Exposição a uma versão má | Metade dos pedidos, com 2 réplicas | Percentagem escolhida | Todos, depois da troca |
| Voltar atrás | Minutos: arrancar réplicas | Segundos: mudar pesos | Segundos: mudar a rota |
| Recursos extra | Uma réplica | As réplicas do canary | Um conjunto completo |
| O que deteta sozinho | Réplicas que não respondem | Também erros e latência | O que for verificado antes da troca |

O *Rolling Update* serve para o *deployment* normal: não precisa de componentes adicionais e gasta pouca memória. Para uma mudança arriscada no comportamento, o canary limita melhor a exposição.

## 4. Limites

- Para caber na memória da máquina, os outros serviços Java correram com uma réplica e o `books-query` desligado.
- Um só nó, tráfego sintético e duas execuções por caso. As durações são desta máquina.
- Só foi ensaiada uma falha, o bloqueio. As versões que não arrancam ou nunca ficam prontas foram ensaiadas na [`#45`](../provisioning/remote-and-rollback.md#42-rollback-em-produção).
- Falta repetir no servidor real da `#45`.
