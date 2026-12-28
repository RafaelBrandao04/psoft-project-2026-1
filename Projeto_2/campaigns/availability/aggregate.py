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


def main() -> None:
    runs = []
    for path in sorted(RESULTS.glob("*/result.json")):
        label, rep = path.parent.name.split("_", 1)[1].rsplit("_r", 1)
        runs.append((label, int(rep), path.parent.name, json.loads(path.read_text(encoding="utf-8"))))
    runs.sort(key=lambda r: (r[0], r[1]))
    out = ["# Campanha de disponibilidade: resumo gerado por `aggregate.py`", "",
           "Falhas por operação: pedidos falhados / pedidos, da injeção até o sistema estar completo e sem erros.",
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
    print(f"[avail] {len(runs)} runs in {RESULTS / 'campaign-summary.md'}")


if __name__ == "__main__":
    main()
