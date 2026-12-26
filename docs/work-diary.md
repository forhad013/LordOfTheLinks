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

### 8. Foundation (GRE-109)
- **Step:** `AiModelManager` and `CategorySuggester` in `core:model`; new `core:ai` module (fake and Gemma suggesters, model manager); iOS and desktop bind "unsupported"; parser reads underscores as spaces.
- **Result:** tests (5), detekt, dev debug and release, desktop and iOS compile pass. The suggester has not run on a phone. The web build of `:app` fails in `core:utils` on a settings library with no web variant.
- Results also posted on GRE-108, GRE-109 and GRE-112.

### 9. Prompt "kinds of things to save under {topic}" (0.4, CPU)
- **Result:** "Android development" gave Gradle, Maven, Gradle, Xcode, Bitbucket (screenshot 2249-new-prompt).
- **Learned:** it lists tools, not folders, and some are unrelated. Worse than the earlier prompt on this topic.

### 10. Prompt "5 subfolders inside a {topic} folder" (0.4, CPU)
- **Result:** "Android development" gave Project Code, Backend Services, UI Components, Git Repository, Documentation Files (screenshot 2250-subfolders-android). One run; underscores were handled.

- Two more "Android development" runs: 4 parsed (Project, Source, Build, Tests) and 5 good names.
- "travel" gave `travel_2023_87` and similar; the parser correctly kept none (screenshot 2251-subfolders-travel).

### 11. Back to the first prompt
- **Step:** default is again "Give 5 short folder names for the topic {topic}. Names only." at 0.4.
- **Learned:** prompt changes move the weak spot around. Stop tuning; build the screens with "try again" for empty results.

### 12. AI Lab only in dev builds
- **Step:** moved AI Lab and its manifest entries to `app/androidApp/src/dev`. `qa` and `prod` still carry LiteRT-LM for the suggester.

### 13. First run from the app's own screen ("Tech", 0.4, CPU)
- **Result:** Cloud Storage, Data Analytics, Network Infrastructure, Software Development, Cybersecurity. "Try again" gave AI in place of Cybersecurity. All names were worth keeping (screenshots 2312 and 2313).
- **Learned:** "Tech" works well. The one retry kept 4 of the 5 names, so it may not help much when the whole list is poor (one run).

### 14. "Tech" a second time, with its categories already added
- **Result:** Cloud Storage, Data Analysis, AI Models, Network Security, Virtualization (screenshot 2319). Cloud Storage was skipped as existing.
- **Learned:** "Data Analysis" and "AI Models" nearly repeat the existing "Data Analytics" and "AI". Matching exact names does not catch this.

### 15. "Travel" from the app's screen
- **Result:** no usable names, so the app showed "No suggestions this time" with "Try again" (screenshot 2320).
- **Learned:** Travel is still the weak topic. The app does not show the raw answer, so the cause was not checked; AI Lab can show it.

### 16. "Travel", four more runs from the app
- **Result:** (1) Departure, Adventure, Coastline, Cityscapes, Wilderness. (2) Plans, Vacation, Getaway, Journey, Log. (3) nothing usable. (4) Travel1 to Travel5. A fifth run also gave nothing (screenshots 2321 and 2322).
- **Learned:** answers for a broad topic vary a lot between runs: themes, synonyms, nothing, or placeholders. The parser now drops numbered topic placeholders.

### 17. "Travel", two more runs
- **Result:** Planning, Destinations, Gear, Budget, Adventures (all five worth keeping), then Adventure, Passport, Plane, Road, Destination (screenshots 2324).
- **Learned:** the model can name Travel folders well. One more run gave Departure, Adventure, Sightseeing, Planning, Destination (screenshot 2325). Across entries 15 to 17, 5 of 9 runs gave names and 4 gave nothing usable.

### 18. Picking one of the user's categories for a link (2026-12-25)
- **Step:** compared four ways of asking on five links with known answers, 9 categories, both list orders (AI Lab, "Compare prompts").
- **Result:** choosing from a list: 0 of 5 (with category descriptions), 1 of 5 (link first, plus an example), 0 of 5 (topic first). One yes/no question per category: 3 of 5 right, none wrong; recipe and running plan got no answer. About 6 s a link.
- **Learned:** given a list, Gemma 3 1B usually answers with the first item. Ask about one category at a time. For a subcategory name, do not mention the parent: the model repeats it. "Subject:" alone gave "Offline-First Pattern".

### 19. Subcategory question wording (2026-12-25)
- **Result:** "Is this link about Android Development?" said no to a Room and Kotlin Flow article. "Is this link related to Android Development?" said yes to it and to a Compose article, no to a recipe and a Django guide.
- **Learned:** use "related to" for narrow folders. Main categories were only measured with "about".

### 20. The page description can spoil the pick (2026-12-25)
- **Result:** on the add screen the article sent its description, `"No Internet Connection" error?`, and all 9 categories got "No". Title and site alone gave the right category.
- **Learned:** send title and site only. A teaser description misleads a small model.

### 21. Text read from a photo: how much to send (2026-12-26)
- **Result:** a German postal notice, text read on the phone, asked about 9 categories. First 200 characters: no to all, in every wording. First 600: "link" wording picked only Bills & Documents (right); "text" wording also said yes to Personal, so no pick. Wider category descriptions changed nothing. About 2 to 3 s per category at 600 characters.
- **Learned:** send 600 characters for images and keep the "Is this link about" wording. Forms start with field labels. One photo only, so check more.

### Open
- Broad topics such as Travel are weak. Revisit with fine-tuning.
- Build the suggestion screens (GRE-110).
- Model hosting and Gemma's redistribution terms.
