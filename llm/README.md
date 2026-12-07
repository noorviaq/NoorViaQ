# NoorViaQ — On-device Chat LLM manifest

This folder hosts the **model manifest** for the AI Assistant's on-device
(offline) text chat. The app ships with **no model inside the APK**; models are
downloaded on first use, once, after the user accepts a dialog, then run fully
offline on the device CPU (arm64-v8a) via llama.cpp.

The app reads this manifest from the public repo at:

```
https://raw.githubusercontent.com/muslimguidebd/MuslimGuideBD/main/llm/manifest.json
```

So you can change the line-up, swap a model, or add new ones **without shipping a
new APK** — just edit `manifest.json` and upload the matching `.gguf` file to a
GitHub Release.

## Branded line-up

Models are shown under our own names (like Claude's Sonnet or Gmail versions),
not the raw upstream names:

| Branded name   | id            | Base model                     | Size tier |
|----------------|---------------|--------------------------------|-----------|
| **Noor Mini**  | `noor-mini`   | Qwen2.5-0.5B-Instruct (Q4_K_M) | fastest   |
| **Noor Sonnet**| `noor-sonnet` | Qwen2.5-1.5B-Instruct (Q4_K_M) | smarter   |

> The chosen tier is small (0.5–1.5B) so it runs comfortably on mid-range phones
> and downloads quickly. Answers are weaker than a cloud model — the system
> prompt (set in `LlmChatService`) keeps it focused on Islamic Q&A in Bengali.

## manifest.json fields

```jsonc
{
  "version": 1,
  "models": [
    {
      "id":        "noor-mini",     // stable id; the downloaded file is <id>.gguf
      "name":      "Noor Mini",     // branded name shown in the picker
      "url":       "https://…/model.gguf",
      "sizeBytes": 0,                // optional; >0 enables a size check + exact progress
      "sha256":    ""                // optional; set to verify integrity after download
    }
  ]
}
```

- `sizeBytes` / `sha256` are **optional**. Leave `sizeBytes: 0` and `sha256: ""`
  to skip verification (progress then uses the HTTP Content-Length if present).
  Fill them in once the release asset is final for a tamper check.
- To **add a model**, append another object; to **retire** one, remove it.
- Keep `id` stable — changing it forces users to re-download.

## Publishing the model files

1. Download the GGUF from the upstream repo (e.g. Qwen2.5-*-Instruct GGUF,
   `Q4_K_M` quant) — a GGUF built for llama.cpp.
2. Create/append a GitHub Release tagged `llm-v1` and upload the `.gguf` as a
   release asset.
3. Put the asset's download URL in `url`. (Optional) fill `sizeBytes` with the
   exact byte size and `sha256` with its hash.
4. Commit the updated `manifest.json`. Done — no APK rebuild needed.
