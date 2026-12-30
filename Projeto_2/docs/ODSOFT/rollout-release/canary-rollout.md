# Canary do `lms-books` com revogação automática

**Autor:** Rafael Brandão · **Issue:** [`#49`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/49) (`ISSUE-20`) · **Critérios:** ODSOFT `3.8` (estratégia de rollout individual) e `4.2` (revogação automática da *release* perante falhas nos testes) · **Campanha:** `C-REL-TEAM` do [protocolo de medição](../measurement/measurement-protocol.md)

| Artefacto | Função |
|---|---|
| [`infra/rollout/canary/stack.yml`](../../../infra/rollout/canary/stack.yml) | Stack Swarm: Traefik, PostgreSQL, RabbitMQ, MongoDB, `lms-authnusers` e duas *slots* (`blue`, `green`) de cada papel CQRS do `lms-books` |
| [`stack-up.sh`](../../../infra/rollout/canary/stack-up.sh) | Sobe o stack com a *release* estável na *slot* `blue` (2 réplicas por papel), semeia o *dataset* e valida-o |
| [`canary.sh`](../../../infra/rollout/canary/canary.sh) | O rollout: *deploy* sem exposição, etapas de peso, validação, *guardrails*, revogação ou promoção |
| [`validate-release.sh`](../../../infra/rollout/canary/validate-release.sh) | Testes de validação da *release* usados pelo `stack-up.sh` e nas máquinas sem Python. O `canary.sh` usa por omissão a suite da `#46` ([`canary-validation.sh`](../../../ci/validation/canary-validation.sh)); `VALIDATION_CMD` escolhe outra |
| [`routes.yml`](../../../infra/rollout/canary/routes.yml), [`lib.sh`](../../../infra/rollout/canary/lib.sh) | Rotas do Traefik e funções comuns (pesos, estado das *slots*, métricas) |
| [`campaigns/rollout-release/canary/`](../../../campaigns/rollout-release/canary/) | Tráfego contínuo k6 e `run-canary.sh` (uma execução medida); resultados em `results/` |
| [`Jenkinsfile`](../../../infra/rollout/canary/Jenkinsfile) | Job `lms-books-canary`: a execução medida sobre a imagem do último `lms-books-ci` (por *digest*), com a evidência arquivada no *build* |

## 1. Mecanismo

![Estados da slot candidata](diagrams/canary-states.png)

*Fonte: [`diagrams/canary-states.puml`](diagrams/canary-states.puml).*

- **Duas *slots* por papel.** A versão estável e a candidata coexistem como serviços Swarm distintos (`books-command-blue/green`, `books-query-blue/green`), na mesma rede e com as mesmas BD. A *slot* viva é a que tem a etiqueta `lms.slot.state=live`, e cada *release* vai para a outra. As *slots* alternam a cada promoção, por isso não há uma segunda transição para "voltar ao azul".
- **Exposição só pelo Traefik.** Os *routers* do `lms-books` apontam para dois serviços *weighted* (`books-command`, `books-query`) definidos num ficheiro do *file provider*. O `canary.sh` reescreve esse ficheiro em cada etapa: escreve-o dentro do contentor do Traefik com um `rename` atómico, para funcionar também com um `DOCKER_HOST` remoto. O peso é o mesmo nos dois papéis. Os pedidos com o cabeçalho `X-LMS-Canary: always` vão sempre para a candidata: é por aí que a suite de validação a testa de forma determinística.
- ***Deploy* separado da exposição.** A candidata arranca com 2 réplicas por papel, a mesma capacidade da viva, e só recebe tráfego quando o Swarm a dá como `running` e o *health check* do Traefik vê todas as réplicas `UP`. Uma candidata que não chega a esse estado em `READY_TIMEOUT` é removida sem nunca ter sido exposta.
- **Por etapa** (`STEPS`, por omissão `10 25 50 100`):
  1. aplica os pesos e espera que o Traefik os carregue (API `/api/http/services`);
  2. corre a validação da *release* contra a candidata;
  3. observa o tráfego real durante `OBSERVE_SECONDS` (30 s) e compara candidata e viva com as métricas Prometheus do Traefik, por serviço.
  
  A etapa só avança se as duas verificações passarem.
