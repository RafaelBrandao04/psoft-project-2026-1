#!/usr/bin/env python3
"""Regista a CPU total do host (ISSUE-26 / #55): num só nó, o k6 e todas as réplicas disputam os mesmos núcleos, e sem
esta série não se distingue "a réplica nova não ajudou" de "já não havia CPU para lhe dar".

Uso: host_cpu.py <saida.csv> <stop-file> [intervalo_s]
"""

from __future__ import annotations

import csv
import os
import sys
import time
from datetime import datetime, timezone
from pathlib import Path


def cpu_times() -> tuple[float, float]:
    """(tempo parado, tempo total) acumulados desde o arranque da máquina."""
    if os.name == "nt":
        import ctypes

        idle, kernel, user = ctypes.c_ulonglong(), ctypes.c_ulonglong(), ctypes.c_ulonglong()
        ctypes.windll.kernel32.GetSystemTimes(ctypes.byref(idle), ctypes.byref(kernel), ctypes.byref(user))
        return float(idle.value), float(kernel.value + user.value)  # o tempo de kernel já inclui o parado
    fields = [float(v) for v in Path("/proc/stat").read_text(encoding="ascii").splitlines()[0].split()[1:9]]
    return fields[3] + fields[4], sum(fields)


def main() -> int:
    if len(sys.argv) < 3:
        print(__doc__, file=sys.stderr)
        return 2
    out, stop_file = Path(sys.argv[1]), Path(sys.argv[2])
    interval = float(sys.argv[3]) if len(sys.argv) > 3 else 2.0
    previous = cpu_times()
    with out.open("w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["timestamp_utc", "host_cpu_pct"])
        while not stop_file.exists():
            time.sleep(interval)
            current = cpu_times()
            total = current[1] - previous[1]
            if total > 0:
                now = datetime.now(timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z")
                writer.writerow([now, f"{100.0 * (1 - (current[0] - previous[0]) / total):.1f}"])
                fh.flush()
            previous = current
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
