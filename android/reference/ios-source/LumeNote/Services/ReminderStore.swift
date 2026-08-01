import Foundation

@MainActor
final class ReminderStore: ObservableObject {
    @Published private(set) var reminders: [Reminder] = [] {
        didSet { save() }
    }

    private let storageKey = "LumeNote.reminders.v1"
    private let demoDataVersionKey = "LumeNote.demoDataVersion"
    private let currentDemoDataVersion = 4
    private let scheduler: NotificationScheduler

    init(scheduler: NotificationScheduler = .shared) {
        self.scheduler = scheduler
        load()
        if reminders.isEmpty {
            reminders = SampleReminders.make()
            ensureCurrentDemoData(force: true)
        } else {
            ensureCurrentDemoData()
        }
        repairInconsistentEventTimes()
        reminders.forEach { scheduler.schedule($0) }
    }

    var activeReminders: [Reminder] {
        reminders
            .filter { $0.status == .triggered || $0.status == .ready }
            .sorted { $0.triggerTime < $1.triggerTime }
    }

    var overdueReminders: [Reminder] {
        let startOfToday = Calendar.current.startOfDay(for: .now)
        return reminders
            .filter { $0.status == .overdue || ($0.isScheduled && $0.triggerTime < startOfToday) }
            .sorted { $0.triggerTime < $1.triggerTime }
    }

    var todayCompletedReminders: [Reminder] {
        reminders
            .filter {
                guard $0.status == .completed else { return false }
                return Calendar.current.isDate($0.completedAt ?? $0.triggerTime, inSameDayAs: .now)
            }
            .sorted { ($0.completedAt ?? $0.triggerTime) > ($1.completedAt ?? $1.triggerTime) }
    }

    var upcomingReminders: [Reminder] {
        reminders
            .filter { $0.isScheduled && $0.triggerTime > .now }
            .sorted { $0.triggerTime < $1.triggerTime }
    }

    var historyReminders: [Reminder] {
        reminders
            .filter(\.isHistoryItem)
            .sorted { $0.triggerTime > $1.triggerTime }
    }

    var completedCount: Int {
        reminders.filter { $0.status == .completed }.count
    }

    var completionRate: Int {
        guard !reminders.isEmpty else { return 0 }
        return Int((Double(completedCount) / Double(reminders.count) * 100).rounded())
    }

    func reminders(on date: Date) -> [Reminder] {
        reminders
            .filter { Calendar.current.isDate($0.triggerTime, inSameDayAs: date) }
            .sorted {
                if $0.statusSortRank == $1.statusSortRank {
                    return $0.triggerTime < $1.triggerTime
                }
                return $0.statusSortRank < $1.statusSortRank
            }
    }

    func reminder(id: UUID) -> Reminder? {
        reminders.first { $0.id == id }
    }

    @discardableResult
    func add(
        rawText: String,
        triggerTime: Date? = nil,
        eventTime: Date? = nil,
        deadlineTime: Date? = nil,
        title: String? = nil,
        category: ReminderCategory? = nil,
        importance: ReminderImportance? = nil,
        remindBeforeMinutes: Int? = nil,
        repeatRule: RepeatRule = .none,
        location: String? = nil
    ) -> Reminder? {
        let trimmed = rawText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let parsed = ReminderParser.parse(trimmed)

        let reminder = Reminder(
            rawText: trimmed,
            title: title ?? parsed.title,
            triggerTime: triggerTime ?? parsed.triggerTime,
            eventTime: eventTime ?? parsed.eventTime,
            deadlineTime: deadlineTime ?? parsed.deadlineTime,
            category: category ?? parsed.category,
            importance: importance ?? parsed.importance,
            status: .pending,
            location: location ?? parsed.location,
            remindBeforeMinutes: remindBeforeMinutes ?? parsed.remindBeforeMinutes,
            repeatRule: repeatRule
        )
        reminders.insert(reminder, at: 0)
        scheduler.schedule(reminder)
        return reminder
    }

    func update(_ reminder: Reminder) {
        guard let index = reminders.firstIndex(where: { $0.id == reminder.id }) else { return }
        var updated = reminder
        updated.updatedAt = .now
        reminders[index] = updated
        if updated.shouldScheduleNotifications {
            scheduler.schedule(updated)
        } else {
            scheduler.cancelNotifications(for: updated.id)
        }
    }

    func complete(_ id: UUID) {
        mutate(id) { reminder in
            reminder.status = .completed
            reminder.completedAt = .now
            reminder.updatedAt = .now
        }
        scheduler.cancelNotifications(for: id)
    }

    func snooze(_ id: UUID, minutes: Int = ReminderRuleSettings.snoozeMinutes) {
        mutate(id) { reminder in
            reminder.status = .pending
            reminder.nagCount = 0
            reminder.triggerTime = Calendar.current.date(byAdding: .minute, value: minutes, to: .now) ?? .now
            reminder.updatedAt = .now
        }
        if let reminder = reminder(id: id) {
            scheduler.schedule(reminder)
        }
    }

    func stop(_ id: UUID) {
        mutate(id) { reminder in
            reminder.status = .acknowledged
            reminder.acknowledgedAt = .now
            reminder.updatedAt = .now
        }
        scheduler.cancelNotifications(for: id)
    }

    func cancel(_ id: UUID) {
        mutate(id) { reminder in
            reminder.status = .cancelled
            reminder.updatedAt = .now
        }
        scheduler.cancelNotifications(for: id)
    }

