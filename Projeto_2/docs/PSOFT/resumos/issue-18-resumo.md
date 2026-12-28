# Resumo da `ISSUE-18` (`#47`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-18` ([#47](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/47)) — `[AMBOS] Protocolo de Medição Repetível e Instrumentação de Observabilidade para Campanhas`  
> **Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Data de atualização:** `2026-12-28`  
> **Progresso atual:** **~75% concluído** *(100% da Parte A autónoma concluída, revista e validada; faltam sincronizações com `ISSUE-02`, `ISSUE-14`, `ISSUE-16` e revisão/congelamento em PR pelos colegas para fechar a 100%)*

---

## 1. Tudo o que foi feito (Parte A)

### Ficheiros produzidos / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) | Protocolo de Medição Repetível de ODSOFT (`v0.10-pre-freeze`): distinção `C2` (`[NEGÓCIO]`/`[EXPERIMENTAL]`/`[OPERACIONAL]`), mapa completo das campanhas dos 3 elementos (`C-LOAD-*`, `C-SCALE`, `C-ELAST`, `C-AVAIL`, `C-ROLLOUT-REL`, `C-REL-TEAM`), variáveis, catálogo de métricas `M1–M9` e `M4u`, justificação de ferramentas (`k6` + coletores leves), diagnóstico atual de Actuator/Micrometer nos serviços, *dataset* comum P1/P2 (10 ISBNs de *bootstrap*), procedimento (*warm-up* em pré-execução separada, exportação obrigatória de `p(99)`, duração, `n = 3` repetições, *cool-down*), critérios de aceitação provisórios, higiene de segredos, estrutura de `campaigns/` e ameaças à validade (incluindo âmbito por nó em Swarm). |
| [`../ARQSOFT/experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md) | Desenho experimental delimitado de ARQSOFT (`C1`, `2.4`): matriz `EXP-PERF-01`, `EXP-AVAIL-01..03`, `EXP-ELAST-01` e `EXP-COMPAT-01`, regras de comparação justa P1 vs. P2 (1 instância vs. múltiplas instâncias), tabela de rastreabilidade de reutilização ODSOFT → ARQSOFT (versão/commit/autoria) e ligação à revisão crítica de ADD (`ISSUE-29`). |
| [`../../campaigns/common/collect-meta.sh`](../../../campaigns/common/collect-meta.sh) | Coletor portável (Linux / macOS / Windows Git Bash) que gera `run-meta.json` com `run_id`, commit/branch Git, especificações CPU/RAM do host (incluindo `GlobalMemoryStatusEx` em Windows), versões de ferramentas (`k6`, Python), orquestrador (`compose`/`swarm`/`host`) e imagens/digests SHA256 (`RepoDigests`)/réplicas — sem nunca exportar segredos ou variáveis de ambiente. |
| [`../../campaigns/common/collect-metrics.sh`](../../../campaigns/common/collect-metrics.sh) | Coletor leve e portável de séries temporais (`docker stats` normalizado para `MiB`/`MB` + `docker service ls` em Swarm + *probes* HTTP `/actuator/health` parametrizáveis) que exporta `container-metrics.csv`. Recolhe também métricas Prometheus (`--prometheus`), termina de forma limpa com `--stop-file` e conta as amostras perdidas; se o Docker não responder, falha com erro visível. |
| [`../../campaigns/common/mark-event.sh`](../../../campaigns/common/mark-event.sh) | Regista o instante em que a falha é provocada, para calcular o tempo de deteção (TTD) e de recuperação (TTR). |
| [`../../campaigns/common/k6-helpers.js`](../../../campaigns/common/k6-helpers.js) | Módulo `k6` partilhado com `SUMMARY_TREND_STATS` (garantindo exportação de `p(99)`), os 10 ISBNs de *bootstrap* comuns entre P1 e P2, helper `loginJwt()`, `measurementOptions()` (separa a medição, `phase:measure`, do login e da preparação) e contadores discriminados `http_status_2xx`, `http_status_4xx`, `http_status_5xx` e `http_status_transport`. |
| [`../../campaigns/common/summarize-run.py`](../../../campaigns/common/summarize-run.py) | Agregador em Python 3 *stdlib* (zero dependências externas) que gera `summary.md`/`summary.json` para execuções individuais (`--run-dir`, calculando disponibilidade rigorosa sobre `5xx + transporte` quando presentes os contadores de `k6-helpers.js`) e tabelas comparativas com mediana, mínimo, máximo, desvio padrão e IQR entre `n` repetições (`--compare`). Calcula ainda disponibilidade por segundo, TTD/TTR e a comparação antes/depois (`--baseline`/`--candidate`), e avisa quando faltam dados ou o k6 não atingiu a carga pedida. |
| [`README.md`](../../ODSOFT/odsoft-documentation.md), [`../ARQSOFT/README.md`](../../ARQSOFT/arqsoft-documentation.md), [`../../campaigns/README.md`](../../../campaigns/README.md) | Índices navegáveis atualizados e guia rápido de utilização dos scripts partilhados. |

### Problemas identificados e corrigidos durante a revisão da Parte A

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

11. **A disponibilidade (`M4`) não via os `404` do *gateway*:** a campanha da `#56` mostrou que, com a única réplica em baixo, metade dos pedidos falhava e a `M4` só contava 6 % e 16 %. Criada a `M4u` (disponibilidade útil), que conta também os `4xx` inesperados. Recalculados os 57 resultados já publicados: todas as métricas anteriores dão o mesmo valor.
12. **Campanhas feitas antes do congelamento:** Canary, Beta, disponibilidade e Release Gradual já têm execuções com versões `v0.x`. A secção 1.3 do protocolo assume o desvio: são preliminares, não se misturam com as oficiais e não servem para ajustar limiares.

### Validação técnica efetuada

- Verificação de sintaxe (`bash -n`, `python3 -m py_compile` e validação estrutural de `k6-helpers.js`) sem erros.
- Execução fim-a-fim (*dry-run*) de `collect-meta.sh`, `collect-metrics.sh` (com *probe* HTTP real local + linhas `docker_stats`/`swarm_service`) e `summarize-run.py` em modo individual (`--run-dir`, validando discriminação `2xx`/`4xx`/`5xx`/`transporte`) e modo comparativo multi-repetição (`--compare`).
- Ensaio real com k6 1.8.1 e contentores Docker, provocando uma falha com `docker kill` e outra com `docker pause`: TTD de 1,0 s, TTR de 15,3 s e comparação antes/depois gerada sem erros. Serve para validar os scripts, **não é um resultado de campanha**.
- Verificação automática de integridade de todos os links relativos nos documentos criados e atualizados (`0` links partidos).

---

## 2. Tudo o que falta para concluir a `ISSUE-18` a 100%

A `ISSUE-18` (`#47`) **não pode ser fechada a 100% ainda** porque depende de entregas externas dos colegas e do congelamento formal antes das campanhas (`C1`):

| # | Marcador nos Docs | Issue Bloqueante | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|---|
| 1 | `TODO(#31)` | **`ISSUE-02` (`#31`)** — PO & Cenários *(dependência formal)* | **Gonçalo** *(Lead)* | Substituir os valores `[PROVISÓRIO #31]` em [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) e [`experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md) pelos valores oficiais de `Y` req/período, mix leitura/escrita, SLAs (`p95`/`p99`/erro), escopo/duração das falhas controladas e IDs dos cenários. | `C1`/`C2` exigem rastreabilidade aos cenários acordados com o PO / pressupostos oficiais do grupo antes do congelamento do protocolo. |
| 2 | `TODO(#43)` | **`ISSUE-14` (`#43`)** — IaC Dev/Staging/Prod + Traefik *(dependência formal)* | **Gonçalo** | Preencher os nomes finais dos stacks/serviços/redes de Staging e Production na Secção 4.1 e validar `collect-meta.sh` + `collect-metrics.sh` contra o stack Swarm real (`≥2` réplicas, sem o bug atual de `postgres` `replicas: 2`). | Garante que os coletores funcionam sem ajustes manuais nas campanhas oficiais (`ISSUE-25`, `26`, `27`, `19`, `23`). |
| 3 | `TODO(#45)` | **`ISSUE-16` (`#45`)** — Servidor Docker Remoto *(alinhamento)* | **Gonçalo** | Confirmar na Secção 4.1 se as campanhas correm em Swarm local ou no servidor Docker remoto (e respetivas especificações de host/ligação Docker Context). | Impacta diretamente o hardware declarado e as ameaças à validade das medições. |
| 4 | — | **Revisão e Freeze em PR** | **Rafael + Gonçalo** | Rever os documentos e scripts (confirmando cobertura de `ISSUE-25`, `26`, `27`, `19`, `23` e `20–24`), aprovar em PR no repositório do grupo e promover a versão para `v1.0-frozen` **antes** das campanhas oficiais (as já feitas são preliminares). | Regra de equipa nas `[AMBOS]` (*Lead executa, colegas revisam*) e exigência de `C1` (*protocol before campaigns*). |

*(Nota complementar: a exposição de `/actuator/prometheus` em `lms-authnusers` já foi feita na `ISSUE-08`; a de `lms-books` será alinhada na `ISSUE-06`–`13`, não bloqueando o funcionamento base de `collect-metrics.sh` que opera ao nível de contentores e probes HTTP.)*

---

## 3. Como fechar os últimos ~25% assim que `#31`, `#43` e `#45` avançarem

1. Atualizar [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) e [`experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md) com os valores oficiais de `ISSUE-02` (`#31`), removendo todos os `TODO(#31)`.
2. Validar `collect-meta.sh` e `collect-metrics.sh` sobre o ambiente Staging oficial de `ISSUE-14` (`#43`) e registar a topologia/host definitivos (`#45`), removendo `TODO(#43)` e `TODO(#45)`.
3. Submeter para revisão de **Rafael** e **Gonçalo**, atualizar a versão para `v1.0-frozen` com o SHA do commit e fechar a issue `#47` — desbloqueando imediatamente a execução das campanhas (`ISSUE-25`, `26`, `27`, `19`, `23`).
