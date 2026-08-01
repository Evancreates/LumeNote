import Foundation

enum ReminderStatus: String, Codable, CaseIterable, Identifiable {
    case pending
    case ready
    case triggered
    case overdue
    case acknowledged
    case completed
    case cancelled

    var id: String { rawValue }
}

enum ReminderImportance: String, Codable, CaseIterable, Identifiable {
    case normal
    case important

    var id: String { rawValue }
}

enum RepeatRule: String, Codable, CaseIterable, Identifiable {
    case none
    case daily
    case weekly
    case monthly
    case weekdays
    case weekends
    case biweekly
    case yearly
    case smartSkipHolidays

    var id: String { rawValue }

    static var primaryCases: [RepeatRule] {
        [.none, .daily, .weekly, .monthly]
    }

    static var customCases: [RepeatRule] {
        [.weekdays, .weekends, .biweekly, .yearly, .smartSkipHolidays]
    }
}

enum ReminderCategory: String, Codable, CaseIterable, Identifiable {
    case meeting
    case work
    case businessTrip
    case travel
    case appointment
    case finance
    case health
    case personal
    case other

    var id: String { rawValue }
}

struct Reminder: Identifiable, Codable, Equatable {
    var id: UUID
    var rawText: String
    var title: String
    var triggerTime: Date
    var eventTime: Date?
    var deadlineTime: Date?
    var category: ReminderCategory
    var importance: ReminderImportance
    var status: ReminderStatus
    var nagCount: Int
    var createdAt: Date
    var updatedAt: Date
    var acknowledgedAt: Date?
    var completedAt: Date?
    var location: String?
    var remindBeforeMinutes: Int
    var repeatRule: RepeatRule

    init(
        id: UUID = UUID(),
        rawText: String,
        title: String,
        triggerTime: Date,
        eventTime: Date? = nil,
        deadlineTime: Date? = nil,
        category: ReminderCategory = .other,
        importance: ReminderImportance = .normal,
        status: ReminderStatus = .pending,
        nagCount: Int = 0,
        createdAt: Date = .now,
        updatedAt: Date = .now,
        acknowledgedAt: Date? = nil,
        completedAt: Date? = nil,
        location: String? = nil,
        remindBeforeMinutes: Int = 0,
        repeatRule: RepeatRule = .none
    ) {
        self.id = id
        self.rawText = rawText
        self.title = title
        self.triggerTime = triggerTime
        self.eventTime = eventTime
        self.deadlineTime = deadlineTime
        self.category = category
        self.importance = importance
        self.status = status
        self.nagCount = nagCount
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.acknowledgedAt = acknowledgedAt
        self.completedAt = completedAt
        self.location = location
        self.remindBeforeMinutes = remindBeforeMinutes
        self.repeatRule = repeatRule
    }

    private enum CodingKeys: String, CodingKey {
        case id
        case rawText
        case title
        case triggerTime
        case eventTime
        case deadlineTime
        case category
        case importance
        case status
        case nagCount
        case createdAt
        case updatedAt
        case acknowledgedAt
        case completedAt
        case location
        case remindBeforeMinutes
        case repeatRule
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decodeIfPresent(UUID.self, forKey: .id) ?? UUID()
        rawText = try container.decode(String.self, forKey: .rawText)
        title = try container.decode(String.self, forKey: .title)
        triggerTime = try container.decode(Date.self, forKey: .triggerTime)
        eventTime = try container.decodeIfPresent(Date.self, forKey: .eventTime)
        deadlineTime = try container.decodeIfPresent(Date.self, forKey: .deadlineTime)
        category = try container.decodeIfPresent(ReminderCategory.self, forKey: .category) ?? .other
        importance = try container.decodeIfPresent(ReminderImportance.self, forKey: .importance) ?? .normal
        status = try container.decodeIfPresent(ReminderStatus.self, forKey: .status) ?? .pending
        nagCount = try container.decodeIfPresent(Int.self, forKey: .nagCount) ?? 0
        createdAt = try container.decodeIfPresent(Date.self, forKey: .createdAt) ?? .now
        updatedAt = try container.decodeIfPresent(Date.self, forKey: .updatedAt) ?? createdAt
        acknowledgedAt = try container.decodeIfPresent(Date.self, forKey: .acknowledgedAt)
        completedAt = try container.decodeIfPresent(Date.self, forKey: .completedAt)
        location = try container.decodeIfPresent(String.self, forKey: .location)
        remindBeforeMinutes = try container.decodeIfPresent(Int.self, forKey: .remindBeforeMinutes) ?? 0
        repeatRule = try container.decodeIfPresent(RepeatRule.self, forKey: .repeatRule) ?? .none
    }
}