- **Revogação** (qualquer falha, incluindo erro ou interrupção do script com a candidata exposta):
  1. pesos a 100 % na viva;
  2. verificação de que a candidata deixou de receber pedidos e de que a viva passa a validação;
  3. candidata a 0 réplicas.
  
  O script termina com `exit 1`, que é o que um pipeline usa para falhar a etapa.
- **Promoção:** a candidata fica com 100 % e passa a viva. A anterior é drenada (`DRAIN_SECONDS`) e escalada para 0.

### 1.1 Testes de validação da *release*

Por omissão corre a [suite pós-deploy da `#46`](../pipelines/smoke-and-validation.md#via-canarysh-49), que cobre a versão candidata nos dois papéis, leituras, escrita de uma cópia e segurança (não inclui o caso do livro inexistente). O ensaio local está [registado com a suite](../pipelines/smoke-and-validation.md#4-evidências-de-validação-local-após-revisão-2026-12-28--2026-12-29). A tabela descreve o `validate-release.sh`, que foi a suite das execuções da secção 3 e continua a correr nas máquinas sem Python.

| Verificação | Lado | Esperado |
|---|---|---|
| `/actuator/info` com o cabeçalho canary e `X-LMS-Role` | *query* e *command* | `release` = imagem candidata (prova o encaminhamento antes de confiar nos resultados) |
| 3 livros do *bootstrap* por ISBN | *query* | `200` com o ISBN no corpo |
| Pesquisa por título, autores por nome | *query* | `200` com resultados |
| Livro inexistente | *query* | `404` |
| Cópia acrescentada ao livro de teste `9780306406157` | *command* (BD + Outbox) | `201` com `copyId` |
| Leitura sem *token*; escrita como `READER` | ambos | `401`; `403` |

O código `2` ("a suite não correu", por exemplo porque o login falhou) é repetido duas vezes. Se persistir, a *release* é tratada como falhada: sem evidência, não se expõe mais.

### 1.2 *Guardrails* (tráfego real, por papel)

| Regra | Valor | Justificação |
|---|---|---|
| Amostra mínima da candidata | 20 pedidos (*query*), 5 (*command*) | Abaixo disto uma taxa de erro não significa nada. Com tráfego insuficiente, a observação é prolongada até 2 janelas e depois a *release* é revogada (*fail-safe*) |
| Taxa de `5xx` da candidata | ≤ máx(2 × viva, 1 %) | Erros do servidor; tolera o ruído da viva |
| Taxa de `4xx` da candidata | ≤ viva + 5 pp | Comparação relativa: os `4xx` legítimos dos utilizadores aparecem nas duas versões |
| Latência média da candidata | ≤ 2 × viva, ignorada abaixo de 200 ms | A JVM nova é 2–3× mais lenta nos primeiros segundos (JIT); sem o piso seria um falso alarme em todas as *releases* |

A 100 % a viva já não recebe tráfego, por isso a candidata é comparada com as taxas da viva na etapa anterior.

## 2. Execução reproduzível

A partir de `Projeto_2/`, com Docker (o Swarm é iniciado se não estiver ativo), Git Bash no Windows e Python para os resumos do protocolo:

```bash
./infra/rollout/canary/stack-up.sh ghcr.io/rafaelbrandao04/lms-books:2.0.2-d9afa3b            # estável em blue
./infra/rollout/canary/canary.sh ghcr.io/rafaelbrandao04/lms-books:2.0.2-3dd2b43              # só o rollout
./campaigns/rollout-release/canary/run-canary.sh success         <imagem> <rep>   # medido: espera promoção
./campaigns/rollout-release/canary/run-canary.sh induced-failure <imagem> <rep>   # espera revogação
./campaigns/rollout-release/canary/run-canary.sh not-ready       <imagem> <rep>   # espera abortar sem exposição
./infra/rollout/canary/stack-up.sh down
```

Cada execução medida recria o stack quando a *release* viva não é a estável (`STABLE_IMAGE`), para todas partirem do mesmo estado. Envia 10 req/s com o *mix* do protocolo (50 % livro por ISBN, 25 % pesquisa, 15 % autores, 10 % cópias do livro de teste), desde 30 s antes do rollout até 30 s depois. Guarda em `results/<data>_canary-<cenário>_r<n>/` os ficheiros do protocolo (`run-meta.json`, `k6-summary.json`, `k6-timeseries.csv`, `container-metrics.csv`, `events.csv`, `summary.md`) e ainda `canary.log`, `canary-steps.csv` e um `validation-*.log` por etapa.

**Falha induzida.** A candidata recebe `SERVER_MAXHTTPREQUESTHEADERSIZE=768B`, uma configuração de produção errada:
- os *health checks* passam, porque os pedidos deles são pequenos;
- todos os pedidos com JWT (cerca de 860 bytes) recebem `400`.

É exatamente a falha que os *health checks* não apanham e os testes de validação apanham. O cenário `not-ready` põe o lado *command* a autenticar-se no PostgreSQL com um utilizador que não existe.

**No Jenkins** (`lms-books-canary`, parâmetros `SCENARIO` e `CANDIDATE_IMAGE`), o resultado do *build* diz o que aconteceu à *release*:
- `SUCCESS`: promovida;
- `UNSTABLE`: revogada ou abortada antes da exposição, com o motivo na etapa e na descrição do *build*;
- `FAILURE`: resultado diferente do esperado para o cenário, ou a execução partiu-se.

Só a evidência dessa execução é arquivada.

## 3. Resultados

Candidata `2.0.2-3dd2b43` (inclui o *timeout* de 3 s do MongoDB no lado *query*) sobre a estável `2.0.2-d9afa3b`. Stack Swarm de um nó em Docker Desktop (16 CPUs, 7 GB para o Docker).

Cinco execuções medidas, todas com o resultado esperado (`run-canary.sh` terminou com `0`). Cada linha liga à pasta com os dados brutos.

| Execução | Resultado | Pedidos k6 | `4xx` / `5xx` | Disponibilidade (M4) | p95 / p99 (ms) | Duração do rollout |
|---|---|---:|---:|---:|---:|---|
| [`success_r1`](../../../campaigns/rollout-release/canary/results/20261227-233322_canary-success_r1/summary.md) | promovida | 3577 | 0 / 0 | 100 % | 110,9 / 317,6 | 4 min 55 s (94 s até ficar pronta, 3 min 18 s exposta) |
| [`success_r2`](../../../campaigns/rollout-release/canary/results/20261227-235050_canary-success_r2/summary.md) | promovida | 2867 | 0 / 0 | 100 % | 29,0 / 49,2 | 3 min 46 s (50 s até ficar pronta, 2 min 53 s exposta) |
| [`induced-failure_r1`](../../../campaigns/rollout-release/canary/results/20261227-234236_canary-induced-failure_r1/summary.md) | revogada a 10 % | 1423 | 9 / 0 | 100 % | 63,3 / 98,9 | 1 min 19 s |
| [`induced-failure_r2`](../../../campaigns/rollout-release/canary/results/20261227-234508_canary-induced-failure_r2/summary.md) | revogada a 10 % | 1387 | 10 / 0 | 100 % | 49,4 / 82,2 | 1 min 16 s |
| [`not-ready_r1`](../../../campaigns/rollout-release/canary/results/20261227-234735_canary-not-ready_r1/summary.md) | abortada sem exposição | 1868 | 0 / 0 | 100 % | 30,1 / 47,6 | 2 min 4 s (`READY_TIMEOUT` 120 s) |

A disponibilidade M4 do protocolo só conta `5xx` e erros de transporte. A falha induzida aparece como `400`, por isso nela o indicador relevante é a taxa de erro: 0,63 % e 0,72 % dos pedidos (*checks* do k6 a 99,37 % e 99,28 %).

**Revogação** (instantes de `events.csv` e `canary.log`):

| Execução | Exposição até à deteção (TTD) | Deteção → pesos retirados | Deteção → último pedido na candidata | Deteção → estado seguro verificado | Exposição até à recuperação (TTR) |
|---|---:|---:|---:|---:|---:|
| `induced-failure_r1` | 5,7 s | 1,1 s | 3 s | 12,9 s | 18,7 s |
| `induced-failure_r2` | 6,3 s | 1,3 s | 4 s | 12,9 s | 19,2 s |

A deteção é a validação da etapa de 10 %: 8 das 10 verificações deram `400`. As duas que passaram (`/actuator/info` e leitura sem *token*) são as que não levam JWT, e confirmam que o pedido chegou mesmo à candidata. O estado seguro inclui 5 s sem pedidos na candidata e a validação da viva.

**Repartição nas execuções de sucesso** (lado *query*, por etapa; `canary-steps.csv`):

| Etapa | Pedidos candidata / viva (r1 · r2) | Latência média candidata / viva, ms (r1 · r2) | *Command* candidata / viva (r1 · r2) |
|---|---|---|---|
| 10 % | 27 / 245 · 27 / 244 | 31,0 / 11,2 · 19,2 / 4,2 | 3 / 27 · 3 / 27 (amostra < 5, não julgado) |
| 25 % | 68 / 204 · 68 / 203 | 16,0 / 7,8 · 11,1 / 4,2 | 8 / 22 · 8 / 22 |
| 50 % | 136 / 136 · 136 / 135 | 9,9 / 5,3 · 9,5 / 4,2 | 15 / 15 · 15 / 15 |
| 100 % | 270 · 271 (viva da etapa anterior: 136 · 135) | 8,8 / 5,3 · 7,6 / 4,2 | 30 · 30 |

Todas as etapas passaram, com 0 `4xx` e 0 `5xx` nas duas versões. A repartição bate com o peso pedido (9,9 %, 25,0 %, 50,0 %), porque o Traefik reparte por *round-robin* ponderado e não ao acaso.

**No Jenkins**, com a imagem publicada pelo `lms-books-ci`, por *digest* (#8, `sha256:3ddd7191b4d5…`, nos *builds* #1 a #3; #12, `sha256:93788c34ee9c…`, no #4):

| *Build* | Cenário | Resultado | Pedidos k6 | `4xx` / `5xx` | Tempos |
|---|---|---|---:|---:|---|
| `lms-books-canary` #1 | `success` | promovida | 2827 | 0 / 0 | rollout de 3 min 42 s |
| `lms-books-canary` #2 | `induced-failure` | revogada a 10 % | 1268 | 6 / 0 | TTD 4,1 s; retirada 0,9 s; último pedido na candidata 3 s; estado seguro 11,0 s; TTR 15,1 s |
| `lms-books-canary` #3 | `induced-failure` | revogada a 10 %, *build* `UNSTABLE` | 1254 | 6 / 0 | TTD 4,1 s; retirada 0,8 s; último pedido na candidata 2 s; estado seguro 10,6 s; TTR 14,7 s |
| `lms-books-canary` #4 | `success` | promovida | 2667 | 0 / 0 | rollout de 3 min 26 s; p95 29,7 ms |

Os *builds* #1 e #2 correram antes de o resultado do *build* distinguir a revogação. O #3 fica `UNSTABLE`, com a descrição "induced-failure: revoked (release validation failed at 10 %)" e só a evidência dessa execução arquivada. O #4 é a primeira execução com o *keepalive* do PostgreSQL: 36 ligações no fim, em vez das 100 em que o stack estava esgotado. Nos três primeiros o agente Jenkins não tinha Python, por isso não há `summary.md`: os números vêm do `k6-summary.json` e do `events.csv` arquivados.

## 4. Análise

- **Porque validar depois de expor, e não só antes.** A validação funcional antes da produção é o papel dos *smoke tests* de *staging* (`#46`). A falha induzida é uma configuração que só existe em produção e passa os *health checks*. O canary limita o impacto a 10 % dos pedidos durante a janela de deteção, e o resultado mostra-o: 9 e 10 pedidos com `400` (0,63 % e 0,72 % do total) e nenhum `5xx`. Todos ocorreram entre a primeira exposição e 2–3 s depois da retirada dos pesos, a cerca de 1 pedido por segundo (10 % de 10 req/s). Com um *recreate*, todos os pedidos autenticados falhariam até alguém reparar.
- **O que os pesos controlam e o que não controlam.**
  - Os pesos repartem pedidos HTTP, não utilizadores: o mesmo utilizador pode ver as duas versões em pedidos seguidos. Para coortes estáveis há o acesso beta (`#51`) e a *release* gradual (`#52`).
  - O consumo de mensagens não é repartido. As réplicas *query* da candidata consomem eventos da fila partilhada desde que arrancam, e as *command* publicam pela mesma Outbox.
  - Por isso, uma *release* tem de ser compatível com a anterior nos eventos e no esquema (*expand and contract*, catálogo de eventos), e a revogação não desfaz escritas já feitas pela candidata.
- **Falsos alarmes** e como estão contidos:
  - amostras pequenas: amostra mínima e prolongamento da observação;
  - latência de arranque da JVM: piso de 200 ms. Sem ele, as duas execuções de sucesso teriam sido revogadas a 10 %: a candidata estava a 2,8× e 4,6× da viva, mas abaixo de 32 ms;
  - `4xx` legítimos: comparação relativa com a viva;
  - falha da própria suite (login): código `2` repetido.
  
  O custo do lado seguro é que uma *release* boa pode ser revogada por falta de tráfego ou por uma falha transitória do `lms-authnusers`. Prefere-se isso a expor uma *release* sem evidência.
- **Falsos negativos.**
  - Os *guardrails* médios não veem um erro que afete só uma operação rara (ex.: 1 pedido em 1000).
  - Com 10 req/s, o lado *command* só é avaliado a partir de 25 %.
  - Ambos os casos ficam para a validação funcional, que exercita a escrita em todas as etapas.
- **Atraso entre a configuração e o encaminhamento.** A API do Traefik mostra os pesos novos antes de o encaminhamento mudar: nas duas revogações a candidata ainda recebeu pedidos 2–3 s depois de os pesos estarem retirados. Por isso, a retirada só é dada como verificada quando o contador de pedidos da candidata pára durante 5 s com a viva a servir. O instante do último pedido fica registado.
- **Falha da recuperação.**
  - Se o Traefik não carregar os pesos novos em 30 s, o script termina com erro sem escalar a candidata para 0. Um serviço *weighted* que aponte para uma *slot* sem tarefas deixa a rota inválida, e isso seria uma indisponibilidade total.
  - Fica tudo registado e é preciso intervenção manual. A revogação depende do Traefik, que é um ponto único neste stack de um nó; nos ambientes da `#43` deve ter réplicas.
- **Comparação.**

  | | Canary (este) | Blue/Green (`#48`) | Rolling Update (`#50`) |
  |---|---|---|---|
  | Coexistência | duas versões com tráfego repartido | duas versões, uma com tráfego | réplicas misturadas durante a troca |
  | Capacidade extra | 2× durante o rollout | 2× durante a troca | 1 réplica (`start-first`) |
  | Evidência antes da exposição total | sim, por etapas e com métricas | só testes da cor inativa | só *health checks* |
  | Raio de impacto de uma falha | % da etapa × tempo de deteção | 100 % após a troca | réplicas já atualizadas |
  | Duração (aqui) | ~5 min | segundos | segundos a minutos |

  O canary troca tempo e capacidade por evidência sob tráfego real e um impacto limitado. Compensa quando a *release* traz mudanças que só o tráfego real exercita. Numa correção urgente e de baixo risco, o Blue/Green é mais rápido.
- **Limites desta medição.**
  - Um nó, tráfego sintético de 10 req/s e granularidade de 1 s nos tempos.
  - O impacto em utilizadores depende da taxa real, porque o número de pedidos afetados é o peso × a taxa × o tempo de deteção.
  - As BD são partilhadas pelas duas *slots*, como numa instalação real, por isso o estado da candidata revogada fica nelas (cópias no livro de teste).

## 5. Pendentes

- Correr o mesmo `canary.sh` nos ambientes da `#43` (servidor remoto da `#45`) e chamá-lo na promoção para produção do serviço A (`#44`).
- Repetir o job `lms-books-canary` com a suite da `#46`: os *builds* #1 a #4 correram ainda com o `validate-release.sh`.
- Repetir as execuções depois do congelamento do protocolo (`v1.0-frozen`, secção 8): estas correram com `v0.9-pre-freeze`.
