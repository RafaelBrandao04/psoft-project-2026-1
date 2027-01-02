# Decisão de Escalabilidade — `lms-staging_authnusers`

- **Data (UTC):** `2027-01-02T16:36:30Z`
- **Política:** `1.1` · **Protocolo:** `v1.0-frozen`
- **Ambiente:** `staging` (`min=2`, `max=4`, no máximo `2` acima do mínimo no total)
- **Seleção do serviço:** gargalo selecionado por maior CPU média (authnusers: 32.46%)
- **Ação:** **`hold`** (`2` → **`2`** réplicas)
- **Justificação:** hold: métricas dentro da banda morta de histerese

## Métricas Observadas vs. Limiares

| Métrica | Valor Observado | Limiar `scale_up` (OR) | Limiar `scale_down` (AND) |
|---|---:|---:|---:|
| Latência p95 (`M1`) | 116.95 ms | `> 300.0 ms` | `< 180.0 ms` |
| CPU média `authnusers` (`M5`) | 32.46% | `> 70.0%` | `< 30.0%` |
| Taxa de erro (`M3`) | 0.00% | `> 1.0%` | `<= 0.2%` |
| `dropped_iterations` (`k6`) | 0 | `> 0` | `== 0` |
| CPU média do *host* | n/a | `<= 75.0%` (só trava o laço automático) | — |
| Débito (`M2`, informativo) | 59.92 req/s | — | — |
| Latência p99 (`M1`, informativo) | 189.01 ms | — | — |
| CPU p95 `authnusers` (`M5`, informativo) | 49.39% | — | — |
| RAM média `authnusers` (`M5`, informativo) | 333.67 MiB | — | — |
