# LumeNote iOS to Android Port Matrix

## Source of truth

1. `reference/ios-source/LumeNote/` is the current behavioral and UI source of truth.
2. The three-tab screenshots (`Today`, `Schedule`, `My`) are the current visual reference.
3. Older four-tab screenshots and product notes are historical references only when the current Swift source is silent.
4. Android-specific permission, notification, back-navigation, and app-update behavior follows Android platform conventions.

## Current app structure

- Today: active reminders, today's timeline, overdue reminders, completed today, quick entry, editable confirmation.
- Schedule: search, all/important/normal filters, collapsible date groups, add reminder.
- My: links to Review and Settings.
- Review: history/calendar and insights with date ranges.
- Settings: notification access, theme, language, reminder rules, sound, updates, and About.
- Reminder flows: create, quick confirm, details, edit, snooze, stop, complete, cancel, restore, and reschedule.

## Intentional Android adaptations

- Use Android notification channels and exact-alarm capability instead of iOS notification APIs.
- Use standard Android system back behavior and Material navigation semantics.
- Keep destructive reminder removal recoverable through cancelled history.
- Send app updates through the installed Android app store rather than simulating an in-app update checker.
- Preserve local Room data across app upgrades; no destructive migration fallback.