extension Reminder {
    var isOpen: Bool {
        status == .pending || status == .ready || status == .triggered || status == .overdue || status == .acknowledged
    }

    var isScheduled: Bool {
        status == .pending || status == .ready
    }

    var shouldScheduleNotifications: Bool {
        isScheduled && triggerTime > .now
    }

    var isRecurring: Bool {
        repeatRule != .none
    }

    var isHistoryItem: Bool {
        status == .completed || status == .cancelled || status == .acknowledged || status == .overdue
    }

    var statusSortRank: Int {
        switch status {
        case .triggered: 0
        case .ready: 1
        case .pending: 2
        case .overdue: 5
        case .acknowledged: 3
        case .completed: 4
        case .cancelled: 6
        }
    }
}

enum SampleReminders {
    static func make() -> [Reminder] {
        let activeTime = date(dayOffset: 0, hour: 20, minute: 0)
        let activeSoon = date(dayOffset: 0, hour: 21, minute: 10)

        return [
            Reminder(
                rawText: "今天晚上9点钟有一个重要的会议，麻烦你提前一个小时提醒我",
                title: "重要会议",
                triggerTime: activeTime,
                eventTime: date(dayOffset: 0, hour: 21, minute: 0),
                category: .meeting,
                importance: .important,
                status: .triggered,
                nagCount: 2,
                remindBeforeMinutes: 0
            ),
            Reminder(
                rawText: "今天 20:10 产品上线提醒我准备",
                title: "产品上线",
                triggerTime: activeSoon,
                eventTime: date(dayOffset: 0, hour: 21, minute: 10),
                category: .work,
                importance: .important,
                status: .triggered,
                nagCount: 1
            ),
            Reminder(
                rawText: "今天 20:30 提醒我接电话",
                title: "接电话",
                triggerTime: date(dayOffset: 0, hour: 20, minute: 30),
                category: .personal,
                status: .ready,
                nagCount: 0
            ),
            Reminder(
                rawText: "今天 21:30 发送汇报",
                title: "发送汇报",
                triggerTime: date(dayOffset: 0, hour: 21, minute: 30),
                category: .work,
                status: .pending
            ),
            Reminder(
                rawText: "今天 22:00 跟进客户",
                title: "跟进客户",
                triggerTime: date(dayOffset: 0, hour: 22, minute: 0),
                category: .appointment,
                importance: .important,
                status: .pending
            ),
            Reminder(
                rawText: "昨天 09:00 交租金",
                title: "交租金",
                triggerTime: date(dayOffset: -1, hour: 9, minute: 0),
                category: .finance,
                status: .pending
            ),
            Reminder(
                rawText: "昨天 18:00 提交报告",
                title: "提交报告",
                triggerTime: date(dayOffset: -1, hour: 18, minute: 0),
                deadlineTime: date(dayOffset: -1, hour: 18, minute: 0),
                category: .work,
                status: .pending
            ),
            Reminder(
                rawText: "今天 09:00 健身",
                title: "健身",
                triggerTime: date(dayOffset: 0, hour: 9, minute: 0),
                category: .health,
                status: .completed,
                completedAt: date(dayOffset: 0, hour: 9, minute: 45)
            ),
            Reminder(
                rawText: "今天 12:00 和 Tom 午餐",
                title: "和 Tom 午餐",
                triggerTime: date(dayOffset: 0, hour: 12, minute: 0),
                category: .personal,
                status: .completed,
                completedAt: date(dayOffset: 0, hour: 12, minute: 50)
            ),
            Reminder(
                rawText: "今天 15:00 产品评审",
                title: "产品评审",
                triggerTime: date(dayOffset: 0, hour: 15, minute: 0),
                eventTime: date(dayOffset: 0, hour: 15, minute: 0),
                category: .meeting,
                importance: .important,
                status: .acknowledged,
                acknowledgedAt: date(dayOffset: 0, hour: 15, minute: 10)
            ),
            Reminder(
                rawText: "今天 18:00 给妈妈打电话",
                title: "给妈妈打电话",
                triggerTime: date(dayOffset: 0, hour: 18, minute: 0),
                category: .personal,
                status: .completed,
                completedAt: date(dayOffset: 0, hour: 18, minute: 12)
            ),
            Reminder(
                rawText: "明天中午之前要交一个报告，你明天早上8点钟提醒我开始完成",
                title: "交报告",
                triggerTime: date(dayOffset: 1, hour: 8, minute: 0),
                deadlineTime: date(dayOffset: 1, hour: 12, minute: 0),
                category: .work,
                importance: .important,
                remindBeforeMinutes: 0
            ),
            Reminder(
                rawText: "明天 14:00 设计评审",
                title: "设计评审",
                triggerTime: date(dayOffset: 1, hour: 14, minute: 0),
                eventTime: date(dayOffset: 1, hour: 14, minute: 0),
                category: .meeting
            ),
            Reminder(
                rawText: "明天 18:30 飞往纽约",
                title: "飞往纽约",
                triggerTime: date(dayOffset: 1, hour: 18, minute: 30),
                category: .travel,
                repeatRule: .weekly
            ),
            Reminder(
                rawText: "后天去上海旅游，你记得提醒我后天10点钟从家里出发",
                title: "上海旅游出发",
                triggerTime: date(dayOffset: 2, hour: 10, minute: 0),
                eventTime: date(dayOffset: 2, hour: 10, minute: 0),
                category: .travel,
                location: "家里",
                remindBeforeMinutes: 0
            ),
            Reminder(
                rawText: "周五 09:00 面试",
                title: "面试",
                triggerTime: date(dayOffset: 3, hour: 9, minute: 0),
                category: .appointment,
                importance: .important
            ),
            Reminder(
                rawText: "上周五 17:30 完成项目复盘",
                title: "项目复盘",
                triggerTime: date(dayOffset: -7, hour: 17, minute: 30),
                category: .work,
                importance: .important,
                status: .completed,
                completedAt: date(dayOffset: -7, hour: 18, minute: 15)
            ),
            Reminder(
                rawText: "周五 16:00 牙医预约",
                title: "牙医预约",
                triggerTime: date(dayOffset: 3, hour: 16, minute: 0),
                category: .health
            ),
            Reminder(
                rawText: "上月 15:00 整理报销单",
                title: "整理报销单",
                triggerTime: date(dayOffset: -28, hour: 15, minute: 0),
                category: .finance,
                status: .completed,
                completedAt: date(dayOffset: -28, hour: 15, minute: 20)
            ),
            Reminder(
                rawText: "前天 21:00 读书",
                title: "读书",
                triggerTime: date(dayOffset: -2, hour: 21, minute: 0),
                category: .personal,
                status: .completed,
                completedAt: date(dayOffset: -2, hour: 21, minute: 30)
            )
        ]
    }