    func reschedule(_ source: Reminder, triggerTime: Date, importance: ReminderImportance? = nil) {
        let reminder = Reminder(
            rawText: source.rawText,
            title: source.title,
            triggerTime: triggerTime,
            eventTime: nil,
            deadlineTime: nil,
            category: source.category,
            importance: importance ?? source.importance,
            status: .pending,
            location: source.location,
            remindBeforeMinutes: source.remindBeforeMinutes,
            repeatRule: source.repeatRule
        )
        reminders.insert(reminder, at: 0)
        scheduler.schedule(reminder)
    }

    func reactivate(
        _ id: UUID,
        title: String,
        triggerTime: Date,
        category: ReminderCategory,
        importance: ReminderImportance,
        remindBeforeMinutes: Int,
        repeatRule: RepeatRule,
        location: String?
    ) {
        mutate(id) { reminder in
            reminder.title = title
            reminder.triggerTime = triggerTime
            reminder.category = category
            reminder.importance = importance
            reminder.remindBeforeMinutes = remindBeforeMinutes
            reminder.repeatRule = repeatRule
            reminder.location = location
            reminder.status = .pending
            reminder.nagCount = 0
            reminder.acknowledgedAt = nil
            reminder.completedAt = nil
            reminder.updatedAt = .now
        }
        if let reminder = reminder(id: id) {
            scheduler.schedule(reminder)
        }
    }

    func toggleImportance(_ id: UUID) {
        guard let index = reminders.firstIndex(where: { $0.id == id }) else { return }
        reminders[index].importance = reminders[index].importance == .important ? .normal : .important
        reminders[index].updatedAt = .now
        let updated = reminders[index]
        if updated.shouldScheduleNotifications {
            scheduler.schedule(updated)
        }
    }

    func delete(_ id: UUID) {
        reminders.removeAll { $0.id == id }
        scheduler.cancelNotifications(for: id)
    }

    func refreshDueStates() {
        let now = Date()
        var overdueIDs: [UUID] = []
        for index in reminders.indices {
            guard reminders[index].isScheduled || reminders[index].status == .triggered else { continue }
            guard reminders[index].triggerTime <= now else { continue }

            let count = ReminderRuleSettings.nagCount(for: reminders[index].importance)
            let interval = ReminderRuleSettings.nagIntervalMinutes(for: reminders[index].importance)
            let overdueTime = Calendar.current.date(
                byAdding: .minute,
                value: max(count, 1) * max(interval, 1),
                to: reminders[index].triggerTime
            ) ?? reminders[index].triggerTime

            if now > overdueTime {
                reminders[index].status = .overdue
                reminders[index].updatedAt = now
                overdueIDs.append(reminders[index].id)
            } else if reminders[index].isScheduled {
                reminders[index].status = .triggered
                reminders[index].updatedAt = now
            }
        }
        overdueIDs.forEach { scheduler.cancelNotifications(for: $0) }
    }

    func resetToSamples() {
        reminders.forEach { scheduler.cancelNotifications(for: $0.id) }
        reminders = SampleReminders.make()
        ensureCurrentDemoData(force: true)
        reminders.forEach { scheduler.schedule($0) }
    }

    func exportJSONString() -> String {
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        encoder.dateEncodingStrategy = .iso8601
        guard let data = try? encoder.encode(reminders),
              let string = String(data: data, encoding: .utf8) else {
            return "[]"
        }
        return string
    }

    private func mutate(_ id: UUID, body: (inout Reminder) -> Void) {
        guard let index = reminders.firstIndex(where: { $0.id == id }) else { return }
        body(&reminders[index])
    }

    private func load() {
        guard let data = UserDefaults.standard.data(forKey: storageKey) else { return }
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        reminders = (try? decoder.decode([Reminder].self, from: data)) ?? []
    }

    private func save() {
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        guard let data = try? encoder.encode(reminders) else { return }
        UserDefaults.standard.set(data, forKey: storageKey)
    }

    private func ensureCurrentDemoData(force: Bool = false) {
        let demoReminders = SampleReminders.activePreviewAdditions() + SampleReminders.schedulePreviewAdditions()
        let demoRawTexts = Set(demoReminders.map(\.rawText))
        let storedVersion = UserDefaults.standard.integer(forKey: demoDataVersionKey)
        let hasExistingPreviewData = reminders.contains { demoRawTexts.contains($0.rawText) }

        guard force || storedVersion < currentDemoDataVersion || hasExistingPreviewData else { return }

        reminders.removeAll { demoRawTexts.contains($0.rawText) }
        reminders.insert(contentsOf: demoReminders, at: 0)

        if force || storedVersion < currentDemoDataVersion {
            UserDefaults.standard.set(currentDemoDataVersion, forKey: demoDataVersionKey)
        }
    }

    private func repairInconsistentEventTimes() {
        var repaired = reminders
        var didRepair = false
        let calendar = Calendar.current

        for index in repaired.indices {
            guard let eventTime = repaired[index].eventTime,
                  eventTime < repaired[index].triggerTime,
                  repaired[index].isScheduled else {
                continue
            }

            let triggerComponents = calendar.dateComponents([.hour, .minute], from: repaired[index].triggerTime)
            let eventComponents = calendar.dateComponents([.hour, .minute], from: eventTime)
            let gap = repaired[index].triggerTime.timeIntervalSince(eventTime)

            if triggerComponents.hour == eventComponents.hour,
               triggerComponents.minute == eventComponents.minute,
               gap <= 2 * 24 * 60 * 60 {
                repaired[index].eventTime = repaired[index].triggerTime
                repaired[index].updatedAt = .now
                didRepair = true
            }
        }

        if didRepair {
            reminders = repaired
        }
    }
}

