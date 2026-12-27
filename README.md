# MY OWN AI — Private Local Assistant

MY OWN AI is being built as a local-first assistant. It does not use OpenAI, Gemini, or hosted AI inference APIs.

## Current project parts

### Part 1 — Private chat core
- Local GGUF model loading through `llama-cpp-python`.
- Terminal chat and SQLite conversation history.
- No hosted model inference.
- See the Python setup below.

### Part 2 — Android phone integration and local AI chat
The Android app is in `android-app/`.
- Premium midnight-and-gold interface and custom adaptive launcher icon.
- Text commands support `Open <app name>`, `Launch <app name>`, and `Start <app name>`.
- App discovery lists launchable apps without requesting broad `QUERY_ALL_PACKAGES` access.
- Voice commands use Android's on-device speech recognizer when available.
- **Local AI Chat** uses Google's LiteRT-LM Android Kotlin runtime with the CPU backend.
- The user imports a compatible `.litertlm` model file using Android's document picker. The model is copied into the app's private storage.
- Model inference and chat generation happen on the phone. No AI-server endpoint, hosted inference API, or internet permission is included in the Android app.
- Internet may be used separately in the browser to download model files and app updates. Once a compatible model is imported, chat does not require internet.
- A compatible model file is not bundled in the APK because model weights are large and have separate licenses. See the [LiteRT Community model collection](https://huggingface.co/litert-community) and Google's [LiteRT-LM Android guide](https://developers.google.com/edge/litert-lm/android).
- Start with a small compatible model such as the Gemma 3 1B IT LiteRT-LM model where available. Model compatibility, RAM use, speed, and thermal performance must be tested on the target phone; a successful cloud CI build does not prove device performance.
- Android may restrict system, work-profile, hidden, or non-launchable apps, and speech recognition availability depends on device language support.

#### Build the Android app
Open `android-app/` as a Gradle project in Android Studio, or build with Gradle 8.9 and Android SDK 35:

```bash
gradle -p android-app :app:assembleDebug
```

The application ID is `com.myownai.mobile`. Install the debug APK on an Android device and test app launching. Open **Local AI Chat**, import a compatible `.litertlm` file, wait for the model to initialize, then chat. The first model load can take time and the phone must have enough free storage and RAM.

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
- The Android app has no internet permission and does not send prompts to AI servers. The selected model is loaded from private app storage.
- On-device speech recognition is requested; availability depends on the Android device and installed language support.
- This is a development project, not a security-certified product. Keep the phone updated and use its normal screen lock.

## Tests
Python tests:

```bash
pip install -r requirements-dev.txt
python -m pytest -q
```

Android build validation runs through GitHub Actions. A successful CI build does not replace testing on the target phone. Part 1 also still requires a real local GGUF model test on the target device.
