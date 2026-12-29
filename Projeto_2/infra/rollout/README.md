# Estratégias de Rollout (`ODSOFT 3.8`)

Os scripts na raiz desta pasta (`runBlueDarkDeployment.sh`, `runGreenDarkDeployment.sh`, `switchBlueGreen.sh`, `activateService.sh`, `rolloutCanary.sh`, `setWeights.sh`, `100requests.sh`, `Modes+Transitions.puml`, etc.) fazem parte do **ponto de partida fornecido pelos docentes** (demonstração didática sobre `/actuator/info` com 1 PostgreSQL por réplica e troca de labels sequencial) e mantêm-se inalterados apenas como referência histórica.

As implementações reais, reprodutíveis e validadas pelo grupo vivem em subpastas dedicadas:

| Pasta | Estratégia | Serviço-alvo | Responsável (Issue) | Documentação |
|---|---|---|---|---|
| [`blue-green/`](blue-green/) | **Blue/Green Deployment** (troca atómica no Traefik + validação *dark* `#46` + *warm standby* / *switch-back*) | `lms-authnusers` | Daniel Silva (`ISSUE-19` / `#48`) | [blue-green-rollout.md](../../docs/ODSOFT/rollout-release/blue-green-rollout.md) |
| [`canary/`](canary/) | **Canary Rollout** + revogação automática (`ODSOFT 4.2`) | `lms-books` | Rafael Brandão (`ISSUE-20` / `#49`) | [canary-rollout.md](../../docs/ODSOFT/rollout-release/canary-rollout.md) |
