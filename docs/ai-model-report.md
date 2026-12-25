# On-device AI: model testing and improvement report

Last updated 2026-12-25. Phone: Pixel 8. Model: Gemma 3 1B int4 (584 MB) on CPU through LiteRT-LM.
Step-by-step history: [work-diary.md](work-diary.md). Design: [plans/ai-category-suggestions.md](plans/ai-category-suggestions.md).

## Speed and memory

| | Model load | Answer (folder names) | App memory |
|---|---|---|---|
| GPU | 10.6 s | 1.4 s | about 1.9 GB |
| CPU (used) | 4.6 s, later about 0.8 s | 1.5 s | about 1.1 GB |

Picking a category takes 5 to 7 s with about 10 categories, because each one is asked separately.

## Task 1: suggest folder names for a topic

| Change | Effect |
|---|---|
| System instruction | Intro and bold marks gone; answer 3.0 to 1.4 s |
| Random seed | A fixed seed gave the same answer every run |
| Temperature 0.8 to 0.4 | Fewer off-topic answers (at 0.8 one run returned years) |
| Parser | Drops numbering, chatter, the topic word and placeholders such as "Travel1" |
| Two other prompts | Moved the weak spot instead of removing it; kept the first |

"Tech" and "Android development" work well. "Travel" is weak: 5 of 9 runs gave usable names.

## Task 2: pick the user's category for a link

Four ways of asking, five links with known answers, 9 categories, both list orders:

| Way of asking | Right | Wrong shown | Time a link |
|---|---|---|---|
| Choose from a list | 0 of 5 | 0 | 2.4 s |
| Link first, with an example | 1 of 5 | 0 | 2.8 s |
| Name the topic, then choose | 0 of 5 | 0 | 5.2 s |
| **Yes or no per category (used)** | **3 of 5** | **0** | 11.5 s for both orders, about half in the app |

"Wrong shown" is low for the list methods only because an answer was shown when both orders agreed.

Improvements after that:

| Problem | Cause | Fix |
|---|---|---|
| Always the first category | The model reads list position, not the link | Ask about one category at a time |
| Subcategory missed | "about Android Development?" got "No" for a Room article | Ask "related to" for subcategories |
| New subcategory repeated its parent's name | The prompt named the parent | Ask only for the link's subject |
| Every category rejected | The page description was `"No Internet Connection" error?` | Send title and site only |

## Limits

- Small samples: five links for the method comparison, four for the subcategory wording.
- Recipe and running-plan links got no category.
- Vague titles give the model little to go on, now that the description is not sent.
- The wait grows with the number of categories.

## Next to try

1. A larger test set of links with known answers, run before each prompt change.
2. Use the description only when the title is too vague.
3. Compare a second small model, or a fine-tuned one (Linear GRE-118), on that test set.
