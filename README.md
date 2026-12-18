# Enternalrev AI

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android%208%2B-3DDC84?logo=android&logoColor=white" alt="Android 8 or later">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="License: MIT"></a>
  <a href="https://github.com/enternalrev/enternalrev-ai/releases/latest"><img src="https://img.shields.io/github/v/release/enternalrev/enternalrev-ai?label=latest%20release" alt="Latest release"></a>
</p>

**A model-agnostic voice + text AI assistant for Android by [@enternalrev](https://github.com/enternalrev).**
Bring your own API key, pick your model, talk or type. Built on the ideas of the
[Freefall](https://github.com/walidboulanouar/freefall) project (MIT) and extended
as a native Android app with its own branding, in-app updater and release pipeline.

## Download

<a href="https://github.com/enternalrev/enternalrev-ai/releases/latest/download/enternalrev-ai.apk">
  <img src="https://img.shields.io/badge/Download-Enternalrev%20AI%20APK-7C5CFF?style=for-the-badge&logo=android" alt="Download APK">
</a>

Every release attaches a signed `enternalrev-ai.apk` (fixed asset name). Older
builds can also be found in the [releases](https://github.com/enternalrev/enternalrev-ai/releases).

## Features

- **Any model, your keys** — OpenAI, Anthropic Claude, Google Gemini, OpenRouter,
  or any OpenAI-compatible endpoint (Ollama, LM Studio, llama.cpp, vLLM) on your
  LAN or the internet. API keys are encrypted with an Android Keystore key and
  never leave the device.
- **Voice input** — tap the mic and speak; your words land in the composer.
- **Voice output** — optional text-to-speech playback of replies.
- **Streaming replies** with a stop button, or non-streaming mode if you prefer.
- **Chat history** — conversations are saved on-device; open, delete or share them.
- **Tunable options** — provider, model (with quick picks), base URL, system
  prompt, temperature, max tokens, streaming on/off, TTS on/off, theme
  (system / light / dark).
- **In-app updates** — the app checks GitHub Releases for a newer signed APK and
  installs it over the existing app (same `applicationId` + same upload key), so
  your chats and settings stay without a manual reinstall.
- **Open source** — MIT.

## Install on your phone

1. Open <https://github.com/enternalrev/enternalrev-ai/releases/latest> on the phone
   and download `enternalrev-ai.apk` (or use the download button above).
2. Allow installing from the browser/app when Android asks.
3. Open **Enternalrev AI**, go to **Settings → API key**, paste your provider key
   and start chatting.

Package / application ID: `ai.enternalrev.assistant` (keep this unchanged: it is
what lets new builds update the installed app in place).

## Releasing an update (no reinstall needed)

The repo ships with the workflow **[Android](.github/workflows/android.yml)**.

- **Push a tag** `v1.1.0` (or use **Actions → Android → Run workflow** and type
  the version) → the workflow builds a signed release APK, attaches
  `enternalrev-ai.apk` + `enternalrev-ai-1.1.0.apk` to a GitHub Release, and marks
  it latest. The `versionCode` is derived from the semver tag
  (`major*10000 + minor*100 + patch`), so it always grows.
- **Push to `main` / open a PR** → the workflow builds an unsigned debug APK
  (`enternalrev-ai-debug.apk`) as a downloadable artifact and never touches the
  release.

Installed apps poll `releases/latest` on launch (toggle in Settings → Updates),
show an **Update available** banner, download the APK, and open Android's
installer. Android asks "Update app?" and replaces the app in place.

### Signing secrets (already configured for this repo)

Release builds are signed with an upload keystore that is **not** in the repo.
It lives in GitHub **Settings → Secrets and variables → Actions**:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | base64 of the upload keystore (`.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | keystore password |
| `ANDROID_KEY_ALIAS` | key alias (`enternalrev`) |
| `ANDROID_KEY_PASSWORD` | key password |

> **Keep a backup of the keystore** (`~/.keystores/enternalrev-ai-release.jks` on
> the machine that set it up). Android only installs an update over an existing
> install if it is signed with the **same key**; if this key is lost, users have to
> uninstall and reinstall once.

`applicationId` is hard-coded to `ai.enternalrev.assistant` in
`android/app/build.gradle.kts`. Debug builds use `.debug` as a suffix so they can
sit next to the release app.

## Build locally

```bash
cd android
./gradlew assembleDebug          # unsigned debug APK
# release (needs the keystore, same env vars the workflow uses):
ANDROID_KEYSTORE_FILE=/path/to/enternalrev-ai-release.jks \
ANDROID_KEYSTORE_PASSWORD=... ANDROID_KEY_ALIAS=enternalrev ANDROID_KEY_PASSWORD=... \
./gradlew assembleRelease
```

## Repo layout

```
android/            Native Android app (Kotlin, Jetpack Compose, OkHttp)
  app/src/main/java/ai/enternalrev/assistant/
    MainActivity.kt, ChatViewModel.kt
    ai/AiClient.kt          OpenAI-compatible + Anthropic + Gemini streaming
    data/                   settings, encrypted secrets, chat store
    update/Updater.kt       GitHub Releases updater + in-system APK install
    ui/                     chat, history, settings, theme
.github/workflows/android.yml   CI + signed releases
upstream/freefall/  Original Freefall 0.3.0 source (reference & attribution)
```

## Credits & license

- **Enternalrev AI** — Android app, branding, updater and release pipeline by
  [@enternalrev](https://github.com/enternalrev).
- Based on **Freefall** by [@walidboulanouar](https://github.com/walidboulanouar)
  (source archived under `upstream/freefall/`), MIT licensed.
- Released under the [MIT License](LICENSE).
