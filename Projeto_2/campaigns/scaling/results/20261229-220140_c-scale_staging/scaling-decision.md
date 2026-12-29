# Decisão de Escalabilidade — `lms-staging_authnusers`

- **Data (UTC):** `2026-12-29T22:05:10Z`
- **Política:** `0.1-provisional` · **Protocolo:** `v0.11-pre-freeze`
- **Ambiente:** `staging` (`min=2`, `max=4`)
- **Seleção do serviço:** gargalo selecionado por maior CPU média (authnusers: 88.67%)
- **Ação:** **`scale_up`** (`2` → **`4`** réplicas)
- **Justificação:** scale_up acionado (regra OR): p95=333.18 ms > 300.00 ms; cpu_avg(authnusers)=88.67% > 70.00%; dropped_iterations=1 > 0

## Métricas Observadas vs. Limiares

| Métrica | Valor Observado | Limiar `scale_up` (OR) | Limiar `scale_down` (AND) |
|---|---:|---:|---:|
| Latência p95 (`M1`) | 333.18 ms | `> 300.0 ms` | `< 180.0 ms` |
| CPU média `authnusers` (`M5`) | 88.67% | `> 70.0%` | `< 30.0%` |
| Taxa de erro (`M3`) | 0.00% | `> 1.0%` | `<= 0.2%` |
| `dropped_iterations` (`k6`) | 1 | `> 0` | `== 0` |
| Débito (`M2`, informativo) | 137.42 req/s | — | — |
| Latência p99 (`M1`, informativo) | 1545.69 ms | — | — |
| CPU p95 `authnusers` (`M5`, informativo) | 105.56% | — | — |
| RAM média `authnusers` (`M5`, informativo) | 378.39 MiB | — | — |
