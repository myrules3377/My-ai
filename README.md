# MY OWN AI — Private Local Assistant

MY OWN AI is being built as a local-first assistant. It does not use OpenAI, Gemini, or hosted AI inference APIs.

## Current project parts

### Part 1 — Private chat core
- Local GGUF model loading through `llama-cpp-python`.
- Terminal chat and SQLite conversation history.
- No hosted model inference.
- See the Python setup below.

### Part 2 — Android phone integration (in progress)
A standalone Android companion app is in `android-app/`.
- Text commands: `Open TikTok`, `Open Gmail`, and `Open YouTube`.
- Voice commands use Android's on-device speech recognizer when the device provides one.
- Only an explicit allowlist of app-launch commands is supported; it does not run arbitrary shell commands.
- The app manifest has no INTERNET permission. The app launcher itself does not send chat or command text to an AI service.
- Android may not have an on-device speech recognition language pack/service installed. In that case, voice input reports that it is unavailable and text commands remain usable.

#### Build the Android app
Open `android-app/` as a Gradle project in Android Studio, or build with Gradle 8.9 and Android SDK 35:

```bash
gradle -p android-app :app:assembleDebug
```

The application ID is `com.myownai.mobile`. Install the generated debug APK on an Android device to test app launching. TikTok, Gmail, and YouTube must be installed for their respective commands to work.

## Python local chat setup

### Requirements
- Python 3.10+
- A compatible GGUF language model file stored on your device.
- Enough RAM for the model you choose.

> Model weights are not included. Download a GGUF model from its official publisher, review its license, and keep the model on a device you control.

### Quick start

```bash
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
```

Set the model path before starting:

```bash
# Linux/macOS
export MYOWNAI_MODEL_PATH="/absolute/path/to/model.gguf"
python -m myownai

# Windows PowerShell
$env:MYOWNAI_MODEL_PATH="C:\\models\\model.gguf"
python -m myownai
```

Optional settings:
- `MYOWNAI_DB_PATH`: SQLite database path (default: `data/myownai.db`).
- `MYOWNAI_SYSTEM_PROMPT`: assistant behavior instructions.
- `MYOWNAI_CONTEXT_MESSAGES`: recent messages included (default: 12).
- `MYOWNAI_N_CTX`: model context window (default: 2048).
- `MYOWNAI_THREADS`: CPU threads used by llama.cpp (default: automatic).

### Chat commands
- `/new`: start a new conversation.
- `/history`: list saved conversations.
- `/switch ID`: continue a saved conversation.
- `/exit`: exit safely.

## Privacy and security
- The Python chat stores conversations in a local SQLite database.
- The Android app launcher has no internet permission and uses an explicit app allowlist.
- On-device speech recognition is requested; availability depends on the Android device and installed language support.
- This is a development project, not a security-certified product. Keep the phone updated and use its normal screen lock.

## Tests
Python tests:

```bash
pip install -r requirements-dev.txt
python -m pytest -q
```

Android build validation runs through GitHub Actions. A successful CI build does not replace testing on the target phone. Part 1 also still requires a real local GGUF model test on the target device.
