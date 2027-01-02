# Campanha Blue/Green Deployment — `lms-authnusers` (`ISSUE-19` / `#48`)

**Autor:** Daniel Silva (`1231046`) · **Critérios:** `ODSOFT 3.8` (Individual) + evidência complementar `ODSOFT 4.1` · **Campanha:** `C-ROLLOUT-REL` de [`measurement-protocol.md`](../../../docs/ODSOFT/measurement/measurement-protocol.md).

## Pré-requisitos

- Docker (Swarm é inicializado automaticamente se não estiver ativo) e Bash (Linux ou Git Bash no Windows);
- acesso ao pacote do GHCR, que é privado: `docker login ghcr.io` com um *token* `read:packages`. Sem acesso, constrói-se a estável a partir do *commit* `5a4deb8`;
- Python 3.8+ (usado pela suite de validação `#46` e por `campaigns/common/summarize-run.py`);
- `k6` `0.54.0`, a versão fixada no protocolo: em Windows, ou se o do *host* for outra versão, corre pela imagem `grafana/k6:0.54.0`.

## Preparar duas versões diferentes do serviço

A partir de `Projeto_2/`:

```bash
# Estável: uma imagem já publicada no GHCR
export STABLE_IMAGE=ghcr.io/daniel41silva05/lms-authnusers:0.0.1-SNAPSHOT-5a4deb8
docker pull "$STABLE_IMAGE"
# Candidata: o código atual
CANDIDATE=lms-authnusers:local
(cd services/lms-authnusers && ./mvnw -B -q package -DskipTests && docker build -t "$CANDIDATE" .)
```

Duas etiquetas da mesma imagem só provam o mecanismo de troca, não a passagem entre versões.

*(Em CI/CD, passar as duas imagens versionadas por digest, `<imagem>:<tag>@sha256:...`, já descarregadas no nó Docker mantendo `RESOLVE_IMAGE=never`; só usar `RESOLVE_IMAGE=always` em pacotes públicos ou quando os comandos Swarm passam `--with-registry-auth`.)*

## Executar os cenários medidos

A partir de `Projeto_2/`, sem outros *stacks* ligados e com o Git sem alterações por gravar. Cada execução demora cerca de 4 min; a campanha oficial tem 3 repetições de cada cenário:

```bash
for rep in 1 2 3; do
  # success: promoção Blue -> Green sem interrupção
  # dark-validation-failure: falha funcional induzida, rejeitada em modo dark (0 impacto para utilizadores)
  # not-ready: candidata que não arranca, abortada antes da comutação
  # post-switch-rollback: falha controlada depois da troca -> regresso imediato à cor anterior quente
  for cenario in success dark-validation-failure not-ready post-switch-rollback; do
    ./campaigns/rollout-release/blue-green/run-blue-green.sh "$cenario" "$CANDIDATE" "$rep"
  done
done

# Limpar o stack no fim
./infra/rollout/blue-green/stack-up.sh down
```

O *script* termina com `0` quando o cenário deu o resultado esperado. Resultados oficiais e análise: [`blue-green-rollout.md`, secção 5.3](../../../docs/ODSOFT/rollout-release/blue-green-rollout.md#53-campanha-oficial-v10-frozen).

## Execução com servidor Docker remoto (`ISSUE-16` / `#45`)

Os scripts respeitam `DOCKER_HOST` / `docker context` e escrevem `routes.yml` / `active-slot.yml` diretamente dentro do contentor Traefik (`rename` atómico, sem *bind mounts* locais), podendo correr sobre o túnel de [`infra/environments/remote.sh`](../../../infra/environments/remote.sh).

## Auto-testes locais (sem Docker)

```bash
python3 -m unittest discover -s Projeto_2/campaigns/rollout-release/blue-green -p 'test_*.py' -v
python3 -m unittest discover -s Projeto_2/ci/validation -p 'test_*.py' -v
```
