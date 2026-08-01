# Android Architecture

## Shape

The MVP remains one Gradle application module while keeping explicit package boundaries:

- `core/model`: platform-independent persisted concepts.
- `core/parser` and `core/time`: deterministic parsing and recurrence rules.
- `data/local`: Room schema and DAO.
- `data/preferences`: typed DataStore settings.
- `data`: repository interfaces and implementations.
- `reminder`: AlarmManager, notifications, receivers, and restoration.
- `ui`: Compose navigation, feature screens, reusable components, and ViewModels.

Feature modules can be extracted later without changing the domain or repository contracts.

## State and dependencies

- Room is the source of truth for reminders.
- DataStore is the source of truth for settings.
- ViewModels expose immutable `StateFlow` values and accept explicit user actions.
- Composables do not access Room, DataStore, AlarmManager, or NotificationManager directly.
- `AppContainer` owns process-scoped implementations. It is deliberately small and can be replaced by dependency injection when the project needs multiple build flavors or remote services.

## Reminder delivery

Saving an open reminder writes Room first, then asks `ReminderCoordinator` to schedule it. Alarm receivers read the current row again before showing a notification, so cancelled or completed reminders cannot be revived by stale intents.

Exact alarms are used when Android permits them. If exact access is unavailable, the scheduler degrades to an inexact idle-safe alarm and exposes that state in Settings. Boot, package replacement, clock, and time-zone broadcasts rebuild alarms from Room.

## Data guarantees

- No destructive Room migration fallback.
- Stable wire values are persisted instead of Kotlin enum names.
- Cancel is soft deletion and can be undone.
- Completing a recurring reminder preserves the completed occurrence and creates a new future row.
- Every schema change requires an exported schema and migration test.

## Future services

Cloud sync, backup providers, billing entitlements, and analytics attach through interfaces at the data/domain boundary. Core reminder delivery must continue to work when every optional service is absent or offline.
