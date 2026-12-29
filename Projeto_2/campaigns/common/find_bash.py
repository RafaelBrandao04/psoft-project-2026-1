"""Localiza o Bash para os auto-testes das campanhas."""

from __future__ import annotations

import os
import shutil
from pathlib import Path


def find_bash() -> str:
    """No Windows, "bash" pode ser o do WSL, que não abre caminhos C:\\...: usa o do Git (ou GIT_BASH, como no Jenkins)."""
    if os.name != "nt":
        return "bash"
    candidates = [Path(os.environ["GIT_BASH"])] if os.environ.get("GIT_BASH") else []
    git = shutil.which("git")
    if git:
        candidates += [parent / "bin" / "bash.exe" for parent in list(Path(git).parents)[1:3]]
    candidates.append(Path(os.environ.get("ProgramFiles", r"C:\Program Files")) / "Git" / "bin" / "bash.exe")
    return next((str(path) for path in candidates if path.is_file()), "bash")
