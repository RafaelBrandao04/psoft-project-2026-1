#!/usr/bin/env python3
"""Tables of the availability campaign from the result.json of every run, in results/campaign-summary.md."""
import csv
import json
from datetime import datetime
from pathlib import Path

RESULTS = Path(__file__).resolve().parent / "results"
OPERATIONS = ("catalog_read", "book_create", "readers_read", "login")


def when(utc: str) -> float:
    return datetime.fromisoformat(utc.replace("Z", "+00:00")).timestamp()


def lms_books_image(folder: str) -> str:
    """Tag of the lms-books image the run started with."""
    meta = json.loads((RESULTS / folder / "run-meta.json").read_text(encoding="utf-8"))
    tags = {c["image"].rsplit(":", 1)[-1] for c in meta["targets"]["containers"] if "/lms-books" in c["image"] or c["image"].startswith("lms-books")}
    return ", ".join(sorted(tags))


def failures(r: dict, operation: str) -> str:
    o = r["operations_during"][operation]
    return f"{o['failed']} / {o['requests']}" + (f" (dos quais {o['wrong_404']} `4xx`)" if o["wrong_404"] else "")


def official_tables(runs: list) -> list[str]:
    """The runs of run-official.sh: a copy of the Staging, the frozen protocol and the four services."""
    out = ["## Execuções oficiais (protocolo `v1.0-frozen`, cópia do Staging, com o `lms-lendings`)", "",
           "| Execução | Janela (s) | Erro total (%) | Leituras do catálogo | Criação de livros | Leitores | Login | Empréstimos | "
           "Instantes desde a injeção (s) | Escritas confirmadas (livros · empréstimos) / perdidas | Critérios |",
           "|---|---:|---:|---:|---:|---:|---:|---:|---|---:|---:|"]
    for label, rep, folder, r in runs:
        if "operations_during" not in r:
            continue
        d, m = r["data"], r["measures"]
        lost = d["confirmed_missing_in_postgres"] + d["confirmed_missing_in_read_model"] + d["confirmed_lendings_lost"]
        out.append(f"| [`{label.removeprefix('staging-')}_r{rep}`]({folder}/summary.md) | {m['window_s']} | {m['error_pct']} | "
                   + " | ".join(failures(r, o) for o in (*OPERATIONS, "lending_write"))
                   + " | " + ", ".join(f"`{k}` {v}" for k, v in m["since_injection_s"].items())
                   + f" | {d['writes_confirmed']} · {d['lendings_confirmed']} / {lost} | {r['criteria_met']} |")
    unmet = []
    for label, rep, folder, r in runs:
        if (RESULTS / folder / "criteria.csv").exists():
            with (RESULTS / folder / "criteria.csv").open(encoding="utf-8", newline="") as fh:
                unmet += [f"| `{label.removeprefix('staging-')}_r{rep}` | {c['criterion']} | {c['value']} | {c['limit']} |"
                          for c in csv.DictReader(fh) if c["met"] == "no"]
    out += ["", "**Critérios não cumpridos**", "", "| Execução | Critério | Medido | Limite |", "|---|---|---|---|", *unmet, ""]
    return out


def notification_table(runs: list) -> list[str]:
    out = ["", "## Um canal de notificação em baixo (`QA-AVAIL-03`)", "",
           "| Execução | Empréstimos e devoluções falhados | SMS e *webhook* entregues nas falhas | p95 do atraso do *webhook*: normal · "
           "recusa · sem resposta (s) | Critérios |", "|---|---:|---:|---:|---:|"]
    for label, rep, folder, r in runs:
        phases = r["phases"]
        faults = [phases[p] for p in ("smtp_refuses", "smtp_hangs")]
        out.append(f"| [`{label}_r{rep}`]({folder}/summary.md) | {sum(p['failed'] for p in phases.values())} / "
                   f"{sum(p['requests'] for p in phases.values())} | "
                   f"{sum(p['channels'][c]['delivered'] for p in faults for c in ('sms', 'webhook'))} / {2 * sum(p['events'] for p in faults)} | "
                   + " · ".join(str(phases[p]["channels"]["webhook"]["p95_s"]) for p in ("normal", "smtp_refuses", "smtp_hangs"))
                   + f" | {sum(r['criteria'].values())}/{len(r['criteria'])} |")
    return out


