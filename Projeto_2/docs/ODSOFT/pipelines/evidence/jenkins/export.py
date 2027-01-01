#!/usr/bin/env python3
"""Exports the Jenkins builds cited as evidence to this folder, without secrets.

Usage: python export.py <JENKINS_HOME>/jobs

Each build gets a folder <job>-<n>/ with console.txt and the archived files that matter. console.txt is the console log
without the output of the application under test (Spring and Pact logs, stack traces); each cut says how many lines it took.
Nothing is written when a token, a private key or a JWT is left in any file.
"""
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path

CD = ["promotion.md", "validation-reports/*.json"]
CANARY = ["canary.log", "events.csv", "canary-steps.csv", "validation-*.log", "k6-summary.json"]
BETA = ["beta.log", "events.csv", "stages.csv", "criteria.csv", "audience-check.csv", "summary.md", "k6-summary.json"]
# (job, build, criteria, what it shows, archived files)
BUILDS = [
    ("lms-books-ci", 12, "1.1, 1.2, 1.3, 1.5, 2.2", "Todas as etapas passam e a imagem é publicada", ["image/image.properties"]),
    ("lms-books-ci", 13, "1.2", "Teste unitário a falhar: 1 em 198", []),
    ("lms-books-ci", 14, "1.3", "Mutação abaixo do limiar: 76 % para 90 %", ["target/pit-reports/index.html", "target/pit-reports/mutations.xml"]),
    ("lms-books-ci", 15, "1.1", "Análise estática com 10 ocorrências", ["target/spotbugs.html"]),
    ("lms-books-ci", 18, "1.5, 2.2", "Imagem promovida pelo `lms-books-cd` #1", ["image/image.properties"]),
    ("lms-authnusers-ci", 12, "1.5, 2.2", "Imagem promovida pelo `lms-authnusers-cd` #1", ["image/image.properties"]),
    ("lms-environments", 2, "2.1", "Produção criada a partir do código e verificada", ["Projeto_2/infra/environments/verify-production.txt"]),
    ("lms-environments", 3, "2.1, 3.1", "`lms-lendings` atualizado em produção antes do consumidor", ["Projeto_2/infra/environments/verify-production.txt"]),
    ("lms-books-cd", 1, "3.1, 3.6", "Serviço A em produção sem intervenção", CD),
    ("lms-books-cd", 2, "3.1, 3.6", "Falha induzida em *Staging*; a reposição também falhou (defeito corrigido)", CD),
    ("lms-books-cd", 3, "3.1, 3.6", "Do push à produção sem intervenção", CD),
    ("lms-books-cd", 5, "3.1, 3.6", "*Smoke test* a falhar em *Staging*: versão anterior reposta, produção saltada", CD),
    ("lms-books-cd", 6, "1.4, 3.1", "Versão recusada pelos contratos", CD),
    ("lms-books-cd", 8, "1.4, 3.1, 3.6", "A mesma versão aceite depois de atualizar o fornecedor", CD),
    ("lms-authnusers-cd", 1, "3.2, 3.6", "Serviço B em produção depois da aprovação", CD),
    ("lms-authnusers-cd", 2, "3.2", "Rejeitado", CD),
    ("lms-authnusers-cd", 3, "3.2", "Prazo expirado", CD),
    ("lms-authnusers-cd", 4, "3.2, 3.6", "Aprovado, a partir de um push", CD),
    ("lms-authnusers-cd", 5, "3.2, 3.6", "Aprovado, versão atual em produção", CD),
    ("lms-books-canary", 1, "3.8", "Promovida", CANARY),
    ("lms-books-canary", 2, "3.8, 4.2", "Revogada a 10 %", CANARY),
    ("lms-books-canary", 3, "3.8, 4.2", "Revogada a 10 %, *build* `UNSTABLE`", CANARY),
    ("lms-books-canary", 4, "3.8", "Promovida", CANARY),
    ("lms-books-beta", 4, "4.4", "Chega a todos", BETA),
    ("lms-books-beta", 5, "4.4", "Retida em `BETA` por falta de uso", BETA),
]
SECRET = re.compile(r"eyJ[\w-]{10,}\.[\w-]{10,}|gh[pousr]_\w{20,}|github_pat_\w+|BEGIN [A-Z ]*PRIVATE KEY|Bearer [\w.-]{20,}")
HIDDEN = re.compile(r"\x1b\[8m.*?\x1b\[0m|\x1b\[[0-9;]*[A-Za-z]|\r")
APP = re.compile(r"\d{4}-\d\d-\d\dT[\d:.]+\S*\s+(TRACE|DEBUG|INFO|WARN|ERROR) |\d\d:\d\d:\d\d\.\d+ \[|\s+at [\w.$/@<>-]+\(|\s+\.\.\. \d+ |"
                 r"\s*(Caused by|Suppressed): |[\w.]+(Exception|Error)(:|$)")
