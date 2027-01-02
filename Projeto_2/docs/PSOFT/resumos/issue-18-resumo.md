# Resumo da `ISSUE-18` (`#47`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-18` ([#47](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/47)) — `[AMBOS] Protocolo de Medição Repetível e Instrumentação de Observabilidade para Campanhas`  
> **Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluído** — protocolo congelado em `2026-12-30` como `v1.0-frozen`

---

## 1. O que foi feito

### Ficheiros produzidos / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) | Protocolo de Medição Repetível de ODSOFT (`v1.0-frozen`): distinção `C2` (`[NEGÓCIO]`/`[EXPERIMENTAL]`/`[OPERACIONAL]`), mapa completo das campanhas dos 3 elementos (`C-LOAD-*`, `C-SCALE`, `C-ELAST`, `C-AVAIL`, `C-ROLLOUT-REL`, `C-REL-TEAM`), variáveis, catálogo de métricas `M1–M9` e `M4u`, justificação de ferramentas (`k6` + coletores leves), diagnóstico atual de Actuator/Micrometer nos serviços, *dataset* comum P1/P2 (10 ISBNs de *bootstrap*), procedimento (*warm-up* em pré-execução separada, exportação obrigatória de `p(99)`, duração, `n = 3` repetições, *cool-down*), critérios de aceitação, higiene de segredos, estrutura de `campaigns/` e ameaças à validade (incluindo âmbito por nó em Swarm). |
| [`../ARQSOFT/experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md) | Desenho experimental delimitado de ARQSOFT (`C1`, `2.4`): matriz `EXP-PERF-01`, `EXP-AVAIL-01..03`, `EXP-ELAST-01` e `EXP-COMPAT-01`, regras de comparação justa P1 vs. P2 (1 instância vs. múltiplas instâncias), tabela de rastreabilidade de reutilização ODSOFT → ARQSOFT (versão/commit/autoria) e ligação à revisão crítica de ADD (`ISSUE-29`). |
| [`../../campaigns/common/collect-meta.sh`](../../../campaigns/common/collect-meta.sh) | Coletor portável (Linux / macOS / Windows Git Bash) que gera `run-meta.json` com `run_id`, commit/branch Git, especificações CPU/RAM do host (incluindo `GlobalMemoryStatusEx` em Windows), versões de ferramentas (`k6`, Python), orquestrador (`compose`/`swarm`/`host`) e imagens/digests SHA256 (`RepoDigests`)/réplicas — sem nunca exportar segredos ou variáveis de ambiente. |
| [`../../campaigns/common/collect-metrics.sh`](../../../campaigns/common/collect-metrics.sh) | Coletor leve e portável de séries temporais (`docker stats` normalizado para `MiB`/`MB` + `docker service ls` em Swarm + *probes* HTTP `/actuator/health` parametrizáveis) que exporta `container-metrics.csv`. Recolhe também métricas Prometheus (`--prometheus`), termina de forma limpa com `--stop-file` e conta as amostras perdidas; se o Docker não responder, falha com erro visível. |
| [`../../campaigns/common/mark-event.sh`](../../../campaigns/common/mark-event.sh) | Regista o instante em que a falha é provocada, para calcular o tempo de deteção (TTD) e de recuperação (TTR). |
| [`../../campaigns/common/k6-helpers.js`](../../../campaigns/common/k6-helpers.js) | Módulo `k6` partilhado com `SUMMARY_TREND_STATS` (garantindo exportação de `p(99)`), os 10 ISBNs de *bootstrap* comuns entre P1 e P2, helper `loginJwt()`, `measurementOptions()` (separa a medição, `phase:measure`, do login e da preparação) e contadores discriminados `http_status_2xx`, `http_status_4xx`, `http_status_5xx` e `http_status_transport`. |
| [`../../campaigns/common/summarize-run.py`](../../../campaigns/common/summarize-run.py) | Agregador em Python 3 *stdlib* (zero dependências externas) que gera `summary.md`/`summary.json` para execuções individuais (`--run-dir`, calculando disponibilidade rigorosa sobre `5xx + transporte` quando presentes os contadores de `k6-helpers.js`) e tabelas comparativas com mediana, mínimo, máximo, desvio padrão e IQR entre `n` repetições (`--compare`). Calcula ainda disponibilidade por segundo, TTD/TTR e a comparação antes/depois (`--baseline`/`--candidate`), e avisa quando faltam dados ou o k6 não atingiu a carga pedida. |
| [`README.md`](../../ODSOFT/odsoft-documentation.md), [`../ARQSOFT/README.md`](../../ARQSOFT/arqsoft-documentation.md), [`../../campaigns/README.md`](../../../campaigns/README.md) | Índices navegáveis atualizados e guia rápido de utilização dos scripts partilhados. |

### Problemas identificados e corrigidos

1. **Portabilidade Windows Git Bash:** adicionada deteção automática `python3` / `python` / `py -3` em `collect-meta.sh` e `collect-metrics.sh`, além de leitura nativa de RAM no Windows via `GlobalMemoryStatusEx`.
2. **`p(99)` omisso por omissão no `k6`:** criado [`k6-helpers.js`](../../../campaigns/common/k6-helpers.js) com `SUMMARY_TREND_STATS` e documentada a flag `--summary-trend-stats` para evitar `p99 = n/a` nas campanhas.
3. **Discriminação `4xx` vs. `5xx` vs. transporte (`status=0`):** adicionados os contadores em `k6-helpers.js` e o respetivo parsing em `summarize-run.py` para alinhar exatamente a implementação com a fórmula `M3`/`M4` do protocolo.
4. **Exclusão técnica do *warm-up* no `k6`:** especificado no protocolo que o *warm-up* corre como pré-comando `k6` separado para não contaminar `k6-summary.json`.
5. **Rastreabilidade de `RepoDigests` (SHA256) e versão `k6`:** adicionados ao `run-meta.json` gerado por `collect-meta.sh`.
6. **Cobertura das campanhas dos colegas e limites:** acrescentada referência a Canary/Auto-Revoke (`4.2`), Rolling/Dark/Kill (`4.3`) e Beta/A-B (`4.4`), regra explícita de zero segredos em `run-meta.json` e limitação de âmbito por nó do `docker stats` em Swarm.
7. **Falhas sem medida de recuperação:** sem o instante da falha não havia TTD/TTR; resolvido com `mark-event.sh` e a série temporal do k6.
8. **Login contado na medição:** os pedidos de preparação entravam nas latências e na taxa de erro; o resumo usa agora só `phase:measure`.
9. **Telemetria perdida sem aviso:** com o Docker lento, o coletor passava a recolher só *probes* sem o dizer. Agora falha com erro visível.
10. **Paragem no Windows:** `kill -INT` não chega ao Python no Git Bash; substituído por `--stop-file`.

11. **A disponibilidade (`M4`) não via os `404` do *gateway*:** a campanha da `#56` mostrou que, com a única réplica em baixo, metade dos pedidos falhava e a `M4` só contava 6 % e 16 %. Criada a `M4u` (disponibilidade útil), que conta também os `4xx` inesperados. As outras métricas não mudaram: em `2027-01-02`, recalcular os 221 `summary.json` arquivados com o script atual deu os mesmos valores.
12. **Campanhas feitas antes do congelamento:** Canary, Beta, disponibilidade e Release Gradual já têm execuções com versões `v0.x`. A secção 1.3 do protocolo assume o desvio: são preliminares, não se misturam com as oficiais e não servem para ajustar limiares.

### Validação técnica efetuada

- Verificação de sintaxe (`bash -n`, `python3 -m py_compile` e validação estrutural de `k6-helpers.js`) sem erros.
- Execução fim-a-fim (*dry-run*) de `collect-meta.sh`, `collect-metrics.sh` (com *probe* HTTP real local + linhas `docker_stats`/`swarm_service`) e `summarize-run.py` em modo individual (`--run-dir`, validando discriminação `2xx`/`4xx`/`5xx`/`transporte`) e modo comparativo multi-repetição (`--compare`).
- Cálculo do TTD e do TTR usado com falhas reais nas campanhas oficiais da [`#56`](../../ODSOFT/measurement/availability-campaign.md) e da [`#48`](../../ODSOFT/rollout-release/blue-green-rollout.md#53-campanha-oficial-v10-frozen), com os dados arquivados.
- Verificação automática de integridade de todos os links relativos nos documentos criados e atualizados (`0` links partidos).

---

## 2. Congelamento (`v1.0-frozen`, `2026-12-30`)

| Condição | Como ficou |
|---|---|
| Limites e cenários (`#31`, Gonçalo) | Fechados como pressupostos do grupo, sem mudar nenhum valor numérico |
| Nomes dos *stacks* e coletores (`#43`) | Validados contra o `lms-staging` em `2026-12-29` |
| Ambiente das campanhas (`#45`) | Staging em Swarm local, na mesma máquina para tudo o que se compara. O servidor remoto deixou de ser condição |
| Revisão dos colegas | Pelo acompanhamento dos *commits* em `main`, sem PR |

**Corrigido antes de congelar**, por o texto não corresponder aos cenários ou aos scripts:

1. Os critérios `QA-PERF-01..03` e `QA-AVAIL-03` existiam nos cenários e faltavam na tabela de aceitação.
2. A `C-SCALE` só previa 60 pedidos/s, taxa a que a política não escala: ficou definido o que fazer nesse caso.
3. O texto pedia para limitar a CPU do k6 e registar o *seed*, e nenhum script o faz.
4. O mix descrevia um *endpoint* que o `load-mix.js` não usa e juntava *logins* e escritas numa só linha.
5. A comparação do MongoDB com um catálogo grande, pedida na Iteração 1, passou a cenário complementar (`C-CATALOG`). Compara as duas bases do P2 e não o P1, que usa H2 em memória.

## 3. Depois do congelamento

As campanhas oficiais estão feitas: `#48`, `#52`, `#54` (carga e `C-CATALOG`) e `#57` do Daniel; `#49`, `#51` e `#56` do Rafael; `#50`, `#53` e `#55` do Gonçalo. O que nelas se afastou do protocolo está na [secção 1.4](../../ODSOFT/measurement/measurement-protocol.md#14-desvios-das-campanhas-oficiais). As regras para mudar o protocolo depois de congelado estão na [secção 1.3](../../ODSOFT/measurement/measurement-protocol.md#13-versões-e-execuções-anteriores-ao-congelamento).