def main() -> None:
    runs = []
    for path in sorted(RESULTS.glob("*/result.json")):
        label, rep = path.parent.name.split("_", 1)[1].rsplit("_r", 1)
        runs.append((label, int(rep), path.parent.name, json.loads(path.read_text(encoding="utf-8"))))
    runs.sort(key=lambda r: (r[0], r[1]))
    everything = runs
    official = [r for r in runs if r[0].startswith("staging-")]
    runs = [r for r in runs if r not in official and "phases" not in r[3]]
    out = ["# Campanha de disponibilidade: resumo gerado por `aggregate.py`", "",
           "Falhas por operação: pedidos falhados / pedidos, da injeção até o sistema estar completo e sem erros.", "",
           *(official_tables(official) if official else []),
           "## Execuções preliminares (`stack.yml` da campanha, sem o `lms-lendings`)", "",
           "O sufixo `before` indica a configuração anterior à campanha e `before-<alteração>` uma versão intermédia.", "",
           "| Execução | Imagem do `lms-books` | Janela (s) | Erro total (%) | Leituras do catálogo | Criação de livros | Leitores | Login | "
           "Instantes desde a injeção (s) | Escritas confirmadas / perdidas | Critérios |",
           "|---|---|---:|---:|---:|---:|---:|---:|---|---:|---:|"]
    for label, rep, folder, r in runs:
        if "windows" in r:
            continue
        ops = [f"{r['operations_during'][o]['failed']} / {r['operations_during'][o]['requests']}"
               + (f" (dos quais {r['operations_during'][o]['wrong_404']} `404`)" if r['operations_during'][o]['wrong_404'] else "")
               for o in OPERATIONS]
        instants = ", ".join(f"`{k}` {v}" for k, v in r["measures"]["since_injection_s"].items())
        d = r["data"]
        lost = d["confirmed_missing_in_postgres"] + d["confirmed_missing_in_read_model"]
        out.append(f"| [`{label}_r{rep}`]({folder}/summary.md) | `{lms_books_image(folder)}` | {r['measures']['window_s']} | {r['measures']['error_pct']} | "
                   + " | ".join(ops) + f" | {instants} | {d['writes_confirmed']} / {lost} | {r['criteria_met']} |")
    mongo = [r for r in runs if r[3]["scenario"] in ("mongo-down", "mongo-empty")]
    if mongo:
        out += ["", "## Recuperação depois de o MongoDB voltar", "",
                "`—`: medida acrescentada depois dessa execução.", "",
                "| Execução | Leituras sem erros (s) | Modelo de leitura completo (s) | Outbox escoada (s) | Livros | "
                "Eventos publicados na janela | Maior espera na Outbox (s) |",
                "|---|---:|---:|---:|---:|---:|---:|"]
        for label, rep, folder, r in mongo:
            m, o = r["measures"], r.get("outbox_during") or {}
            cells = [m.get("reads_ok_after_mongo_s"), m.get("read_model_rebuilt_after_mongo_s"), m.get("outbox_drained_after_mongo_s"),
                     m.get("books_rebuilt", r["data"].get("books_in_postgres")), o.get("events"), o.get("max_delay_s")]
            out.append(f"| [`{label}_r{rep}`]({folder}/summary.md) | " + " | ".join("—" if c is None else str(c) for c in cells) + " |")
    notifications = [r for r in everything if "phases" in r[3]]
    if notifications:
        out += notification_table(notifications)
    dual = [r for r in runs if "windows" in r[3]]
    if dual:
        out += ["", "## `lms-books` fornecido (*dual write*, sem Outbox) com o RabbitMQ em baixo", "",
                "| Execução | Broker em baixo (s) | Escritas enviadas durante a queda | Confirmadas antes de o broker voltar | "
                "Confirmadas só depois | Falhadas | Falhadas mas gravadas | Confirmadas em falta na 2.ª instância | Escrita mais lenta (s) |",
                "|---|---:|---:|---:|---:|---:|---:|---:|---:|"]
        for label, rep, folder, r in dual:
            w = r["windows"]["during"]
            with (RESULTS / folder / "events.csv").open(encoding="utf-8") as fh:
                back = next(when(e["timestamp_utc"]) for e in csv.DictReader(fh) if e["event"] == "dependency_back")
            with (RESULTS / folder / "writes.csv").open(encoding="utf-8") as fh:
                early = sum(when(x["sent"]) + float(x["ms"]) / 1000 < back for x in csv.DictReader(fh)
                            if x["window"] == "during" and x["status"].startswith("2"))
            out.append(f"| [`{label}_r{rep}`]({folder}/result.json) | {r['broker_down_s']} | {w['writes']} | {early} | "
                       f"{w['confirmed'] - early} | {w['writes'] - w['confirmed']} | {w['failed_but_committed']} | "
                       f"{w['confirmed_missing_in_books_2']} | {w['max_ms'] / 1000:.1f} |")
    (RESULTS / "campaign-summary.md").write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
    print(f"[avail] {len(everything)} runs in {RESULTS / 'campaign-summary.md'}")


if __name__ == "__main__":
    main()