    static func activePreviewAdditions(referenceDate: Date = .now) -> [Reminder] {
        let calendar = Calendar.current
        let activePrimary = calendar.date(byAdding: .minute, value: -2, to: referenceDate) ?? referenceDate
        let activeSecondary = calendar.date(byAdding: .minute, value: -1, to: referenceDate) ?? referenceDate
        let upcomingFirst = calendar.date(byAdding: .minute, value: 35, to: referenceDate) ?? referenceDate
        let upcomingSecond = calendar.date(byAdding: .minute, value: 70, to: referenceDate) ?? referenceDate

        return [
            Reminder(
                rawText: "预览数据：现在正在提醒重要会议",
                title: "重要会议",
                triggerTime: activePrimary,
                eventTime: calendar.date(byAdding: .minute, value: 58, to: referenceDate),
                category: .meeting,
                importance: .important,
                status: .triggered,
                nagCount: 2
            ),
            Reminder(
                rawText: "预览数据：现在正在提醒产品上线",
                title: "产品上线",
                triggerTime: activeSecondary,
                eventTime: calendar.date(byAdding: .minute, value: 45, to: referenceDate),
                category: .work,
                importance: .important,
                status: .triggered,
                nagCount: 1
            ),
            Reminder(
                rawText: "预览数据：稍后提醒客户回访",
                title: "客户回访",
                triggerTime: upcomingFirst,
                category: .appointment,
                importance: .normal,
                status: .pending
            ),
            Reminder(
                rawText: "预览数据：稍后提醒发送汇报",
                title: "发送汇报",
                triggerTime: upcomingSecond,
                category: .work,
                importance: .important,
                status: .pending
            )
        ]
    }

