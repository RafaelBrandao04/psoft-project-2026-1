# Campanha Blue/Green Deployment — `lms-authnusers` (`ISSUE-19` / `#48`)

**Autor:** Daniel Silva (`1231046`) · **Critérios:** `ODSOFT 3.8` (Individual) + evidência complementar `ODSOFT 4.1` · **Campanha:** `C-ROLLOUT-REL` de [`measurement-protocol.md`](../../../docs/ODSOFT/measurement/measurement-protocol.md).

## Pré-requisitos

- Docker (Swarm é inicializado automaticamente se não estiver ativo) e Bash (Linux ou Git Bash no Windows);
- Python 3.8+ (usado pela suite de validação `#46` e por `campaigns/common/summarize-run.py`);
- `k6` `0.54.0`, a versão de todas as campanhas: em Windows, ou se o do *host* for outra versão, corre pela imagem `grafana/k6:0.54.0`.

## Preparar duas versões locais da imagem (`V1` e `V2`)

A partir de `Projeto_2/`:

```bash
# Construir a imagem base (V1) e etiquetar uma candidata (V2) para ensaios locais
(cd services/lms-authnusers && ./mvnw -B -q package -DskipTests && docker build -t lms-authnusers:v1 .)
docker tag lms-authnusers:v1 lms-authnusers:v2
```

*(Em CI/CD ou contra o GHCR, passar diretamente as imagens versionadas por digest: `STABLE_IMAGE=ghcr.io/rafaelbrandao04/lms-authnusers:<tag1>@sha256:...` e `<candidate-image>=ghcr.io/rafaelbrandao04/lms-authnusers:<tag2>@sha256:...` com `RESOLVE_IMAGE=always`.)*

## Executar os cenários medidos

A partir de `Projeto_2/`:

```bash
# 1. Promoção Blue -> Green sem interrupção (n >= 2 repetições)
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh success lms-authnusers:v2 1
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh success lms-authnusers:v2 2

# 2. Falha funcional induzida rejeitada em modo dark (0 impacto para utilizadores)
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh dark-validation-failure lms-authnusers:v2 1

# 3. Candidata que não arranca (abortada antes da comutação, 0 impacto)
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh not-ready lms-authnusers:v2 1

# 4. Falha controlada pós-switch -> switch-back imediato para a cor anterior quente (n >= 2 repetições)
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh post-switch-rollback lms-authnusers:v2 1
STABLE_IMAGE=lms-authnusers:v1 ./campaigns/rollout-release/blue-green/run-blue-green.sh post-switch-rollback lms-authnusers:v2 2

# Limpar o stack no fim
./infra/rollout/blue-green/stack-up.sh down
```

## Execução com servidor Docker remoto (`ISSUE-16` / `#45`)

Os scripts respeitam `DOCKER_HOST` / `docker context` e escrevem `routes.yml` / `active-slot.yml` diretamente dentro do contentor Traefik (`rename` atómico, sem *bind mounts* locais), podendo correr sobre o túnel de [`infra/environments/remote.sh`](../../../infra/environments/remote.sh).

## Auto-testes locais (sem Docker)

```bash
python3 -m unittest discover -s Projeto_2/campaigns/rollout-release/blue-green -p 'test_*.py' -v
python3 -m unittest discover -s Projeto_2/ci/validation -p 'test_*.py' -v
```
