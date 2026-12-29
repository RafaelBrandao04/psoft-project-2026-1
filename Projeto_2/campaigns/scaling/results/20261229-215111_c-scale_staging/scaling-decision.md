# Decisão de Escalabilidade — `lms-staging_authnusers`

- **Data (UTC):** `2026-12-29T21:54:39Z`
- **Política:** `0.1-provisional` · **Protocolo:** `v0.11-pre-freeze`
- **Ambiente:** `staging` (`min=2`, `max=4`)
- **Seleção do serviço:** gargalo selecionado por maior CPU média (authnusers: 30.93%)
- **Ação:** **`hold`** (`2` → **`2`** réplicas)
- **Justificação:** hold: métricas dentro da banda morta de histerese

## Métricas Observadas vs. Limiares

| Métrica | Valor Observado | Limiar `scale_up` (OR) | Limiar `scale_down` (AND) |
|---|---:|---:|---:|
| Latência p95 (`M1`) | 112.68 ms | `> 300.0 ms` | `< 180.0 ms` |
| CPU média `authnusers` (`M5`) | 30.93% | `> 70.0%` | `< 30.0%` |
| Taxa de erro (`M3`) | 0.00% | `> 1.0%` | `<= 0.2%` |
| `dropped_iterations` (`k6`) | 0 | `> 0` | `== 0` |
| Débito (`M2`, informativo) | 59.87 req/s | — | — |
| Latência p99 (`M1`, informativo) | 180.31 ms | — | — |
| CPU p95 `authnusers` (`M5`, informativo) | 45.84% | — | — |
| RAM média `authnusers` (`M5`, informativo) | 337.47 MiB | — | — |
