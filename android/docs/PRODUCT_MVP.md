# LumeNote Android MVP

## Product promise

LumeNote is a local-first reminder tool. A user can type a natural sentence, verify the parsed time, and rely on the reminder surviving app restarts and device reboots.

The MVP optimizes for three qualities in this order:

1. Reminder delivery and user-data safety.
2. Familiar Android behavior and accessibility.
3. The calm, precise visual and motion qualities described by the Apple design reference.

## Navigation

The current iOS source is the behavioral reference and uses three top-level destinations:

- **Today**: execution center, quick input, overdue items, today's timeline, and completed items.
- **Schedule**: searchable future plan with importance filters and date grouping.
- **My**: stable entry point for Records and Settings.

Records and Settings are nested destinations. Android system Back always returns to the previous destination. The bottom navigation remains visible only on the three top-level destinations.

## MVP workflows

- Parse a Chinese or English reminder sentence into an editable draft.
- Create, inspect, edit, reschedule, complete, snooze, stop, cancel, and restore a reminder.
- Repeat daily, weekly, every two weeks, monthly, on weekdays, on weekends, or yearly.
- Deliver a notification with Complete, Snooze, and Stop actions.
- Restore future alarms after reboot, app update, time change, or time-zone change.
- Search and filter scheduled reminders.
- Review completed and cancelled history with basic completion metrics.
- Configure notifications, theme, language, sound, snooze duration, and nag count/interval.

## Explicit non-goals

- Accounts, cloud sync, collaboration, ads, subscriptions, and analytics are not part of the MVP.
- Holiday-aware recurrence is not exposed until a real regional calendar source exists.
- The app does not show a fake software-update result.
- Cancelling a reminder is a reversible status change, not a database delete.

## Design contract

- Use Material 3 navigation, permission flows, back behavior, date/time controls, and 48 dp minimum targets.
- Use the brand purple as an accent, not as the only color. Status and category colors remain semantically distinct.
- Prefer flat page bands and compact cards with an 8 dp radius. Do not nest cards.
- Actions respond immediately. State changes use short, interruptible spring motion; decorative motion is avoided.
- Content never sits behind the navigation bar, IME, display cutout, or gesture inset.
- Text supports system font scaling, TalkBack labels, dark mode, Simplified Chinese, Traditional Chinese, and English.

## Commercial extension boundary

Future paid capabilities must sit behind an entitlement interface. Reminder storage, alarm delivery, export, and existing local data remain independent of billing. No billing SDK or advertising identifier is included in the MVP.
