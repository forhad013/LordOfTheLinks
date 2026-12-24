# AI category suggestions (on-device)

Status: design agreed, no code yet (2026-12-23).
Screens: https://claude.ai/artifact/Y8SVcDcBQXH9RpQ5ByVzZX (private; light theme mockups)

## Goal

Suggest categories and subcategories from the user's interests. The user ticks what to keep.

## Decisions

- On-device model only. No API keys, no cloud AI service.
- AI only: no built-in category lists.
- Android first. Hide the feature on iOS, desktop and weak phones for now.
- Model is downloaded on request, never bundled in the APK.

This pulls one piece of the Phase 3 "smart layer" forward.

## Flow

| Entry point | Leads to |
|---|---|
| Welcome tour, new last page: **Enable AI** | Download prompt |
| Settings → **Enable AI** switch | Download prompt; progress; delete model when turned off |
| Empty Library: **Suggest categories** | Interests → review → add |
| Manage: **Suggest with AI** | Interests → review → add |
| Manage, new category / Add sub: **Suggest subcategories** | Tick → create |

- If AI is not enabled, every Suggest button shows the download prompt first.
- "Not now" leaves manual category creation working.
- Skip names that already exist under the same parent.
- Save through `CategoryRepository.addCategory`.
- Creation lives in `ManageScreen`; the Library only has a **Manage** button.

## Download states

Prompt (name Gemma, size, Gemma Terms of Use), downloading with cancel and resume, failed with retry,
mobile data confirmation, not enough space.

## Model tests

Google AI Edge Gallery, Gemma 3 1B (about 0.6 GB), Pixel 8, GPU. A few single runs, not a benchmark.

| Prompt style | Time | Result |
|---|---|---|
| JSON, several interests (earlier chat asked for JSON) | 7.5 s | Valid and mostly sensible |
| "Category: sub1, sub2, sub3" lines | 2.0–2.4 s | Failed: copied the labels, no subcategories |
| "Give 5 short folder names for the topic X … names only" | 2.9 s | Clean list; weak content |

- The last prompt is the best so far: one topic per request.
- For "Bangladeshi history" it missed the 1952 Language Movement and the 1971 Liberation War.
- A bare completion-style prompt produced an essay with wrong facts.
- The parser must tolerate numbered lists and extra text, and ignore what it can't read.

More Gemma 3 1B runs (2026-12-24, "Bangladeshi history"):

| Prompt | Time | Result |
|---|---|---|
| "5 short folder names… Names only" | 3.4 s | Repeated the topic, missed 1952 and 1971, added an intro line |
| "List 5 subtopics… events, periods or people" | 9.9 s | Wrong facts and dates, ignored "names only" |
| "Folder names… by type of content. No dates" | 3.1 s | Clean list, but still topical and vague, not content types |

Gemma 4 E2B, first prompt: 4.7 s, no better (generic names, "East India", missed 1952 and 1971, added an intro line).

A 2.6 GB download is too big (owner, 2026-12-24). Smaller candidates: Qwen3 0.6B (0.33–0.59 GB), Qwen2.5 1.5B (about 1.6 GB, Apache-2.0); neither tested.

Gemini Nano (ML Kit Prompt API) is not an option: Google's device list does not include the Pixel 8.

## LiteRT-LM build spike (2026-12-24)

`litertlm-android` 0.21.0 builds debug and release with Kotlin 2.4.10 / AGP 9.1.0 / minSdk 28. Build only: nothing was run.

| Dev APK (all CPU types) | Before | With LiteRT-LM |
|---|---|---|
| Debug | 82.5 MB | 153.8 MB |
| Release | 12.0 MB | 75.2 MB |

- On arm64 alone the native libraries add about 23 MB. Shipping an app bundle or an arm64 split avoids most of the growth.
- There is no `liblitertlm_jni.so` for 32-bit (armeabi-v7a, x86): hide the feature there.
- The library ships no R8 rules. The spike kept `com.google.ai.edge.litertlm.**`; a release build without that rule is untested.

## In-app runs (AI Lab, Pixel 8)

`gemma3-1b-it-int4.litertlm` (584 MB), "folder names for Android development", temperature 0.8, top-k 40. Single run.