struct ReminderParseResult {
    let rawText: String
    let title: String
    let triggerTime: Date
    let eventTime: Date?
    let deadlineTime: Date?
    let category: ReminderCategory
    let importance: ReminderImportance
    let remindBeforeMinutes: Int
    let location: String?
}

enum ReminderParser {
    static func parse(_ rawText: String, referenceDate: Date = .now) -> ReminderParseResult {
        let trimmed = rawText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            let fallback = fallbackDate(referenceDate: referenceDate)
            return ReminderParseResult(
                rawText: rawText,
                title: "新的提醒",
                triggerTime: fallback,
                eventTime: nil,
                deadlineTime: nil,
                category: .other,
                importance: .normal,
                remindBeforeMinutes: 0,
                location: nil
            )
        }

        let candidates = timeCandidates(in: trimmed, referenceDate: referenceDate)
        let category = category(from: trimmed)
        let importance: ReminderImportance = containsAny(trimmed, ["重要", "紧急", "急", "必须", "务必"]) ? .important : .normal
        let leadRule = leadRule(in: trimmed)
        let reminderCandidate = candidates.first { $0.isReminderContext }
        let deadlineCandidate = candidates.first { $0.isDeadlineContext }
        let eventCandidate = candidates.first { !$0.isReminderContext } ?? candidates.first

        let triggerTime: Date
        let eventTime: Date?
        let deadlineTime: Date?

        if let leadRule, let eventCandidate {
            let eventDate = normalizedFutureDate(eventCandidate.date, referenceDate: referenceDate)
            triggerTime = leadRule.triggerDate(relativeTo: eventDate, referenceDate: referenceDate)
            eventTime = eventDate
            deadlineTime = eventCandidate.isDeadlineContext ? eventDate : nil
        } else if let reminderCandidate {
            let reminderDate = normalizedFutureDate(reminderCandidate.date, referenceDate: referenceDate)
            let deadlineDate = deadlineCandidate.map { normalizedFutureDate($0.date, referenceDate: referenceDate) }
            triggerTime = reminderDate
            deadlineTime = deadlineCandidate?.date == reminderCandidate.date ? nil : deadlineDate
            eventTime = deadlineCandidate == nil && !reminderCandidate.isDeadlineContext ? reminderDate : nil
        } else if let deadlineCandidate {
            let deadlineDate = normalizedFutureDate(deadlineCandidate.date, referenceDate: referenceDate)
            triggerTime = deadlineDate
            eventTime = nil
            deadlineTime = deadlineDate
        } else if let eventCandidate {
            triggerTime = normalizedFutureDate(eventCandidate.date, referenceDate: referenceDate)
            eventTime = nil
            deadlineTime = nil
        } else {
            triggerTime = fallbackDate(referenceDate: referenceDate)
            eventTime = nil
            deadlineTime = nil
        }

        let normalizedTriggerTime = normalizedTriggerDate(
            triggerTime,
            eventTime: eventTime,
            referenceDate: referenceDate
        )
        let remindBeforeMinutes: Int
        if leadRule != nil, let eventTime {
            remindBeforeMinutes = max(Int(eventTime.timeIntervalSince(normalizedTriggerTime) / 60), 0)
        } else {
            remindBeforeMinutes = leadRule.map { max($0.offsetSeconds / 60, 0) } ?? 0
        }

