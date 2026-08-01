# Android Foundation Decisions

## Boundaries

- `core/model` and `core/parser` do not import Android APIs.
- `data/local` owns Room-specific types and maps them to the domain model.
- `ui` does not read Room entities directly.
- Notification scheduling will consume domain reminders through a dedicated interface; it must not be embedded in composables.

## Data safety

- `rawText` is a required database column and is never derived from `title`.
- The database intentionally has no `fallbackToDestructiveMigration()` call.
- History uses status transitions (`completed`, `cancelled`, etc.) instead of hard deletion.
- Every future schema change must include a Room migration and a migration test.

## Stable persisted values

Enums expose explicit lowercase `wireValue` strings matching the iOS Codable values. Kotlin enum names are not persisted, so refactoring a Kotlin symbol does not silently corrupt stored data.

## UI handoff point

`ui/LumeNoteApp.kt` is intentionally a replaceable shell. The product's data and parsing rules should remain stable when the final Android design reference arrives.

## Implemented after the foundation baseline

- Exact-alarm capability and notification-permission UX
- Boot-time reminder restoration and exact-alarm-permission change handling
- Reminder alarms, nag scheduling, notification actions, snooze, and stop/complete flows
- Natural-language quick entry with an editable confirmation flow
- DataStore-backed theme, language, and reminder-rule settings
- Today, Schedule, Records, Settings, detail, and editor Compose screens

## Still deferred

- Physical-device regression testing for alarm, notification, reboot, and permission behavior
- Visual polish and motion against a final Android design reference
- Release signing and store metadata
