from myownai.storage import ChatStorage


def test_conversation_and_message_round_trip(tmp_path):
    store = ChatStorage(tmp_path / "test.db")
    conversation_id = store.create_conversation("Test")
    store.add_message(conversation_id, "user", "Hello")
    store.add_message(conversation_id, "assistant", "Hi")

    messages = store.get_messages(conversation_id)
    assert [item["role"] for item in messages] == ["user", "assistant"]
    assert [item["content"] for item in messages] == ["Hello", "Hi"]


def test_message_limit_returns_latest_in_original_order(tmp_path):
    store = ChatStorage(tmp_path / "test.db")
    conversation_id = store.create_conversation()
    for text in ("one", "two", "three"):
        store.add_message(conversation_id, "user", text)

    messages = store.get_messages(conversation_id, limit=2)
    assert [item["content"] for item in messages] == ["two", "three"]


def test_invalid_role_is_rejected(tmp_path):
    store = ChatStorage(tmp_path / "test.db")
    conversation_id = store.create_conversation()
    try:
        store.add_message(conversation_id, "system", "not allowed")
    except ValueError:
        pass
    else:
        raise AssertionError("Invalid role should be rejected")


def test_unknown_conversation_is_rejected(tmp_path):
    store = ChatStorage(tmp_path / "test.db")
    try:
        store.add_message(999, "user", "hello")
    except ValueError:
        pass
    else:
        raise AssertionError("Unknown conversation should be rejected")



def test_title_can_be_updated(tmp_path):
    store = ChatStorage(tmp_path / "test.db")
    conversation_id = store.create_conversation()
    store.set_title(conversation_id, "My first chat")
    assert store.list_conversations()[0]["title"] == "My first chat"