        return ReminderParseResult(
            rawText: trimmed,
            title: title(from: trimmed, category: category),
            triggerTime: normalizedTriggerTime,
            eventTime: eventTime,
            deadlineTime: deadlineTime,
            category: category,
            importance: importance,
            remindBeforeMinutes: remindBeforeMinutes,
            location: location(from: trimmed)
        )
    }

    static func title(from rawText: String) -> String {
        title(from: rawText, category: category(from: rawText))
    }

    static func triggerTime(from rawText: String) -> Date {
        parse(rawText).triggerTime
    }

    private struct TimeCandidate: Equatable {
        let date: Date
        let range: NSRange
        let text: String
        let context: String

        var isReminderContext: Bool {
            ReminderParser.containsAny(context, ["提醒", "通知", "叫我", "喊我", "记得", "記得", "remind"])
        }

        var isDeadlineContext: Bool {
            ReminderParser.containsAny(context, ["之前", "以前", "前要", "前交", "截止", "期限", "到期", "due"])
        }
    }

    private struct LeadRule {
        let offsetSeconds: Int
        let preferredHour: Int?
        let preferredMinute: Int?

        func triggerDate(relativeTo eventDate: Date, referenceDate: Date) -> Date {
            let calendar = Calendar.current
            let shiftedDate = calendar.date(byAdding: .second, value: -offsetSeconds, to: eventDate) ?? eventDate
            guard let preferredHour else {
                return max(shiftedDate, referenceDate)
            }
            return calendar.date(
                bySettingHour: preferredHour,
                minute: preferredMinute ?? 0,
                second: 0,
                of: shiftedDate
            ) ?? shiftedDate
        }
    }

    private static func timeCandidates(in text: String, referenceDate: Date) -> [TimeCandidate] {
        var candidates: [TimeCandidate] = []
        candidates.append(contentsOf: numericColonTimes(in: text, referenceDate: referenceDate))
        candidates.append(contentsOf: chineseClockTimes(in: text, referenceDate: referenceDate))
        candidates.append(contentsOf: periodTimes(in: text, referenceDate: referenceDate))
        candidates.append(contentsOf: dateOnlyTimes(in: text, referenceDate: referenceDate))
        return candidates
            .sorted { $0.range.location < $1.range.location }
            .reduce(into: []) { result, candidate in
                if !result.contains(where: { abs($0.date.timeIntervalSince(candidate.date)) < 60 && intersects($0.range, candidate.range) }) {
                    result.append(candidate)
                }
            }
    }

    private static func numericColonTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        matches(pattern: #"(\d{1,2}):(\d{2})"#, in: text).compactMap { match in
            guard let hour = intCapture(match, at: 1, in: text),
                  let minute = intCapture(match, at: 2, in: text),
                  (0...23).contains(hour),
                  (0...59).contains(minute) else {
                return nil
            }
            let context = contextAround(match.range, in: text)
            return candidate(
                hour: hourWithPeriod(hour, context: context),
                minute: minute,
                second: 0,
                match: match,
                text: text,
                referenceDate: referenceDate
            )
        }
    }

    private static func chineseClockTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        let pattern = #"([零〇一二两兩三四五六七八九十\d]{1,3})\s*(?:点|點|时|時)(?:钟|鐘)?\s*(半|一刻|三刻|[零〇一二两兩三四五六七八九十\d]{1,3}\s*分?)?"#
        return matches(pattern: pattern, in: text).compactMap { match in
            guard let hourText = stringCapture(match, at: 1, in: text),
                  var hour = chineseNumber(hourText) else {
                return nil
            }
            var minute = 0
            if let minuteText = stringCapture(match, at: 2, in: text)?.replacingOccurrences(of: "分", with: "") {
                if minuteText == "半" {
                    minute = 30
                } else if minuteText == "一刻" {
                    minute = 15
                } else if minuteText == "三刻" {
                    minute = 45
                } else {
                    minute = chineseNumber(minuteText) ?? 0
                }
            }
            let context = contextAround(match.range, in: text)
            hour = hourWithPeriod(hour, context: context)
            guard (0...23).contains(hour), (0...59).contains(minute) else { return nil }
            return candidate(hour: hour, minute: minute, second: 0, match: match, text: text, referenceDate: referenceDate)
        }
    }

    private static func periodTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        let pattern = #"(早上|上午|中午|午前|下午|晚上|今晚|明早|明晚|傍晚|晚间|晚間)(?:之前|以前|前|左右)?"#
        return matches(pattern: pattern, in: text).compactMap { match in
            guard !hasExplicitClockImmediatelyAfter(match.range, in: text) else {
                return nil
            }
            let context = contextAround(match.range, in: text)
            guard containsAny(context, ["之前", "以前", "截止", "前要", "前交", "提醒", "通知", "叫我", "喊我", "记得", "記得"])
                    || hasDateExpression(in: context)
                    || hasDateExpression(in: text) else {
                return nil
            }
            guard let period = stringCapture(match, at: 1, in: text) else { return nil }
            let hour = defaultHour(forPeriod: period)
            return candidate(hour: hour, minute: 0, second: 0, match: match, text: text, referenceDate: referenceDate)
        }
    }

    private static func dateOnlyTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        explicitDateOnlyTimes(in: text, referenceDate: referenceDate)
            + weekdayOnlyTimes(in: text, referenceDate: referenceDate)
            + relativeDayOnlyTimes(in: text, referenceDate: referenceDate)
    }

    private static func explicitDateOnlyTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        let pattern = #"(?:(\d{4})\s*年)?\s*(\d{1,2})\s*月\s*(\d{1,2})\s*(?:日|号|號)?"#
        return matches(pattern: pattern, in: text).compactMap { match in
            guard !hasExplicitClockOrPeriodImmediatelyAfter(match.range, in: text),
                  let date = explicitDate(from: match, in: text, referenceDate: referenceDate) else {
                return nil
            }
            let fullDate = Calendar.current.date(bySettingHour: 9, minute: 0, second: 0, of: date) ?? date
            return TimeCandidate(
                date: fullDate,
                range: match.range,
                text: nsString(text).substring(with: match.range),
                context: contextAround(match.range, in: text)
            )
        }
    }

    private static func weekdayOnlyTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        weekdayMatches(in: text, referenceDate: referenceDate).compactMap { expression in
            guard !hasExplicitClockOrPeriodImmediatelyAfter(expression.range, in: text) else {
                return nil
            }
            let today = Calendar.current.startOfDay(for: referenceDate)
            let day = Calendar.current.date(byAdding: .day, value: expression.offset, to: today) ?? today
            let date = Calendar.current.date(bySettingHour: 9, minute: 0, second: 0, of: day) ?? day
            return TimeCandidate(
                date: date,
                range: expression.range,
                text: nsString(text).substring(with: expression.range),
                context: contextAround(expression.range, in: text)
            )
        }
    }

    private static func relativeDayOnlyTimes(in text: String, referenceDate: Date) -> [TimeCandidate] {
        let pattern = #"(大后天|大後天|后天|後天|明天|今天|今晚|今早|今日)"#
        return matches(pattern: pattern, in: text).compactMap { match in
            guard !hasExplicitClockOrPeriodImmediatelyAfter(match.range, in: text) else {
                return nil
            }
            let day = baseDay(for: contextAround(match.range, in: text), fallbackText: text, referenceDate: referenceDate)
            let date = Calendar.current.date(bySettingHour: 9, minute: 0, second: 0, of: day) ?? day
            return TimeCandidate(
                date: date,
                range: match.range,
                text: nsString(text).substring(with: match.range),
                context: contextAround(match.range, in: text)
            )
        }
    }

    private static func hasExplicitClockImmediatelyAfter(_ range: NSRange, in text: String) -> Bool {
        let string = nsString(text)
        let start = range.location + range.length
        guard start < string.length else { return false }
        let length = min(12, string.length - start)
        let tail = string.substring(with: NSRange(location: start, length: length))
        let pattern = #"^\s*(?:\d{1,2}:\d{2}|[零〇一二两兩三四五六七八九十\d]{1,3}\s*(?:点|點|时|時))"#
        return !matches(pattern: pattern, in: tail).isEmpty
    }

    private static func hasExplicitClockOrPeriodImmediatelyAfter(_ range: NSRange, in text: String) -> Bool {
        let string = nsString(text)
        let start = range.location + range.length
        guard start < string.length else { return false }
        let length = min(16, string.length - start)
        let tail = string.substring(with: NSRange(location: start, length: length))
        let pattern = #"^\s*(?:的|在)?\s*(?:\d{1,2}:\d{2}|[零〇一二两兩三四五六七八九十\d]{1,3}\s*(?:点|點|时|時)|早上|上午|中午|午前|下午|晚上|今晚|明早|明晚|傍晚|晚间|晚間)"#
        return !matches(pattern: pattern, in: tail).isEmpty
    }

    private static func defaultHour(forPeriod period: String) -> Int {
        switch period {
        case "早上", "上午", "明早":
            6
        case "中午", "午前":
            12
        case "下午":
            15
        case "晚上", "今晚", "明晚", "傍晚", "晚间", "晚間":
            18
        default:
            9
        }
    }

    private static func hasDateExpression(in text: String) -> Bool {
        explicitDate(in: text, referenceDate: .now) != nil
            || weekdayOffset(in: text, referenceDate: .now) != nil
            || containsAny(text, ["大后天", "大後天", "后天", "後天", "明天", "今天", "今晚", "今早", "今日"])
    }

    private static func candidate(
        hour: Int,
        minute: Int,
        second: Int,
        match: NSTextCheckingResult,
        text: String,
        referenceDate: Date
    ) -> TimeCandidate {
        let context = contextAround(match.range, in: text)
        let day = baseDay(for: context, fallbackText: text, referenceDate: referenceDate)
        let date = Calendar.current.date(bySettingHour: hour, minute: minute, second: second, of: day) ?? day
        let raw = nsString(text).substring(with: match.range)
        return TimeCandidate(date: date, range: match.range, text: raw, context: context)
    }

    private static func baseDay(for context: String, fallbackText: String, referenceDate: Date) -> Date {
        let offset: Int
        let lower = "\(context) \(fallbackText)".lowercased()
        if let explicitDate = explicitDate(in: context, referenceDate: referenceDate) ?? explicitDate(in: fallbackText, referenceDate: referenceDate) {
            return explicitDate
        } else if let weekdayOffset = weekdayOffset(in: context, referenceDate: referenceDate) ?? weekdayOffset(in: fallbackText, referenceDate: referenceDate) {
            let today = Calendar.current.startOfDay(for: referenceDate)
            return Calendar.current.date(byAdding: .day, value: weekdayOffset, to: today) ?? today
        } else if containsAny(context, ["大后天", "大後天"]) {
            offset = 3
        } else if containsAny(context, ["后天", "後天"]) {
            offset = 2
        } else if containsAny(context, ["明天", "明早", "明晚"]) || lower.contains("tomorrow") {
            offset = 1
        } else if containsAny(context, ["昨天", "昨日"]) {
            offset = -1
        } else if containsAny(context, ["前天"]) {
            offset = -2
        } else if containsAny(context, ["今天", "今晚", "今早", "今日"]) || lower.contains("today") {
            offset = 0
        } else {
            offset = globalDayOffset(in: fallbackText)
        }
        let today = Calendar.current.startOfDay(for: referenceDate)
        return Calendar.current.date(byAdding: .day, value: offset, to: today) ?? today
    }

    private static func globalDayOffset(in text: String) -> Int {
        if containsAny(text, ["大后天", "大後天"]) { return 3 }
        if containsAny(text, ["后天", "後天"]) { return 2 }
        if containsAny(text, ["明天", "明早", "明晚"]) { return 1 }
        if containsAny(text, ["昨天", "昨日"]) { return -1 }
        if containsAny(text, ["前天"]) { return -2 }
        return 0
    }

    private static func explicitDate(in text: String, referenceDate: Date) -> Date? {
        guard let match = matches(pattern: #"(?:(\d{4})\s*年)?\s*(\d{1,2})\s*月\s*(\d{1,2})\s*(?:日|号|號)?"#, in: text).first else {
            return nil
        }
        return explicitDate(from: match, in: text, referenceDate: referenceDate)
    }

    private static func explicitDate(from match: NSTextCheckingResult, in text: String, referenceDate: Date) -> Date? {
        guard let month = intCapture(match, at: 2, in: text),
              let day = intCapture(match, at: 3, in: text),
              (1...12).contains(month),
              (1...31).contains(day) else {
            return nil
        }
        let calendar = Calendar.current
        let currentYear = calendar.component(.year, from: referenceDate)
        let year = intCapture(match, at: 1, in: text) ?? currentYear
        var components = DateComponents()
        components.calendar = calendar
        components.year = year
        components.month = month
        components.day = day
        guard let date = calendar.date(from: components) else { return nil }
        if date < calendar.startOfDay(for: referenceDate), intCapture(match, at: 1, in: text) == nil {
            components.year = year + 1
            return calendar.date(from: components)
        }
        return date
    }

    private static func weekdayOffset(in text: String, referenceDate: Date) -> Int? {
        weekdayMatches(in: text, referenceDate: referenceDate).first?.offset
    }

    private struct WeekdayExpression {
        let offset: Int
        let range: NSRange
    }

    private static func weekdayMatches(in text: String, referenceDate: Date) -> [WeekdayExpression] {
        let pattern = #"(?:(下周|下週|下个周|下個周|下星期|下个星期|下個星期|下礼拜|下禮拜|本周|本週|这周|這週|本星期|这星期|這星期|本礼拜|本禮拜)\s*(?:周|週|星期|礼拜|禮拜)?\s*([一二三四五六日天])|(?:周|週|星期|礼拜|禮拜)\s*([一二三四五六日天]))"#
        return matches(pattern: pattern, in: text).compactMap { match in
            let prefix = stringCapture(match, at: 1, in: text)
            let dayText = stringCapture(match, at: 2, in: text) ?? stringCapture(match, at: 3, in: text)
            guard let dayText, let offset = weekdayOffset(prefix: prefix, dayText: dayText, referenceDate: referenceDate) else {
                return nil
            }
            return WeekdayExpression(offset: offset, range: match.range)
        }
    }

    private static func weekdayOffset(prefix: String?, dayText: String, referenceDate: Date) -> Int? {
        let targetWeekday: Int
        switch dayText {
        case "日", "天": targetWeekday = 1
        case "一": targetWeekday = 2
        case "二": targetWeekday = 3
        case "三": targetWeekday = 4
        case "四": targetWeekday = 5
        case "五": targetWeekday = 6
        case "六": targetWeekday = 7
        default: return nil
        }
        let calendar = Calendar.current
        let today = calendar.startOfDay(for: referenceDate)
        if let prefix {
            guard let weekStart = mondayWeekStart(for: today, calendar: calendar) else { return nil }
            let weekOffset = prefix.contains("下") ? 7 : 0
            guard let base = calendar.date(byAdding: .day, value: weekOffset, to: weekStart),
                  let targetDate = calendar.date(byAdding: .day, value: mondayBasedIndex(for: targetWeekday), to: base) else {
                return nil
            }
            return calendar.dateComponents([.day], from: today, to: targetDate).day
        }
        let currentWeekday = calendar.component(.weekday, from: referenceDate)
        return (targetWeekday - currentWeekday + 7) % 7
    }

    private static func mondayBasedIndex(for appleWeekday: Int) -> Int {
        switch appleWeekday {
        case 2: 0
        case 3: 1
        case 4: 2
        case 5: 3
        case 6: 4
        case 7: 5
        default: 6
        }
    }

    private static func mondayWeekStart(for date: Date, calendar: Calendar) -> Date? {
        let weekday = calendar.component(.weekday, from: date)
        let daysFromMonday = (weekday + 5) % 7
        return calendar.date(byAdding: .day, value: -daysFromMonday, to: calendar.startOfDay(for: date))
    }

    private static func hourWithPeriod(_ hour: Int, context: String) -> Int {
        guard (0...23).contains(hour) else { return hour }
        if containsAny(context, ["下午", "晚上", "今晚", "傍晚", "晚间", "pm"]) {
            if hour == 12 {
                return containsAny(context, ["晚上", "今晚", "晚间"]) ? 0 : 12
            }
            if hour < 12 {
                return hour + 12
            }
        }
        if containsAny(context, ["中午"]) && hour < 11 {
            return hour + 12
        }
        if containsAny(context, ["凌晨"]) && hour == 12 {
            return 0
        }
        return hour
    }

    private static func leadRule(in text: String) -> LeadRule? {
        if let match = matches(
            pattern: #"(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d]+)\s*(?:天|日)(?:的|在)?\s*(早上|上午|中午|午前|下午|晚上|傍晚|晚间|晚間)?"#,
            in: text
        ).first,
           let amountText = stringCapture(match, at: 1, in: text) {
            let days = max(chineseNumber(amountText) ?? 1, 1)
            let period = stringCapture(match, at: 2, in: text)
            return LeadRule(
                offsetSeconds: days * 24 * 60 * 60,
                preferredHour: period.map { defaultHour(forPeriod: $0) },
                preferredMinute: period == nil ? nil : 0
            )
        }

        let patterns = [
            #"(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(?:个|個)?\s*(小时|小時|钟头|鐘頭)"#,
            #"(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(分钟|分鐘|分)"#,
            #"(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(刻钟|刻鐘)"#
        ]
        for pattern in patterns {
            guard let match = matches(pattern: pattern, in: text).first,
                  let amountText = stringCapture(match, at: 1, in: text),
                  let unit = stringCapture(match, at: 2, in: text) else {
                continue
            }
            let seconds: Int
            if unit.contains("小时") || unit.contains("小時") || unit.contains("钟头") || unit.contains("鐘頭") {
                seconds = amountText == "半" ? 30 * 60 : (chineseNumber(amountText) ?? 1) * 60 * 60
            } else if unit.contains("刻") {
                seconds = (chineseNumber(amountText) ?? 1) * 15 * 60
            } else {
                seconds = amountText == "半" ? 30 : (chineseNumber(amountText) ?? 1) * 60
            }
            return LeadRule(offsetSeconds: max(seconds, 1), preferredHour: nil, preferredMinute: nil)
        }

        if containsAny(text, ["提前半个小时", "提前半個小時", "提前半小时", "提前半小時"]) {
            return LeadRule(offsetSeconds: 30 * 60, preferredHour: nil, preferredMinute: nil)
        }
        if containsAny(text, ["提前一刻钟", "提前1刻钟", "提前一刻鐘"]) {
            return LeadRule(offsetSeconds: 15 * 60, preferredHour: nil, preferredMinute: nil)
        }
        if containsAny(text, ["提前半分钟", "提前半分鐘"]) {
            return LeadRule(offsetSeconds: 30, preferredHour: nil, preferredMinute: nil)
        }
        return nil
    }

    private static func title(from rawText: String, category: ReminderCategory) -> String {
        let text = rawText.trimmingCharacters(in: .whitespacesAndNewlines)
        switch category {
        case .meeting:
            if containsAny(text, ["重要"]) && containsAny(text, ["会议", "會議", "开会", "開會"]) {
                return "重要会议"
            }
            if let name = capture(#"(?:和|与|與)\s*([^，,。]+?)\s*(?:开会|開會|会议|會議)"#, in: text) {
                return "与 \(name) 开会"
            }
            if containsAny(text, ["评审", "評審"]) { return "评审会议" }
            return "会议"
        case .work:
            if containsAny(text, ["报告", "報告"]) {
                return containsAny(text, ["提交"]) ? "提交报告" : "交报告"
            }
            if containsAny(text, ["项目", "專案"]) { return "项目任务" }
            return "工作任务"
        case .businessTrip:
            if let place = capture(#"(?:去|到|飞往|飛往)\s*([^，,。]+?)(?:出差|开会|開會|工作|办事|辦事|提前|提醒|通知|$)"#, in: text), !place.isEmpty {
                return "\(place)出差"
            }
            if containsAny(text, ["上海", "纽约", "紐約", "北京", "深圳", "广州", "廣州"]) {
                return "出差安排"
            }
            return "出差安排"
        case .travel:
            if let place = capture(#"去\s*([^，,。]*?)(?:旅游|旅行|出差)"#, in: text), !place.isEmpty {
                return text.contains("出发") || text.contains("出發") ? "\(place)旅游出发" : "\(place)旅游"
            }
            if containsAny(text, ["出差"]) { return "出差安排" }
            if containsAny(text, ["出发", "出發"]) { return "出发提醒" }
            return "旅行安排"
        case .appointment:
            if containsAny(text, ["见面", "見面", "会面", "會面"]) { return "见面" }
            if containsAny(text, ["面试", "面試"]) { return "面试" }
            if containsAny(text, ["牙医", "牙醫"]) { return "牙医预约" }
            if containsAny(text, ["约见", "約見", "见客户", "見客戶"]) { return "约见" }
            return "预约"
        case .finance:
            if containsAny(text, ["租金"]) { return "交租金" }
            if containsAny(text, ["还款", "還款"]) { return "还款" }
            return "付款提醒"
        case .health:
            if containsAny(text, ["健身"]) { return "健身" }
            if containsAny(text, ["吃药", "吃藥"]) { return "吃药" }
            if containsAny(text, ["体检", "體檢"]) { return "体检" }
            return "健康提醒"
        case .personal:
            if containsAny(text, ["妈妈", "媽媽"]) { return "给妈妈打电话" }
            if containsAny(text, ["生日"]) { return "生日提醒" }
            return cleanedFallbackTitle(text)
        case .other:
            if containsAny(text, ["球赛", "球賽", "比赛", "比賽"]) {
                return containsAny(text, ["重要"]) ? "重要球赛" : "看球赛"
            }
            return cleanedFallbackTitle(text)
        }
    }

    private static func category(from text: String) -> ReminderCategory {
        if containsAny(text, ["出差"]) { return .businessTrip }
        if containsAny(text, ["去", "到", "飞往", "飛往"])
            && containsAny(text, ["工作", "客户", "客戶", "办事", "辦事", "拜访", "拜訪"]) {
            return .businessTrip
        }
        if containsAny(text, ["会议", "會議", "开会", "開會", "评审", "評審", "同步"]) { return .meeting }
        if containsAny(text, ["报告", "報告", "项目", "專案", "工作", "提交", "交付", "截止"]) { return .work }
        if containsAny(text, ["约见", "約見", "见面", "見面", "会面", "會面", "面试", "面試", "预约", "預約", "牙医", "牙醫", "客户", "客戶"]) { return .appointment }
        if containsAny(text, ["旅游", "旅行", "出发", "出發", "航班", "机票", "機票", "酒店"])
            || containsAny(text, ["去上海", "去纽约", "去紐約", "去北京", "去深圳", "去广州", "去廣州"]) {
            return .travel
        }
        if containsAny(text, ["租金", "付款", "缴费", "繳費", "还款", "還款", "发票", "發票"]) { return .finance }
        if containsAny(text, ["健身", "吃药", "吃藥", "医院", "醫院", "体检", "體檢"]) { return .health }
        if containsAny(text, ["妈妈", "媽媽", "家里", "家裡", "生日", "午餐", "晚餐"]) { return .personal }
        return .other
    }

    private static func location(from text: String) -> String? {
        if let location = capture(#"(?:地点|地點|在|从|從)\s*([^，,。]+?)(?:出发|出發|提醒|$)"#, in: text) {
            let cleaned = location.trimmingCharacters(in: .whitespacesAndNewlines)
            return cleaned.isEmpty ? nil : cleaned
        }
        return nil
    }

    private static func cleanedFallbackTitle(_ text: String) -> String {
        var cleaned = text
        let replacements = [
            "麻烦你", "麻煩你", "请", "請", "帮我", "幫我", "记得", "記得", "提醒我", "通知我",
            "我打算", "我想", "我要", "我今天", "我明天", "我后天", "我後天", "今天", "明天", "后天", "後天",
            "有一个", "有一個", "一个", "一個", "开始完成", "開始完成"
        ]
        for replacement in replacements {
            cleaned = cleaned.replacingOccurrences(of: replacement, with: "")
        }
        cleaned = cleaned.replacingOccurrences(of: #"(\d{1,2}:\d{2})"#, with: "", options: .regularExpression)
        cleaned = cleaned.replacingOccurrences(of: #"([零〇一二两兩三四五六七八九十\d]{1,3})\s*(点|點|时|時)(钟|鐘)?(半|一刻|三刻|[零〇一二两兩三四五六七八九十\d]{1,3}\s*分?)?"#, with: "", options: .regularExpression)
        cleaned = cleaned
            .replacingOccurrences(of: "，", with: " ")
            .replacingOccurrences(of: ",", with: " ")
            .replacingOccurrences(of: "。", with: " ")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        if cleaned.count > 12 {
            return String(cleaned.prefix(12))
        }
        return cleaned.isEmpty ? "新的提醒" : cleaned
    }

    private static func normalizedFutureDate(_ date: Date, referenceDate: Date) -> Date {
        if date > referenceDate { return date }
        guard Calendar.current.isDate(date, inSameDayAs: referenceDate) else { return date }
        return Calendar.current.date(byAdding: .day, value: 1, to: date) ?? date
    }

    private static func normalizedTriggerDate(_ date: Date, eventTime: Date?, referenceDate: Date) -> Date {
        if let eventTime, eventTime > referenceDate, date < referenceDate {
            return Calendar.current.date(byAdding: .minute, value: 1, to: referenceDate) ?? referenceDate
        }
        return normalizedFutureDate(date, referenceDate: referenceDate)
    }

    private static func fallbackDate(referenceDate: Date) -> Date {
        Calendar.current.date(byAdding: .hour, value: 1, to: referenceDate) ?? referenceDate
    }

    private static func matches(pattern: String, in text: String) -> [NSTextCheckingResult] {
        guard let expression = try? NSRegularExpression(pattern: pattern, options: [.caseInsensitive]) else { return [] }
        return expression.matches(in: text, range: NSRange(location: 0, length: nsString(text).length))
    }

    private static func capture(_ pattern: String, in text: String) -> String? {
        guard let match = matches(pattern: pattern, in: text).first else { return nil }
        return stringCapture(match, at: 1, in: text)?.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private static func stringCapture(_ match: NSTextCheckingResult, at index: Int, in text: String) -> String? {
        guard index < match.numberOfRanges, match.range(at: index).location != NSNotFound else { return nil }
        return nsString(text).substring(with: match.range(at: index))
    }

    private static func intCapture(_ match: NSTextCheckingResult, at index: Int, in text: String) -> Int? {
        guard let value = stringCapture(match, at: index, in: text) else { return nil }
        return Int(value)
    }

    private static func contextAround(_ range: NSRange, in text: String) -> String {
        let string = nsString(text)
        let start = max(0, range.location - 12)
        let end = min(string.length, range.location + range.length + 12)
        return string.substring(with: NSRange(location: start, length: end - start))
    }

    private static func intersects(_ lhs: NSRange, _ rhs: NSRange) -> Bool {
        NSIntersectionRange(lhs, rhs).length > 0
    }

    private static func nsString(_ text: String) -> NSString {
        text as NSString
    }

    private static func containsAny(_ text: String, _ needles: [String]) -> Bool {
        needles.contains { text.localizedCaseInsensitiveContains($0) }
    }

    private static func chineseNumber(_ text: String) -> Int? {
        let normalized = text
            .replacingOccurrences(of: "两", with: "二")
            .replacingOccurrences(of: "兩", with: "二")
            .replacingOccurrences(of: "零", with: "0")
            .replacingOccurrences(of: "〇", with: "0")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        if let value = Int(normalized) { return value }
        if normalized == "半" { return 0 }

        let digits: [Character: Int] = [
            "一": 1, "二": 2, "三": 3, "四": 4, "五": 5,
            "六": 6, "七": 7, "八": 8, "九": 9
        ]
        if normalized == "十" { return 10 }
        if normalized.hasPrefix("十") {
            let ones = normalized.dropFirst().first.flatMap { digits[$0] } ?? 0
            return 10 + ones
        }
        if normalized.contains("十") {
            let parts = normalized.split(separator: "十", omittingEmptySubsequences: false)
            let tens = parts.first?.first.flatMap { digits[$0] } ?? 1
            let ones = parts.count > 1 ? (parts[1].first.flatMap { digits[$0] } ?? 0) : 0
            return tens * 10 + ones
        }
        if normalized.count == 1, let character = normalized.first {
            return digits[character]
        }
        return nil
    }
}
