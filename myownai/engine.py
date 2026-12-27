from __future__ import annotations

from pathlib import Path
from typing import Sequence


class ModelNotReadyError(RuntimeError):
    pass


class LocalChatEngine:
    """Runs GGUF model inference in-process; no hosted inference API is used."""

    def __init__(self, model_path: Path, n_ctx: int = 2048, n_threads: int = 0):
        if not model_path.is_file():
            raise ModelNotReadyError(
                f"Model file not found: {model_path}. Set MYOWNAI_MODEL_PATH to a local GGUF file."
            )
        try:
            from llama_cpp import Llama
        except ImportError as exc:
            raise ModelNotReadyError(
                "llama-cpp-python is not installed. Install requirements.txt first."
            ) from exc

        kwargs = {"model_path": str(model_path), "n_ctx": n_ctx, "verbose": False}
        if n_threads > 0:
            kwargs["n_threads"] = n_threads
        try:
            self._model = Llama(**kwargs)
        except Exception as exc:
            raise ModelNotReadyError(
                f"Could not load the local model: {exc}"
            ) from exc

    def reply(
        self,
        system_prompt: str,
        messages: Sequence[dict[str, str]],
        max_tokens: int = 512,
    ) -> str:
        prompt_messages = [{"role": "system", "content": system_prompt}]
        prompt_messages.extend(
            {"role": item["role"], "content": item["content"]}
            for item in messages
            if item.get("role") in {"user", "assistant"}
        )
        result = self._model.create_chat_completion(
            messages=prompt_messages,
            max_tokens=max_tokens,
            temperature=0.7,
        )
        text = result["choices"][0]["message"].get("content", "")
        answer = text.strip() if isinstance(text, str) else ""
        if not answer:
            raise RuntimeError("The local model returned an empty response.")
        return answer
