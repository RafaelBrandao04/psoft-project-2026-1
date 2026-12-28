# `campaigns/rollout-release/gradual/` — Release Gradual (`ISSUE-23` / `#52`)

Campanha automatizada e repetível **`C-ROLLOUT-REL`** para demonstrar **Release Gradual** (`ODSOFT 4.4`) e **Exposição Progressiva sem Interrupção Observável** (`ODSOFT 4.1`) sobre `lms-authnusers` (feature flag `enhanced-account-profile` em `GET /api/users/me`), com estado partilhado entre réplicas (PostgreSQL + cache TTL `500 ms` + invalidação RabbitMQ *fanout*), **sem redeploy**.

## Ficheiros

| Ficheiro | Função |
|---|---|
| [`gradual_release_cohort.py`](gradual_release_cohort.py) | CLI Python 3 *stdlib* (`prepare`, `set-stage`, `verify-stage`, `check-stage`, `analyze-stages`). Garante o mesmo hash SHA-256 `u32 % 100` de `RolloutBucket.java`, verifica inclusão/exclusão exata e nunca grava tokens/passwords nos relatórios. |
| [`test_gradual_release_cohort.py`](test_gradual_release_cohort.py) | Testes unitários (`unittest`) com servidor HTTP *mock*, vetores SHA-256 cruzados com Java e validação de ausência de segredos. |
| [`gradual-release.js`](gradual-release.js) | Script `k6` em malha aberta (`constant-arrival-rate`), usando [`../../common/k6-helpers.js`](../../common/k6-helpers.js), com métricas por segmento (`feature_on_*`, `feature_off_*`, `feature_contract_errors`). |
| [`stack.yml`](stack.yml), [`env-up.sh`](env-up.sh) | Ambiente próprio em Docker Swarm: 2 réplicas de `lms-authnusers` atrás do Traefik, PostgreSQL e RabbitMQ, com a BD semeada uma vez e uma porta por réplica só para a telemetria. |
| [`run-gradual-release.sh`](run-gradual-release.sh) | Orquestrador da campanha completa (`collect-meta.sh` → `prepare` → *warm-up* separado `30 s` → `collect-metrics.sh` + `k6` contínuo → `0% → 10% → 25% → 50% → 100%`, com *gate* automático em cada etapa → `summarize-run.py` + `analyze-stages`). |

## Pré-requisitos

- Python 3.8+
- `k6` nativo (ou fallback automático via `grafana/k6:0.54.0` em Docker)
- Credenciais `LIBRARIAN` ou `ADMIN` exportadas em variáveis de ambiente (nunca em linha de comando ou ficheiros versionados):

```bash
export LMS_ADMIN_USERNAME="maria@gmail.com"
export LMS_ADMIN_PASSWORD="<password>"
```

## Dry-run local (validação de scripts — não é resultado oficial)

```bash
./Projeto_2/campaigns/rollout-release/gradual/run-gradual-release.sh \
  --env local-dry-run \
  --gateway-url http://localhost:8000 \
  --service-url http://localhost:8084 \
  --rate 10 --stage-seconds 20 --dry-run
```

## Execução em Swarm local (2 réplicas)

```bash
docker swarm init                                  # se ainda não estiver ativo
(cd Projeto_2/services/lms-authnusers && ./mvnw -B -q package -DskipTests && docker build -t lms-authnusers:gradual-local .)
cd Projeto_2/campaigns/rollout-release/gradual
./env-up.sh lms-authnusers:gradual-local           # no fim escreve as opções a usar
OPTS="--env swarm-local --gateway-url http://localhost:8120 --service-url http://localhost:9121 --service-url http://localhost:9122"
./run-gradual-release.sh $OPTS --repetition 1                   # cerca de 4 min
./run-gradual-release.sh $OPTS --repetition 1 --test-rollback   # recuo automático a 25%
./env-up.sh down
```

## Execução oficial (após `#43` Swarm ≥2 réplicas e `#47` `v1.0-frozen`)

```bash
# Progresso completo 0% -> 10% -> 25% -> 50% -> 100% (ex.: repetições 1..3)
./Projeto_2/campaigns/rollout-release/gradual/run-gradual-release.sh \
  --env staging \
  --repetition 1 \
  --gateway-url http://<host-staging> \
  --service-url http://<users-replica-1>:8080 \
  --service-url http://<users-replica-2>:8080 \
  --rate 10 --stage-seconds 30 --setup-grace-seconds 6 --cohort-size 100 --k6-cohort-size 20

# Teste de recuo controlado em runtime (25% -> disabled/0%)
./Projeto_2/campaigns/rollout-release/gradual/run-gradual-release.sh \
  --env staging \
  --repetition 1 \
  --gateway-url http://<host-staging> \
  --service-url http://<users-replica-1>:8080 \
  --service-url http://<users-replica-2>:8080 \
  --test-rollback
```

> **Telemetria Prometheus:** quando `--service-url` é indicado, o orquestrador passa `--prometheus-filter '^(feature_flag_|outbox_)'` ao [`collect-metrics.sh`](../../common/collect-metrics.sh) para gravar `feature_flag_evaluations_total` e `feature_flag_rollout_percentage` em `app-metrics.csv`.  
> **Nota `C1`:** Executar `n ≥ 2` (idealmente `n = 3`, usando `--repetition 1|2|3`) repetições oficiais apenas depois do protocolo [`measurement-protocol.md`](../../../docs/ODSOFT/measurement/measurement-protocol.md) estar congelado (`v1.0-frozen`). Os resultados oficiais ficam em `campaigns/rollout-release/gradual/results/<run_id>/`.
