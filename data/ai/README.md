# AI data

Data for the on-device category suggestions. Models: [docs/ai-model-candidates.md](../../docs/ai-model-candidates.md). Results: [docs/work-diary.md](../../docs/work-diary.md).

```
data/ai/
  test/                   scored in AI Lab, never trained on
  training/
    category-items.tsv    invented items the notebook trains on
    private/              your own links; ignored by git
```

The training notebook is [docs/training/gemma-lora-trial.ipynb](../../docs/training/gemma-lora-trial.ipynb).

## Categories

Both formats use the nine basic categories in `SuggestionDefaults.FOLDER_HINTS`, spelled exactly, or `NONE`.

## Test sets (`test/*.tsv`)

One item per line, tab-separated. Lines starting with `#` are comments.

```
kind <tab> accepted answers (";" between several) <tab> text sent to the model
```

- The `dev` build includes every file here. Pick one in AI Lab.
- To try a set without rebuilding, copy it to the phone and press "Look for new model and test files":
  `adb push my-set.tsv /sdcard/Android/data/com.greenrobotdev.lordofthelinks.android.dev/files/`
- A copied file replaces a built-in one with the same name.

## Training data (`training/`)

`category-items.tsv`: `category <tab> text`. To train on Kaggle, add it with "Add Input".

The notebook also needs `category_train.jsonl`, your labelled links. Keep it in `training/private/`: this repo is public.

## Rules

- No training item may also be in a test set, or the score means nothing.
- Add a new test set as a new file, so earlier scores stay comparable.
