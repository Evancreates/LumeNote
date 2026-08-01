import Foundation
import UserNotifications

enum ReminderRuleSettings {
    static let snoozeMinutesKey = "LumeNote.snoozeMinutes"
    static let normalNagCountKey = "LumeNote.normalNagCount"
    static let normalNagIntervalMinutesKey = "LumeNote.normalNagIntervalMinutes"
    static let importantNagCountKey = "LumeNote.importantNagCount"
    static let importantNagIntervalMinutesKey = "LumeNote.importantNagIntervalMinutes"
    static let soundOptionKey = "LumeNote.soundOption"

    static let defaultSnoozeMinutes = 10
    static let defaultNormalNagCount = 1
    static let defaultNormalNagIntervalMinutes = 5
    static let defaultImportantNagCount = 5
    static let defaultImportantNagIntervalMinutes = 5
    static let maximumNagCount = 5

    static var soundOption: ReminderSoundOption {
        ReminderSoundOption(rawValue: UserDefaults.standard.string(forKey: soundOptionKey) ?? "") ?? .systemDefault
    }

    static var snoozeMinutes: Int {
        storedInt(snoozeMinutesKey, defaultValue: defaultSnoozeMinutes)
    }

    static func nagCount(for importance: ReminderImportance) -> Int {
        switch importance {
        case .normal:
            storedInt(normalNagCountKey, defaultValue: defaultNormalNagCount)
        case .important:
            storedInt(importantNagCountKey, defaultValue: defaultImportantNagCount)
        }
    }

    static func nagIntervalMinutes(for importance: ReminderImportance) -> Int {
        switch importance {
        case .normal:
            storedInt(normalNagIntervalMinutesKey, defaultValue: defaultNormalNagIntervalMinutes)
        case .important:
            storedInt(importantNagIntervalMinutesKey, defaultValue: defaultImportantNagIntervalMinutes)
        }
    }

    private static func storedInt(_ key: String, defaultValue: Int) -> Int {
        let value = UserDefaults.standard.integer(forKey: key)
        return value > 0 ? value : defaultValue
    }
}

enum ReminderSoundOption: String, CaseIterable, Identifiable {
    case systemDefault
    case systemRingtone
    case silent

    var id: String { rawValue }

    var notificationSound: UNNotificationSound? {
        switch self {
        case .systemDefault:
            return .default
        case .systemRingtone:
            if #available(iOS 15.2, *) {
                return .defaultRingtone
            }
            return .default
        case .silent:
            return nil
        }
    }
}

@MainActor
final class NotificationScheduler {
    static let shared = NotificationScheduler()

    private let center = UNUserNotificationCenter.current()

    private init() {}

    func requestAuthorization(completion: (@Sendable (Bool) -> Void)? = nil) {
        center.requestAuthorization(options: [.alert, .badge, .sound]) { granted, _ in
            completion?(granted)
        }
    }

    func notificationSettings(completion: @escaping @Sendable (UNNotificationSettings) -> Void) {
        center.getNotificationSettings(completionHandler: completion)
    }

    func schedule(_ reminder: Reminder) {
        cancelNotifications(for: reminder.id)
        guard reminder.shouldScheduleNotifications else { return }

        let mainTitle = reminder.title.isEmpty ? reminder.rawText : reminder.title
        let sound = ReminderRuleSettings.soundOption.notificationSound
        scheduleNotification(
            identifier: identifier(for: reminder.id, suffix: "primary"),
            title: mainTitle,
            body: reminder.rawText,
            date: reminder.triggerTime,
            sound: sound
        )

        if let deadlineTime = reminder.deadlineTime,
           deadlineTime > .now,
           abs(deadlineTime.timeIntervalSince(reminder.triggerTime)) >= 60 {
            scheduleNotification(
                identifier: identifier(for: reminder.id, suffix: "deadline"),
                title: "\(mainTitle)截止",
                body: reminder.rawText,
                date: deadlineTime,
                sound: sound
            )
        }

        if reminder.remindBeforeMinutes > 0,
           reminder.eventTime == nil,
           reminder.deadlineTime == nil {
            let leadDate = Calendar.current.date(
                byAdding: .minute,
                value: -reminder.remindBeforeMinutes,
                to: reminder.triggerTime
            )
            if let leadDate, leadDate > .now {
                scheduleNotification(
                    identifier: identifier(for: reminder.id, suffix: "lead"),
                    title: mainTitle,
                    body: reminder.rawText,
                    date: leadDate,
                    sound: sound
                )
            }
        }

        let nagCount = ReminderRuleSettings.nagCount(for: reminder.importance)
        let nagInterval = ReminderRuleSettings.nagIntervalMinutes(for: reminder.importance)
        guard nagCount > 0, nagInterval > 0 else { return }

        for nagIndex in 1...nagCount {
            guard let nagDate = Calendar.current.date(
                byAdding: .minute,
                value: nagIndex * nagInterval,
                to: reminder.triggerTime
            ), nagDate > .now else {
                continue
            }

            scheduleNotification(
                identifier: identifier(for: reminder.id, suffix: "nag-\(nagIndex)"),
                title: mainTitle,
                body: reminder.rawText,
                date: nagDate,
                sound: sound
            )
        }
    }

    func cancelNotifications(for id: UUID) {
        center.removePendingNotificationRequests(withIdentifiers: identifiers(for: id))
        center.removeDeliveredNotifications(withIdentifiers: identifiers(for: id))
    }

    private func scheduleNotification(
        identifier: String,
        title: String,
        body: String,
        date: Date,
        sound: UNNotificationSound?
    ) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = sound
        content.categoryIdentifier = "LUMENOTE_REMINDER"

        let components = Calendar.current.dateComponents(
            [.year, .month, .day, .hour, .minute, .second],
            from: date
        )
        let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
        center.add(UNNotificationRequest(identifier: identifier, content: content, trigger: trigger))
    }

    private func identifier(for id: UUID, suffix: String) -> String {
        "lumenote.\(id.uuidString).\(suffix)"
    }

    private func identifiers(for id: UUID) -> [String] {
        let suffixes = ["primary", "lead", "deadline"] + (1...ReminderRuleSettings.maximumNagCount).map { "nag-\($0)" }
        return suffixes.map { identifier(for: id, suffix: $0) }
    }
}
