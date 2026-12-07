# NoorViaQ — Offline Voice Recitation Model Hosting

The app uses **whisper.cpp** on-device (CPU, arm64) for Qur'an recitation
matching. To keep the APK small, the Whisper model is **not shipped inside the
app** — it is downloaded once, on first use of the voice feature, from this
repo's GitHub, after the user accepts a one-time dialog.

## How control works

The app reads a small manifest at a fixed URL (see `VoiceModelManager.MANIFEST_URL`):

```
https://raw.githubusercontent.com/noorviaq/NoorViaQ/main/voice/manifest.json
```

`manifest.json` decides which model/version every installed app uses. Change it
and bump `version` to roll out a new or better model — **no new APK needed**.

### manifest.json fields

| field       | meaning |
|-------------|---------|
| `version`   | integer; bump to force clients to re-download a changed model |
| `model`     | file name saved on the device (also used as the local cache key) |
| `url`       | public download URL of the ggml model (a GitHub **release asset**) |
| `sizeBytes` | exact asset size in bytes; `0` disables the size check (progress still works) |
| `sha256`    | optional hex digest; when set, the download is verified before use |

## One-time setup (what you must do)

1. **Pick a model.** For Qur'anic Arabic, good trade-offs on a phone CPU:
   - `ggml-tiny-q5_1.bin` (~31 MB) — fastest, lowest RAM, least accurate
   - `ggml-base-q5_1.bin` (~57 MB) — recommended balance
   - `ggml-base.bin` (~142 MB) — more accurate, heavier
   Download the file from the official whisper.cpp model host
   (Hugging Face: `ggerganov/whisper.cpp`).

2. **Point `url` straight at the public whisper.cpp model on Hugging Face**
   (e.g. `https://huggingface.co/ggerganov/whisper.cpp/resolve/main/<file>`) —
   no GitHub Release upload needed, no large-file limits. (You may still host it
   on a `noorviaq/NoorViaQ` release if you prefer; either URL works.)

3. **Edit `voice/manifest.json`** in this repo so `model`, `url` and (ideally)
   `sizeBytes` + `sha256` match the asset you uploaded, then commit/push to `main`.

That's it. The first time a user taps the mic in a surah, they'll see the
download dialog; after that the model is cached in the app's private storage and
everything runs fully offline.

## Notes

- Public release assets need **no token** to download, so nothing secret ships
  in the app.
- The model lives in the app's internal `filesDir/voice_models/` — it is removed
  on uninstall and never committed to git.
