# On-device model candidates

Last updated 2027-01-02. Test results for the current model: [ai-model-report.md](ai-model-report.md) and [work-diary.md](work-diary.md).

Sizes and claims come from the linked pages or our own notes. "Untested" means we have not run it on our test set.

## In use

| Model | Size | Use | Result | Licence |
|---|---|---|---|---|
| Gemma 3 1B int4, tuned on 498 items | About 0.6 GB | Category pick, folder names | 67 right, 4 wrong, 8 no pick of 79 (Pixel 8, test set 2; labels not reviewed) | [Gemma terms](https://ai.google.dev/gemma/terms) |

## To test: can write folder names

| Model | Size | Why | Open questions |
|---|---|---|---|
| Gemma 3 1B, tuned to choose from a list | About 0.6 GB | One question instead of one per folder | Does it still favour list position? |
| Gemma 3 270M, tuned | Smaller than 1B | Download and memory, iPad 9 | Naming quality |
| Qwen3 0.6B | 0.33-0.59 GB | Small | Untested; LiteRT-LM conversion and licence to check |
| Qwen2.5 1.5B | About 1.6 GB | Apache-2.0 | Untested; probably too big |

## To test: embedding models (pick existing folders only)

| Model | Size | Languages | Notes |
|---|---|---|---|
| [multilingual-e5-small](https://huggingface.co/deepfile/multilingual-e5-small-onnx-qint8) | About 118 MB (int8) | About 94 | Community conversion; needs ONNX Runtime |
| [EmbeddingGemma 300M](https://developers.googleblog.com/en/introducing-embeddinggemma/) | Under 200 MB of memory | 100+ | How to run it in the app is unchecked |
| [Universal Sentence Encoder](https://huggingface.co/litert-community/MediaPipe-TextEmbedder-Universal-Sentence-Encoder) (MediaPipe) | 6 MB | Not stated | Android and iOS; likely weakest |

## Ruled out for now

| Model | Reason |
|---|---|
| Gemma 4 E2B | 2.6 GB, no better in our test |
| Gemini Nano (ML Kit) | Pixel 8 not on Google's device list |
| [Ajax-9B](https://hol.org/blog/ajax-9b-weights) | About 5.8 GB (4-bit); built for web search and tool use |
| Apple Foundation Models | Apple only; not on iPad 9. Could serve newer iPads later |

## How to compare

Use the same test sets in AI Lab. Record right / wrong / no pick, time per item, memory, file size.
- List-choosing models: shuffle folder order and include folder names not seen in training.
- Embedding models: also record how often the right folder is in the top 3.