    /// 供演示与滚动验证使用的 100 条样例，覆盖过去、今日以及未来一周。
    static func schedulePreviewAdditions(referenceDate: Date = .now) -> [Reminder] {
        let calendar = Calendar.current
        let categories = ReminderCategory.allCases
        let titles = ["整理会议纪要", "客户回访", "准备演示材料", "核对预算", "预约体检", "更新项目计划", "回复邮件", "整理旅行清单", "复盘本周目标", "提交设计稿"]

        func title(_ index: Int) -> String {
            "\(titles[index % titles.count]) · \(index + 1)"
        }

        func dayTime(dayOffset: Int, hour: Int, minute: Int) -> Date {
            let today = calendar.startOfDay(for: referenceDate)
            let day = calendar.date(byAdding: .day, value: dayOffset, to: today) ?? today
            return calendar.date(bySettingHour: hour, minute: minute, second: 0, of: day) ?? day
        }

        func makeReminder(
            section: String,
            index: Int,
            triggerTime: Date,
            status: ReminderStatus,
            importance: ReminderImportance = .normal,
            eventTime: Date? = nil
        ) -> Reminder {
            Reminder(
                rawText: "演示日程 · \(section) · \(index + 1)",
                title: title(index),
                triggerTime: triggerTime,
                eventTime: eventTime,
                category: categories[index % categories.count],
                importance: importance,
                status: status,
                nagCount: status == .triggered ? (index % 3) + 1 : 0,
                acknowledgedAt: status == .acknowledged ? calendar.date(byAdding: .minute, value: 10, to: triggerTime) : nil,
                completedAt: status == .completed ? calendar.date(byAdding: .minute, value: 30, to: triggerTime) : nil
            )
        }

        var reminders: [Reminder] = []

        // 30 条过去已发生的日程：完成、逾期、停止与取消均有覆盖。
        for index in 0..<30 {
            let status: ReminderStatus
            switch index {
            case 0..<12: status = .completed
            case 12..<20: status = .overdue
            case 20..<25: status = .acknowledged
            default: status = .cancelled
            }
            let trigger = dayTime(dayOffset: -2 - (index % 14), hour: 8 + (index % 9), minute: (index * 7) % 60)
            reminders.append(makeReminder(section: "过去", index: index, triggerTime: trigger, status: status, importance: index.isMultiple(of: 4) ? .important : .normal))
        }

        // 25 条今日数据：已完成、已逾期、正在提醒与即将提醒。
        for index in 0..<25 {
            let status: ReminderStatus
            let trigger: Date
            switch index {
            case 0..<6:
                status = .completed
                trigger = calendar.date(byAdding: .minute, value: -600 + index * 35, to: referenceDate) ?? referenceDate
            case 6..<12:
                status = .overdue
                trigger = calendar.date(byAdding: .minute, value: -260 + (index - 6) * 25, to: referenceDate) ?? referenceDate
            case 12..<17:
                status = .triggered
                trigger = calendar.date(byAdding: .minute, value: -(index - 11), to: referenceDate) ?? referenceDate
            default:
                status = .pending
                trigger = calendar.date(byAdding: .minute, value: 20 + (index - 17) * 25, to: referenceDate) ?? referenceDate
            }
            reminders.append(makeReminder(section: "今日", index: index, triggerTime: trigger, status: status, importance: index.isMultiple(of: 3) ? .important : .normal))
        }

        // 明天、后天及未来一周各 15 条，总计 45 条。
        for index in 0..<45 {
            let dayOffset: Int
            let section: String
            switch index {
            case 0..<15:
                dayOffset = 1
                section = "明天"
            case 15..<30:
                dayOffset = 2
                section = "后天"
            default:
                dayOffset = 3 + ((index - 30) % 5)
                section = "本周"
            }
            let trigger = dayTime(dayOffset: dayOffset, hour: 8 + (index % 10), minute: (index * 10) % 60)
            reminders.append(makeReminder(section: section, index: index, triggerTime: trigger, status: .pending, importance: index.isMultiple(of: 4) ? .important : .normal, eventTime: calendar.date(byAdding: .minute, value: 45, to: trigger)))
        }

        return reminders
    }

    private static func date(dayOffset: Int, hour: Int, minute: Int) -> Date {
        let calendar = Calendar.current
        let startOfToday = calendar.startOfDay(for: .now)
        let day = calendar.date(byAdding: .day, value: dayOffset, to: startOfToday) ?? startOfToday
        return calendar.date(bySettingHour: hour, minute: minute, second: 0, of: day) ?? day
    }
}
