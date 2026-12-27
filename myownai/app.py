from __future__ import annotations

import sys

from .config import load_settings
from .engine import LocalChatEngine, ModelNotReadyError
from .storage import ChatStorage


def _print_help() -> None:
    print(
        "\nCommands:\n"
        "  /new       Start a new conversation\n"
        "  /history   Show saved conversations\n"
        "  /switch N  Continue conversation N\n"
        "  /help      Show commands\n"
        "  /exit      Exit\n"
    )


def run() -> int:
    settings = load_settings()
    if settings.model_path is None:
        print(
            "MY OWN AI — Part 1 setup\n\n"
            "No model is configured yet. This project uses local GGUF models and "
            "does not call external AI APIs.\n\n"
            "1. Obtain a GGUF model from its official publisher and review its license.\n"
            "2. Store it on your own device.\n"
            "3. Set MYOWNAI_MODEL_PATH to that file's full path.\n"
            "4. Run python -m myownai again.\n"
        )
        return 2

    try:
        engine = LocalChatEngine(
            settings.model_path, settings.n_ctx, settings.n_threads
        )
    except ModelNotReadyError as exc:
        print(f"Model setup error: {exc}", file=sys.stderr)
        return 2

    storage = ChatStorage(settings.database_path)
    conversation_id = storage.create_conversation()
    print("MY OWN AI — Private Local Chat")
    print("All model inference is local. Type /help for commands.\n")

    while True:
        try:
            user_text = input("You: ").strip()
        except (EOFError, KeyboardInterrupt):
            print("\nGoodbye.")
            return 0

        if not user_text:
            continue
        if user_text == "/exit":
            print("Goodbye.")
            return 0
        if user_text == "/help":
            _print_help()
            continue
        if user_text == "/new":
            conversation_id = storage.create_conversation()
            print(f"Started conversation #{conversation_id}.")
            continue
        if user_text == "/history":
            for item in storage.list_conversations():
                print(f"#{item['id']} — {item['title']} — {item['updated_at']}")
            continue
        if user_text.startswith("/switch "):
            try:
                selected_id = int(user_text.split(maxsplit=1)[1])
            except (ValueError, IndexError):
                print("Usage: /switch CONVERSATION_ID")
                continue
            if not storage.conversation_exists(selected_id):
                print("Conversation not found.")
                continue
            conversation_id = selected_id
            print(f"Continuing conversation #{conversation_id}.")
            continue

        if not storage.get_messages(conversation_id):
            title = user_text[:70].replace("\n", " ")
            # The title is intentionally short; message content remains unchanged.
            with_title = title or "New conversation"
            # Update the initial title through a dedicated safe storage method.
            storage.set_title(conversation_id, with_title)

        storage.add_message(conversation_id, "user", user_text)
        history = storage.get_messages(
            conversation_id, limit=settings.context_messages
        )
        try:
            answer = engine.reply(settings.system_prompt, history)
        except Exception as exc:
            print(f"Local model error: {exc}", file=sys.stderr)
            print("Your message is saved. You can retry after checking the model.")
            continue
        storage.add_message(conversation_id, "assistant", answer)
        print(f"\nMY OWN AI: {answer}\n")


if __name__ == "__main__":
    raise SystemExit(run())