| Backend | Model load | First token | Answer | Tokens/s | App memory |
|---|---|---|---|---|---|
| GPU | 10.6 s | 0.21 s | 3.0 s | 24.1 | 1961 MB |
| GPU + system instruction | (loaded) | 0.34 s | 1.4 s | 23.8 | 1954 MB |

The system instruction ("exactly 5 names, one per line, no intro… do not repeat the topic word") removed the intro, outro and bold and more than halved the answer time. It still numbered the lines and kept "Android" in every name: strip both in the parser.
| CPU + system instruction | 4.6 s | 0.62 s | 1.5 s | 26.7 | 1147 MB |

CPU is the better default on this evidence: less than half the load time, about 800 MB less memory, nearly the same answer time. One run each, CPU measured after switching from GPU in the same process. The same prompt gave the same answer on repeat runs, probably because the sampler seed is fixed: pass a new seed for "suggest again".

Without it, names were usable, with an intro, an outro, markdown bold and "Android" repeated in each.

Temperature 0.4, CPU, new seed per run, three runs each (names worth keeping out of 5): Cooking 5, 5, 4. Travel: one run of places (usable), two runs of synonyms for "travel" (not usable as subfolders). About 1 GB memory, 0.8–1.5 s per answer.

## Build order

1. Screens and saving, with a fake suggester.
2. Gemma through LiteRT-LM, model file copied to the phone with `adb`.
3. Real download: hosting, progress, resume, delete.

## System design

```mermaid
flowchart TB
    subgraph UI["UI (shared Compose)"]
        E["Welcome, Settings: Enable AI"]
        S["Library, Manage: Suggest buttons"]
    end
    E --> EVM["AI settings view model"]
    S --> SVM["Suggest view model<br/>interests, review, add"]

    subgraph Contracts["core:model (interfaces)"]
        MM["AiModelManager<br/>state, download, cancel, delete"]
        CS["CategorySuggester<br/>suggest(topic)"]
        CR["CategoryRepository"]
    end
    EVM --> MM
    SVM --> MM
    SVM --> CS
    SVM -->|ticked names only| CR

    subgraph Android["core:ai, androidMain"]
        DL["Downloader (WorkManager)"]
        LM["Gemma suggester<br/>prompt, LiteRT-LM, parser"]
    end
    MM -.-> DL
    CS -.-> LM
    DL -->|HTTPS| H["Model host"]
    DL -->|verified file| F[("Model file, app storage")]
    F --> LM
    CR --> DB[("Room")]
```

- Only the model download uses the network. Interests and suggestions stay on the phone.
- iOS, desktop and web bind an "unsupported" `AiModelManager`, so the UI hides every AI entry point.
- Model state: Unsupported, NotDownloaded, Downloading(progress), Ready, Failed(reason).
- One request per topic. The parser is plain common code, so it is testable without a model.
- Nothing is saved until the user ticks it. Names that already exist under the parent are skipped.

## Tasks

| # | Task | Waits for |
|---|---|---|
| 1 | Spike: LiteRT-LM builds with Kotlin 2.4.10 / AGP 9.1.0; compare Gemma 3 1B and Gemma 4 E2B on the Pixel 8; set the device minimum | - |
| 2 | Contracts, `core:ai` module, fake suggester, unsupported bindings | - |
| 3 | Interests, review and add screens, saving, duplicate skip | 2 |
| 4 | Entry points: empty Library, Manage, new subcategory | 3 |
| 5 | Enable AI: Settings switch, welcome page, download prompt and states (fake) | 2 |
| 6 | Prompt and output parser, with tests | 1 |
| 7 | Gemma suggester through LiteRT-LM, model copied with `adb` | 1, 2, 6 |
| 8 | Host the model and settle its licence | 1 |
| 9 | Real download: progress, cancel, resume, checksum, space and mobile data checks, delete | 5, 8 |
| 10 | Dark theme, error states, release (R8) build check | 4, 7, 9 |

## Open

- Which model: test Gemma 3 1B on everyday topics. Gemma 4 E2B is too big and was no better.
- Is the APK size cost acceptable, or should the AI code be a Play feature module?
- If a non-Gemma model wins, change the "Gemma" and "Gemma Terms of Use" wording in the download prompt.
- Gemma terms on redistribution, and hosting cost (S3 + CloudFront is the candidate).
- Minimum device requirement for showing the feature.
- Dark theme mockups.
