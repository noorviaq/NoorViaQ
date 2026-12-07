# NoorViaQ — On-device Chat LLM manifest

This folder hosts the **model manifest** for the AI Assistant's on-device
(offline) text chat. The app ships with **no model inside the APK**; models are
downloaded on first use, once, after the user accepts a dialog, then run fully
offline on the device CPU (arm64-v8a) via llama.cpp.

The app reads this manifest from the public repo at:

```
https://raw.githubusercontent.com/noorviaq/NoorViaQ/main/llm/manifest.json
```

So you can change the line-up, swap a model, or add new ones **without shipping a
new APK** — just edit `manifest.json` and upload the matching `.gguf` file to a
GitHub Release.

## Branded line-up

Models are shown under our own names (like Claude's Sonnet or Gmail versions),
not the raw upstream names. They are **streamed directly from Hugging Face** —
we do **not** host the heavy GGUF files on our own GitHub Releases:

| Branded name    | id            | Base model (Q4_K_M, text)    | Size    |
|-----------------|---------------|------------------------------|---------|
| **Noor Mini**   | `noor-mini`   | Qwen3.5 0.8B                 | ~508 MB |
| **Noor Plus**   | `noor-plus`   | Gemma 3 1B (it)              | ~769 MB |
| **Noor Sonnet** | `noor-sonnet` | Qwen3.5 2B                   | ~1.2 GB |

> Small tier (≤2B) so it runs on mid-range phones and downloads quickly. Qwen
> and Gemma are strong multilingual models (good Bengali). The system prompt
> (set in `LlmChatService`) keeps them focused on Islamic Q&A in Bengali.
> Only **text** models are used — vision/mmproj variants are intentionally
> skipped since the app's llama.cpp build is text-only.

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

## Where models are hosted

The `url` field points **straight at a public Hugging Face GGUF** via its
resolve endpoint:

```
https://huggingface.co/<hf_repo>/resolve/main/<hf_filename>
```

OkHttp follows HF's redirect to the CDN, so no token and no GitHub Release
upload are needed — this keeps our repo light and avoids GitHub's large-file
limits. `sizeBytes` + `sha256` come straight from the model card for an exact
progress bar and an integrity check after download.

### Changing / adding a model

1. Pick a **text** GGUF (Q4_K_M or Q4_0) that llama.cpp supports.
2. Build its URL as above; read `sizeBytes` and `sha256` from the HF file page
   (or a device-rules manifest such as PocketPal's).
3. Add/replace an entry here under a branded `name`, keep `id` stable, commit.
   Done — no APK rebuild needed.

> Tip: PocketPal's public device-rules JSON lists many phone-tier-validated
> candidates with ready `hf_repo` / `hf_filename` / `size_bytes` / `sha256`
> fields — a convenient source when refreshing this line-up.