REPORT, PIPELINE = re.compile(r"=+$"), re.compile(r"\[(INFO|WARNING|ERROR|Pipeline)\]|>>> |\d{4}-\d\d-\d\dT")


def console(raw: str) -> str:
    out, cut, report = [], 0, False
    lines = HIDDEN.sub("", raw).split("\n")
    for i, line in enumerate(lines):
        if REPORT.match(line) and i + 1 < len(lines) and lines[i + 1].startswith("CONDITIONS EVALUATION REPORT"):
            report = True                                    # Spring Boot's report, up to the next line of the pipeline
        elif report and PIPELINE.match(line):
            report = False
        if report or APP.match(line):
            cut += 1
        elif line.strip():
            if cut:
                out.append(f"[... {cut} lines of application output omitted ...]")
            out.append(line.rstrip())
            cut = 0
    return "\n".join(out) + "\n"


def main() -> None:
    jobs, here = Path(sys.argv[1]), Path(__file__).resolve().parent
    files, rows = {}, []
    for job, number, criteria, shows, patterns in BUILDS:
        build, name = jobs / job / "builds" / str(number), f"{job}-{number}"
        log = (build / "log").read_text(encoding="utf-8", errors="replace")
        files[f"{name}/console.txt"] = console(log)
        archive = build / "archive"
        if job in ("lms-books-canary", "lms-books-beta"):    # the first builds also archived the runs of other builds
            archive = max((archive / "Projeto_2/campaigns/rollout-release" / job.split("-")[-1] / "results").iterdir())
        for path in sorted(p for pattern in patterns for p in archive.glob(pattern)):
            text = path.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")
            if path.name == "k6-summary.json":
                summary = json.loads(text)
                summary.pop("setup_data", None)              # the JWT of the test users
                text = json.dumps(summary, indent=2) + "\n"
            # *.log is ignored by Git
            files[f"{name}/{path.name.replace('.log', '.txt')}"] = text
        root = ET.fromstring(re.sub(r"^<\?xml[^>]*\?>", "", (build / "build.xml").read_text(encoding="utf-8", errors="replace")))
        started = datetime.fromtimestamp(int(root.findtext("startTime") or 0) / 1000, timezone.utc)
        revision = re.search(r"Checking out Revision ([0-9a-f]{7})", log)
        rows.append(f"| [`{job}` #{number}]({name}/) | {criteria} | `{root.findtext('result')}` | {started:%Y-%m-%d %H:%M} | "
                    f"{int(root.findtext('duration') or 0) / 60000:.0f} min | `{revision.group(1) if revision else '-'}` | {shows} |")
    leaks = sorted(name for name, text in files.items() if SECRET.search(text))
    if leaks:
        sys.exit("ERROR: possible secrets, nothing written: " + ", ".join(leaks))
    for name in {name.split("/")[0] for name in files}:
        shutil.rmtree(here / name, ignore_errors=True)
    for name, text in files.items():
        (here / name).parent.mkdir(parents=True, exist_ok=True)
        (here / name).write_text(text, encoding="utf-8", newline="\n")
    readme = here / "README.md"
    head = readme.read_text(encoding="utf-8").split("<!-- builds -->")[0]
    readme.write_text(head + "<!-- builds -->\n| *Build* | Critérios | Resultado | Início (UTC) | Duração | *Commit* | O que mostra |\n"
                      "|---|---|---|---|---:|---|---|\n" + "\n".join(rows) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(rows)} builds, {len(files)} files, {sum(len(t.encode()) for t in files.values()) // 1024} KB")


if __name__ == "__main__":
    main()
