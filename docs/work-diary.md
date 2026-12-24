# Work diary

What we did, what happened and what we learned. Newest day first; steps in order.

Entry format:

- **Step:** what we did or changed
- **Result:** numbers or outcome
- **Learned:** what to do differently (when there is something)

Design and full test tables: `docs/plans/ai-category-suggestions.md`.

## 2026-12-24: on-device AI category suggestions (Pixel 8, branch `fh/ai_category`)

### 1. Can LiteRT-LM build with this project?
- **Step:** added `litertlm-android` 0.21.0 temporarily and built debug and release.
- **Result:** builds. Release APK 12.0 → 75.2 MB (all CPU types), about 23 MB of native libraries on arm64.
- **Learned:** 64-bit only. It ships no R8 rules, so we added a keep rule.

### 2. Which model? (AI Edge Gallery, "Bangladeshi history")
- **Result:** Gemma 3 1B was weak and got facts wrong. Gemma 4 E2B (2.6 GB) was no better and too big to ship.
- **Learned:** don't depend on a small model for facts. Test with everyday topics.

### 3. AI Lab test screen (commit `15fd68c`)
- **Step:** second launcher icon that runs a model file and shows timing, speed and memory.
- **Result:** Gemma 3 1B int4 (584 MB) runs in our app.
- **Learned:** AI Lab needs its own `taskAffinity`, or its icon opens the main app.

### 4. System instruction
- **Result:** intro, closing line and bold marks disappeared; answer 3.0 → 1.4 s.

### 5. GPU against CPU
| | Model load | Answer | Memory |
|---|---|---|---|
| GPU | 10.6 s | 1.4 s | about 1.9 GB |
| CPU | 4.6 s | 1.5 s | about 1.1 GB |
- **Learned:** CPU is the better default. Later loads take about 0.8 s.

### 6. Seed and parser
- **Result:** a fixed seed gave the same answer every run. Added a random seed and a parser that strips numbering, chatter, the repeated topic word and names without letters (4 tests).

### 7. Temperature
- **Result:** at 0.8 one run answered with years (2023–2027). At 0.4, names worth keeping out of 5: Cooking 5, 5, 4; Travel 5, 1, 1.
- **Learned:** for Travel it often gave other words for "travel" instead of folders inside it.

Screenshots (file name = time taken): `work-diary-screenshots/2026-12-24/`. 1123–1141 are the AI Edge Gallery model tests, 2204 onward are AI Lab.

### Open

- Parser: names written with underscores (`Android_Fundamentals`, screenshot 2220-11) keep them and the topic word.- Try the prompt "List 5 different kinds of things to save under {topic}. Names only." and, if better, make it and temperature 0.4 the defaults (the app still defaults to 0.8).
- Move the model code into a `core:ai` module, then build the suggestion screens.
- Model hosting and Gemma's redistribution terms.
- Remove or hide AI Lab before a store release.
