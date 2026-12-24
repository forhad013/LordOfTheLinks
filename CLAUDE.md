# Link Library KMP

Kotlin Multiplatform link/bookmark manager (Android, JVM, WASM). Room KMP + SQLite, Koin DI, Compose with Navigation 3.0, MVVM + UseCase.

**Read `claude-project/instruction.md`** — project goals, milestones, working preferences, and hard "don'ts" (no package renames, no wasmJs/extension work in milestone 1, manual deploy gates).

## Modules
- `app/` — app shell: DI, root and tab navigation, welcome tour (Android wrapper in `app/androidApp`); feature screens live in `bookmarks/` and `settings/`
- `bookmarks/` — bookmark screens (add, addTag, addCollection, library, details, tags, collections)
- `settings/` — Settings tab (theme, backup / restore / browser export, app version); package stays `…screens.settings`
- `core/design/` — design system (cards, icons, textfields, selection, theme)
- `core/utils/` — MoleculeViewModel
- `core/ai/` — on-device category suggestions (Android only, LiteRT-LM); interfaces are in `core/model`
- `core/model/` — domain models (`Link`, `Tag`, `Category`, …) and repository interfaces; no Room, so web can use it
- `database/` — Room entities/DAOs and the Room repository implementations (entity ↔ model mapping), `di/DataModule.kt`. Only the app entry points depend on it; `bookmarks` uses `core/model`
- `build-logic/` — convention plugins

## Versions
AGP 9.0.0 · Kotlin 2.2.10 · Gradle 9.1.0 · KSP 2.2.10-2.0.2 · JDK 17+

## AGP 9 & key patterns
See `docs/architecture/AGP9_AND_PATTERNS.md`. Highlights: KMP modules use `com.android.kotlin.multiplatform.library` (not `com.android.library`); repos return `Flow<Result<T>>` (reactive `.collect {}`, not `.first()`); never depend on `app` from `database`.

## Device automation (adb on the owner's real phone)
The test device is the owner's personal Pixel. A blind tap once opened the Camera app from the home screen, so these rules are mandatory:
- **Package ids:** Dev `com.greenrobotdev.lordofthelinks.android.dev`, Test `com.greenrobotdev.lordofthelinks.android.qa`, Release `com.greenrobotdev.lordofthelinks.android` (flavors `dev` / `qa` / `prod`; run `devDebug` day to day). The activity class keeps the base package, so launch with the full name, e.g. `adb shell am start -n com.greenrobotdev.lordofthelinks.android.dev/com.greenrobotdev.lordofthelinks.android.MainActivity`, and check the output for errors. Never silence launch output (`>/dev/null`).
- **Check before every tap batch:** `adb shell dumpsys window | grep mCurrentFocus` must show the package id of the build you installed. If it shows the launcher, lock screen, or any other app: stop. Don't tap.
- **Tap by element, not guesswork:** take bounds from `uiautomator dump` for the current screen; never reuse coordinates from an earlier run without re-checking the screen.
- **Never open, tap into, or act in other apps** (camera, settings, messages, …). Don't send global keys that can launch apps (`KEYCODE_CAMERA`, double `KEYCODE_POWER`, `KEYCODE_HOME` followed by taps).
- **Never try to unlock the phone** (no swipe/keyevent 82/`wm dismiss-keyguard`, never type a PIN). If it's locked, ask the owner and wait.
- Prefer an emulator for long automated flows.

# Design System (TheLordsOfLinks — authoritative)

Material 3 Expressive, Royal Purple `#6D28D9` + Gold `#F59E0B`. Source of truth: `core/design/src/commonMain/kotlin/com/greenrobotdev/lordofthelinks/design/theme/Color.kt`.

## Mandatory
- **Cards**: always use templates from `:core:design` (`FormCard`, `ContentCard`, `SectionContentCard`, `ToggleCard`, `InputCard`). Never use raw `androidx.compose.material3.Card` in feature modules.
- **Icons**: always `AppIcon` (variants: Regular, Compact) — no custom icon backgrounds
- **Inputs**: use `AppTextFieldEnhanced`, `AppTextFieldWithCharacterLimit` from `:core:design`
- **Scrolling**: `AppLazyColumn` / `AppLazyRow` / `AppLazyVerticalGrid` and `Modifier.appVerticalScroll` / `appHorizontalScroll` from `:core:design` — never the raw ones (their stretch overscroll eats taps while it settles)
- **Colors**: always `MaterialTheme.colorScheme` — never hardcode brand colors
- **Styling**: cards `RoundedCornerShape(24.dp)`, elevation 4.dp, border `1.dp outlineVariant.copy(alpha = 0.3f)`, padding 24.dp, content spacing `Arrangement.spacedBy(20.dp)`; compact 16.dp; buttons 12.dp

## When adding/modifying screens
1. Reuse `:core:design` components before writing custom UI
2. Migrate any raw `Card()` to templates
3. Test both light and dark themes (WCAG AA)

Last updated: 2026-11-16
