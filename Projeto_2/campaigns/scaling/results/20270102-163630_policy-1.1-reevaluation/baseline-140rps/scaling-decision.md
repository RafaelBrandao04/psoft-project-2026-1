# Decisão de Escalabilidade — `lms-staging_authnusers`

- **Data (UTC):** `2027-01-02T16:36:30Z`
- **Política:** `1.1` · **Protocolo:** `v1.0-frozen`
- **Ambiente:** `staging` (`min=2`, `max=4`, no máximo `2` acima do mínimo no total)
- **Seleção do serviço:** gargalo selecionado por maior CPU média (authnusers: 99.85%)
- **Ação:** **`scale_up`** (`2` → **`4`** réplicas)
- **Justificação:** scale_up acionado (regra OR): p95=25274.02 ms > 300.00 ms; cpu_avg(authnusers)=99.85% > 70.00%; error_rate=1.17% > 1.00%; dropped_iterations=213 > 0

## Métricas Observadas vs. Limiares

| Métrica | Valor Observado | Limiar `scale_up` (OR) | Limiar `scale_down` (AND) |
|---|---:|---:|---:|
| Latência p95 (`M1`) | 25274.02 ms | `> 300.0 ms` | `< 180.0 ms` |
| CPU média `authnusers` (`M5`) | 99.85% | `> 70.0%` | `< 30.0%` |
| Taxa de erro (`M3`) | 1.17% | `> 1.0%` | `<= 0.2%` |
| `dropped_iterations` (`k6`) | 213 | `> 0` | `== 0` |
| CPU média do *host* | 92.06% | `<= 75.0%` (só trava o laço automático) | — |
| Débito (`M2`, informativo) | 110.02 req/s | — | — |
| Latência p99 (`M1`, informativo) | 32457.29 ms | — | — |
| CPU p95 `authnusers` (`M5`, informativo) | 110.11% | — | — |
| RAM média `authnusers` (`M5`, informativo) | 442.95 MiB | — | — |

## Avisos

- CPU do host=92.06% > 75.00%: não impede uma subida planeada, mas as réplicas novas devem ficar prontas antes do pico.
