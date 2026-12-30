# Campanha de elasticidade: subida e descida da procura

**Autor:** Gonçalo Neto (`1260529`) · **Issue:** [`#55`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/55) (`ISSUE-26`) · **Requisito:** ODSOFT NFR 2 (uso parcimonioso de *hardware*) · **Campanha:** `C-ELAST` do [protocolo](measurement-protocol.md) (`v0.11-pre-freeze`) · **Interpretação arquitetural (ARQSOFT):** [elasticity-experiments](../../ARQSOFT/evaluation/elasticity-experiments.md) · **Scripts:** [`campaigns/elasticity/`](../../../campaigns/elasticity/README.md)

> **Resultado:** o ciclo automático 2 → 4 → 2 funciona e repete-se, sem oscilar e libertando a memória. **Os tempos falham os objetivos** (146 s em vez de 60; 132 s em vez de 120) e, num só *host* sem CPU livre, **escalar piorou o serviço**. A 60 pedidos/s a política não escalou, como se pretendia.

## 1. Desenho

- **Perfil:** 60 s a 20 pedidos/s → 180 s a 180 → 180 s a 20. A mudança é instantânea, para se saber a partir de quando contar. Carga em malha aberta, com o mesmo *mix* da [`C-LOAD`](load-testing-staging.md) e 30 s de *warm-up* à parte.
- **Três modos, duas repetições:** `fixed` (2 réplicas sempre), `elastic` (a política decide) e `hold` (a política decide, mas o pico é de 60 pedidos/s). Na segunda repetição a ordem inverte-se.
- **Política:** a da [`#57`](scaling-scripts.md), sem alterações, avaliada de 10 em 10 s sobre os últimos 30 s, com passo de 2 réplicas e o serviço escolhido por ela (`auto`).
- **Ambiente:** Staging em Swarm num portátil com 8 CPU lógicos e 7,6 GB para o Docker, com o k6 na mesma máquina.

**Porquê 180 pedidos/s:** a regra dos [cenários](evaluation-scenarios.md) é usar a menor taxa que ultrapasse um limiar da política. Duas escadas de 30 s por patamar mostraram onde está:

| Pedidos/s | 60 | 100 | 140 | 160 | **180** | 200 |
|---|---:|---:|---:|---:|---:|---:|
| CPU por réplica do `authnusers` (limiar 70 %) | 25 % | 35 % | 51–59 % | 67 % | **78 %** | 100 % |
| `p95` (limiar 300 ms) | 80 ms | 81 ms | 83–98 ms | 105 ms | **120 ms** | 841 ms |

Em todos os patamares o serviço mais carregado foi o `lms-authnusers`, porque o *login* calcula bcrypt.

## 2. Resultados

Valores das duas repetições (r1 · r2). [Resumo gerado](../../../campaigns/elasticity/results/20261230-151840_c-elast/campaign-summary.md) e dados brutos na mesma pasta.

![Série temporal: procura, réplicas, CPU, RAM e latência](../../../campaigns/elasticity/results/20261230-151840_c-elast/timeline.svg)

| Cenário | Critério | Medido | |
|---|---|---:|---|
| `OP-ELAST-01` / `QA-ELAST-01` | Réplicas novas saudáveis ≤ 60 s depois do limiar | 145 s · 146 s | ❌ |
| | Erros < 1 % (pico) | 0,11 % · 1,05 % | ❌ na r2 |
| `OP-ELAST-01` / `QA-ELAST-02` | De volta a 2 réplicas ≤ 120 s | 124 s · 132 s | ❌ por pouco |
| | 0 erros causados pela retirada | 0 · 0 | ✅ |
| | CPU e memória libertadas | 1654 → 812 MiB · 1688 → 928 MiB | ✅ |
| `OP-ELAST-02` / `QA-ELAST-03` | 0 mudanças a 60 pedidos/s | 0 · 0 | ✅ |
| | No máximo uma subida e uma descida no ciclo | 1 + 1 · 1 + 1 | ✅ |

**Fixa e elástica, no mesmo pico:**

| | Fixa | Elástica |
|---|---:|---:|
| `p95`, 1.ª metade do pico (ms) | 110 · 2 779 | 287 · 2 635 |
| `p95`, 2.ª metade do pico (ms) | 130 · 11 523 | 7 364 · 30 057 |
| Pedidos com erro (execução toda) | 0 · 18 | 37 · 339 |
| CPU do *host*, 2.ª metade do pico | 72 % · 73 % | 98 % · 97 % |
| Custo do `authnusers` (réplica·segundo) | 840 · 839 | 1 333 · 1 360 |

## 3. Interpretação operacional

### 3.1 Para onde vão os 146 s da subida

| Etapa | r1 | r2 |
|---|---:|---:|
| Do limiar à decisão | 53 s | 44 s |
| Da decisão às réplicas saudáveis | 92 s | 103 s |

- **Decidir demora quase um minuto por desenho.** A média de 30 s tem de encher com amostras do pico, e o limiar tem de ser ultrapassado em duas avaliações seguidas.
- **O arranque, sozinho, já excede os 60 s.** Na `#57` demorou 61 s; aqui 92 e 103 s, porque o *host* estava com menos CPU livre. O arranque é mais lento precisamente quando faz mais falta.
- **As réplicas chegaram tarde:** ficaram saudáveis a cerca de 34 s do fim de um pico de 180 s. Um pico com menos de dois minutos e meio acaba antes de haver ajuda.

