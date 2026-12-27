from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Settings:
    model_path: Path | None
    database_path: Path
    system_prompt: str
    context_messages: int
    n_ctx: int
    n_threads: int


def load_settings() -> Settings:
    model_value = os.getenv("MYOWNAI_MODEL_PATH", "").strip()
    db_value = os.getenv("MYOWNAI_DB_PATH", "data/myownai.db").strip()
    prompt = os.getenv(
        "MYOWNAI_SYSTEM_PROMPT",
        "You are MY OWN AI, a helpful, honest, privacy-conscious personal assistant. "
        "Explain difficult ideas in simple steps. Never claim certainty when unsure.",
    )
    context_messages = max(2, int(os.getenv("MYOWNAI_CONTEXT_MESSAGES", "12")))
    n_ctx = max(512, int(os.getenv("MYOWNAI_N_CTX", "2048")))
    n_threads = max(0, int(os.getenv("MYOWNAI_THREADS", "0")))

    return Settings(
        model_path=Path(model_value).expanduser() if model_value else None,
        database_path=Path(db_value).expanduser(),
        system_prompt=prompt,
        context_messages=context_messages,
        n_ctx=n_ctx,
        n_threads=n_threads,
    )
