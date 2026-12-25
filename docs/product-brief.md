# Lords of Links: product brief

**Status:** draft, 2026-12-25. Move lines from "Proposed" to "Decided" as we agree on them.

## One line (proposed)
Save anything on your phone, and find it when you need it.

## The problem
People save things to come back to: posts, screenshots, downloaded books, bills, products, funny things. They end up scattered and forgotten. Saving is easy; finding and acting on them is not.

## Who it is for
Everyone who does this on their phone. The first user to get right is the owner: a software engineer saving engineering, AI and study material, plus everyday things.

## What the user wants (in the owner's words, tidied)
- Save screenshots, downloaded files, links and products "for later".
- Find them again easily, for example a bill from a screenshot.
- Both quick saving and finding matter.
- A review tab to put each item where it belongs.
- Something like a smart file manager or gallery.
- Example groups: personal, shopping list, things that are funny or interesting, books, bills.

## Decided
- No file manager features: browse and search only, no copying, moving or renaming files.
- The app offers universal categories to help the user. The list is under discussion.
- The first version is decided later, after the core thinking.

## Proposed category list (under discussion)
Work & Study, Bills & Documents, Shopping, Books & Media, Travel & Places, Home & Food, Health & Fitness, Fun, Personal. Unsorted items wait in the Inbox.

## Proposed (not agreed yet)
**Three steps**
1. Capture: share to the app in one tap, with no questions.
2. Review: a few new items at a time, each with a suggested place. Accept, change or delete.
3. Find: search, including the text inside images.

**Organising:** the app detects the type (link, screenshot, PDF). The user confirms what it is about, from the category list.

**Principles**
- Never force filing.
- Search matters more than folders.
- Items stay on the phone.

**AI:** suggest where a saved item belongs, choosing from existing places. Not yet tested on the current model.

**First version:** links, screenshots and PDFs through the share sheet, the Review tab, and search including text in images. No automatic scanning.

## Limits to design around
Google Play restricts reading [all photos](https://support.google.com/googleplay/android-developer/answer/14115180) and [all files](https://support.google.com/googleplay/android-developer/answer/10467955). Start with the share sheet and a picker.

## Open questions
- Which categories to add, remove or rename?
- What goes in the first version? (later)
- How should today's categories and subcategories map to the new groups? Existing user data must be kept.
- Does this change the milestones in `claude-project/instruction.md`?
