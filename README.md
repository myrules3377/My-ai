# MY OWN AI — Part 1: Private Chat Core

A local-first conversational AI foundation. It does **not** call OpenAI, Gemini, or any hosted AI API. Model inference happens on the machine running this project through `llama-cpp-python`.

## What Part 1 includes
- Local GGUF model loading (no remote inference).
- Interactive terminal chat.
- SQLite conversation and message history.
- Configurable assistant instructions and model path.
- Recent conversation context.
- Automated tests and GitHub Actions checks.

## Requirements
- Python 3.10+
- A compatible GGUF language model file stored on your device.
- Enough RAM for the model you choose.

> The repository does not include model weights. Model files can be large and have their own licenses. Download a GGUF model from its official publisher, review its license, and keep the file on your own device.

## Quick start

```bash
python -m venv .venv
# Windows: .venv\Scripts\activate
# Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
```

Set the model path before starting:

```bash
# Linux/macOS
export MYOWNAI_MODEL_PATH="/absolute/path/to/model.gguf"
python -m myownai

# Windows PowerShell
$env:MYOWNAI_MODEL_PATH="C:\models\model.gguf"
python -m myownai
```

Optional settings:
- `MYOWNAI_DB_PATH`: SQLite database path (default: `data/myownai.db`).
- `MYOWNAI_SYSTEM_PROMPT`: your assistant's behavior instructions.
- `MYOWNAI_CONTEXT_MESSAGES`: number of recent messages to include (default: 12).
- `MYOWNAI_N_CTX`: model context window (default: 2048).
- `MYOWNAI_THREADS`: CPU threads used by llama.cpp (default: automatic).

## Commands inside chat
- `/new`: start a new conversation.
- `/history`: list saved conversations.
- `/switch ID`: continue a saved conversation.
- `/exit`: exit safely.

## Privacy notes
- Prompts and replies are stored in a local SQLite database.
- The application does not transmit chat content over the network.
- Keep your model file and database on a device you control.
- This is a development foundation, not a security-certified product. Device security, backups, and file permissions still matter.

## Tests

```bash
pip install -r requirements-dev.txt
python -m pytest
```

Part 1 is not considered complete until a real local model has been loaded and tested on the target device.