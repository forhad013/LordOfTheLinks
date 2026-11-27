# Reminder notifications (Android) — GRE-96

## Problem
Add Link and Link Detail save `reminderAt` to Room (`LinkRepository.setReminder`), and the
Reminders tab lists it. Nothing else happens: no alarm or work is scheduled, the manifest has no
`POST_NOTIFICATIONS` permission, and no notification code exists. So nothing fires when the time
passes.

## Architecture (clean architecture, ports and adapters)

```
UI (AddLink / LinkDetail / Reminders presenters)   -- unchanged: they only write reminderAt
        |
LinkRepository (Room)  --getLinks() flow-->  ReminderSync (use case, commonMain)
                                                   |  diff old vs new reminders
                                                   v
                                     ReminderManager (interface, domain)
                                                   |  Android: WorkManagerReminderManager
                                                   v
                                     ReminderWorker (androidMain) --> NotificationManager (interface)
                                                                       Android: AndroidNotificationManager
```

### `:core:notification` (new, small KMP module) — reusable for any future notification
- `commonMain`
  - `interface NotificationManager { fun show(n: AppNotification); fun cancel(id: String); fun isEnabled(): Boolean }`
  - `data class AppNotification(val id: String, val channel: NotificationChannel, val title: String, val text: String, val linkId: String? = null)`
  - `enum class NotificationChannel(val id: String, val displayName: String) { Reminders("reminders", "Reminders") }`
    New kinds of notification = new enum value; no interface change.
- `androidMain`: `AndroidNotificationManager(context)` — creates channels on first use, builds with
  `NotificationCompat`, tap = `PendingIntent` to `MainActivity` with extra `linkId`.
- Named `NotificationManager` in our package; Android impl imports the platform one with an alias.

### Reminders (in `bookmarks`, next to `domain/reminder/ReminderTimes.kt`)
- `commonMain`
  - `interface ReminderManager { fun schedule(linkId: String, atMs: Long); fun cancel(linkId: String) }`
  - `fun reminderChanges(old: Map<String, Long>, new: Map<String, Long>, nowMs: Long): ReminderChanges`
    pure diff -> `toSchedule` (new or changed future times), `toCancel` (gone, cleared, archived).
  - `class ReminderSync(linkRepository, reminderManager)` — collects `getLinks()`, applies the diff.
    One place covers set, change, clear, delete, archive, undo and backup restore, so no presenter
    has to remember to call the scheduler.
- `androidMain`
  - `WorkManagerReminderManager` — unique one-time work `reminder-<linkId>`, `REPLACE`,
    `setInitialDelay(atMs - now)`. Survives app kill and reboot without a boot receiver.
  - `ReminderWorker` (Koin-injected `LinkRepository` + `NotificationManager`): reload the link;
    if it is gone, archived, or `reminderAt` changed, do nothing. Otherwise `show(...)`.

### App wiring
- Koin: Android binds both interfaces in `Application` and starts `ReminderSync` there on an
  app-scoped coroutine. Desktop and web bind nothing (no notifications there yet).
- Manifest: `POST_NOTIFICATIONS`.
- Permission: on Android 13+, requested when the reminder picker opens. If denied, the reminder
  is still saved and the picker says "Notifications are off".
- Tap: `MainActivity.handleIntent` reads `linkId` and the root navigator opens Link Detail.
- A fired reminder stays under "Overdue" until the user clears it (no auto-clear).

## Delivery timing
WorkManager can be a few minutes late (Doze). That is acceptable for a read-later reminder and
needs no exact-alarm permission (Play restricts `USE_EXACT_ALARM`). Because it sits behind
`ReminderManager`, an `AlarmManager` implementation can replace it later without touching callers.

## Steps
1. Add `androidx.work:work-runtime-ktx` to the version catalog (Android source sets only).
2. Create `:core:notification` with the interface, model, Android and no-op impls.
3. Add `ReminderManager`, `reminderChanges`, `ReminderSync`, no-op impl in `bookmarks`.
4. Add `WorkManagerReminderManager` and `ReminderWorker` in `bookmarks/androidMain`.
5. Koin bindings + start `ReminderSync` in `Application`.
6. Manifest permission + runtime request + "notifications off" hint in the reminder picker.
7. Notification tap -> Link Detail.
8. Backup: add optional `reminderAt` to the backup format so restore keeps reminders and old
   backups still import.

## Tests
- Unit (commonTest): `reminderChanges` — new, changed, unchanged, cleared, deleted, past times.
- Unit: backup round trip keeps `reminderAt`; an old backup without it imports.
- Device (owner): fires with app closed, after reboot, with permission denied, after change and
  delete before firing, tap opens the right link.

## Out of scope
Desktop and web notifications, repeating reminders, snooze actions, exact-minute alarms.