### 3.2 A descida falha por causa da ordem das esperas

O `cooldown` de 120 s começa quando as réplicas ficam prontas. Enquanto durava, o [`autoscale-loop.sh`](../../../infra/scaling/autoscale-loop.sh) punha a zero as confirmações seguidas. Assim, as 3 amostras de CPU baixa só começavam a contar no fim, embora já se verificassem um minuto antes.

Contar essas amostras durante o `cooldown`, sem agir, pouparia duas avaliações (cerca de 21 s). Pelos registos, a descida passaria para cerca de 103 s e 111 s, dentro do objetivo, sem mexer nos limiares. É um cálculo, ainda não ensaiado.

**Corrigido depois desta campanha (`2026-12-30`, `#57`):** o laço já conta estas amostras. Aplicado às decisões gravadas, desce 21 s e 22 s mais cedo. Falta confirmar numa execução nova.

### 3.3 Histerese e oscilação

- **Não houve oscilação:** uma subida e uma descida por ciclo, nas duas repetições.
- **A janela filtra picos isolados.** Na `hold` r2, uma amostra passou os 70 % de CPU e a política, bem, não reagiu.
- **O custo desta estabilidade é a lentidão** descrita acima. Encurtar a janela aproxima a subida dos 60 s, mas não chega, porque só o arranque já os ultrapassa.

### 3.4 Porque é que escalar piorou o serviço

1. **As réplicas novas gastam o CPU que faltava.** Na r1 a fixa serviu o pico com o *host* a 70–72 %. Na elástica, o `p95` passou de 152 para 1 698 ms nos 10 s a seguir à ordem de escala, com o *host* a subir de 81 para 99 %.
2. **O mesmo trabalho ficou mais caro.** Durante o pico, o `authnusers` usou em média 309 % de CPU na elástica e 159 % na fixa, para a mesma taxa pedida: soma-se o arranque, o código ainda por otimizar pela JVM e a disputa pelos núcleos.
3. **Formou-se uma fila que as réplicas novas não resolveram.** Todos os erros foram *logins*, ao fim de 30 s à espera de uma ligação à BD: os registos têm um *timeout* do HikariCP por cada erro (37, 339 e 18).

Isto confirma, com o ciclo completo, o que a [`#57`](scaling-scripts.md#4-resultados-c-scale) já tinha indicado. **Não prova que 4 réplicas sirvam pior do que 2:** o pico acabou pouco depois de estarem prontas, por isso mede-se sobretudo o custo de as arrancar.

Os erros aparecem como `401`, e não como `503`, porque a imagem `lms-authnusers:local` é anterior à correção `f18f53d`.

### 3.5 Libertação de recursos

Os contentores desaparecem 4 a 7 s depois da decisão, sem pedidos falhados por isso. Na r1 a memória voltou ao valor inicial (819 → 1 654 → 812 MiB). Na r2 ficaram 122 MiB a mais (806 → 928): as duas réplicas que restaram cresceram durante a sobrecarga, e a JVM não devolve logo essa memória ao sistema. A fixa r2, sem escalar, ficou igualmente acima do normal.

## 4. Limites

- **As duas repetições não são equivalentes.** A meio da `hold` r2 a máquina ficou mais lenta, por uma causa que não foi identificada. Com os mesmos 20 pedidos/s, a CPU por réplica passou de 7–8 % para 12–13 %. Por isso a fixa r2 também saturou, e fixa e elástica só devem ser comparadas dentro da mesma repetição. O sentido é igual nas duas; o tamanho da diferença não é conclusivo.
- **Uma só máquina**, com o k6 a disputar os mesmos núcleos. É uma medição do pior caso para a elasticidade.
- **O `lms-readers` correu com 1 réplica**, por falta de memória. Não recebe pedidos deste *mix*.
- **O laço só vê CPU.** Lê o `container-metrics.csv`, que não tem o `p95` nem os pedidos por servir, embora a política os inclua. Aqui a CPU bastou, mas uma saturação sem CPU alta (BD, *broker*) passaria despercebida.
- **Protocolo por congelar** e `n = 2`, o mínimo. As execuções oficiais repetem-se no servidor da `#45`.

## 5. Recomendações

| # | Mudança | Efeito esperado | Onde |
|---|---|---|---|
| 1 | Contar as amostras seguidas durante o `cooldown` | Descida em cerca de 105 s, dentro do objetivo | `autoscale-loop.sh` (`#57`): feito em `2026-12-30`, por medir |
| 2 | Passo de 1 réplica | Metade do CPU gasto em arranques simultâneos | `--step 1`, a ensaiar |
| 3 | Não escalar com o *host* acima de um limite de CPU | Evita o agravamento medido | Política (`#57`) |
| 4 | Repetir com folga de CPU e o k6 noutra máquina | Medir o ganho das 4 réplicas, e não só o custo | `#45` |
| 5 | Falhar mais depressa sem ligação à BD (*timeout* do HikariCP < 30 s) | A fila desfaz-se mais cedo | `lms-authnusers` |
