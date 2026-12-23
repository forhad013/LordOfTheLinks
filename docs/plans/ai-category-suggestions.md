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

Gemini Nano (ML Kit Prompt API) is not an option: Google's device list does not include the Pixel 8.

## Build order

1. Screens and saving, with a fake suggester.
2. Gemma through LiteRT-LM, model file copied to the phone with `adb`.
3. Real download: hosting, progress, resume, delete.

## Open

- Gemma 3 1B or Gemma 4 E2B: run the folder-name prompt on E2B.
- LiteRT-LM compatibility with the project's Kotlin and AGP versions: not checked.
- Gemma terms on redistribution, and hosting cost (S3 + CloudFront is the candidate).
- Minimum device requirement for showing the feature.
- Dark theme mockups.
