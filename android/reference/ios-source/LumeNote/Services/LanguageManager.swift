import Foundation

enum AppLanguage: String, CaseIterable, Identifiable {
    case simplifiedChinese = "zh-Hans"
    case traditionalChinese = "zh-Hant"
    case english = "en"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .simplifiedChinese: "简体中文"
        case .traditionalChinese: "繁體中文"
        case .english: "English"
        }
    }

    var locale: Locale {
        Locale(identifier: rawValue)
    }
}

enum L10nKey: String, CaseIterable {
    case appName
    case appSubtitle
    case today
    case schedule
    case records
    case settings
    case my
    case list
    case calendar
    case all
    case normal
    case important
    case overdue
    case recurring
    case history
    case insights
    case activeAlerts
    case todayTimeline
    case todayOverdue
    case writeSomething
    case done
    case snooze
    case stop
    case edit
    case save
    case cancel
    case confirm
    case back
    case close
    case newReminder
    case editReminder
    case reminderDetails
    case suggestedTime
    case parsedSummary
    case reminderTime
    case eventTime
    case deadlineTime
    case category
    case originalText
    case smartParsing
    case smartParsingHint
    case reminderRules
    case snoozeDuration
    case normalNagCount
    case normalNagInterval
    case importantNagCount
    case importantNagInterval
    case completionStopsReminder
    case snoozeAgainFormat
    case timesFormat
    case noImportantReminders
    case noNormalReminders
    case reschedule
    case archived
    case search
    case searchPlaceholder
    case title
    case date
    case time
    case options
    case details
    case created
    case remindBefore
    case repeatTitle
    case none
    case daily
    case weekly
    case monthly
    case weekdays
    case weekends
    case biweekly
    case yearly
    case smartSkipHolidays
    case custom
    case location
    case office
    case deleteReminder
    case reminders
    case reminderStrength
    case standard
    case sound
    case defaultSound
    case systemRingtone
    case permissions
    case notifications
    case exactAlarm
    case batteryOptimization
    case lockScreen
    case data
    case exportData
    case importData
    case resetApp
    case appearance
    case theme
    case system
    case light
    case dark
    case language
    case reminderMethod
    case reminderCount
    case reminderInterval
    case upcomingReminder
    case completedToday
    case noCompletedToday
    case confirmReminder
    case completeConfirmTitle
    case customMinutes
    case businessTrip
    case importantReminderMethod
    case normalReminderMethod
    case reminderSound
    case silent
    case soundGentle
    case soundChime
    case soundBell
    case soundAlert
    case notificationOffTitle
    case notificationOffMessage
    case notificationBlockedTitle
    case notificationBlockedMessage
    case openSettings
    case softwareUpdate
    case automaticUpdates
    case wifiOnlyUpdates
    case checkForUpdates
    case latestVersion
    case about
    case version
    case appIntro
    case features
    case keyFeatures
    case thisYear
    case lastSevenDays
    case customRange
    case startDate
    case endDate
    case noActiveAlerts
    case noOverdue
    case noUpcoming
    case noRecords
    case noInsights
    case thisMonth
    case createdCount
    case completedCount
    case completionRate
    case yourInsights
    case insightNight
    case insightMorning
    case insightMeetings
    case taskDistribution
    case meeting
    case work
    case travel
    case appointment
    case finance
    case health
    case personal
    case other
    case resetTitle
    case resetMessage
    case resetConfirm
    case exportCopied
    case importUnavailable
    case remindersSentFormat
    case minutesFormat
    case reminderBeforeFormat
    case quickAddFallback
    case addedToToday
    case addedToSchedule
    case tomorrow
    case yesterday
    case todayWord
    case dayAfterTomorrow
    case nextMonday
    case nextTuesday
    case nextWednesday
    case nextThursday
    case nextFriday
    case nextSaturday
    case nextSunday
    case activeAlert
    case productReview
    case completion
}

final class LanguageManager: ObservableObject {
    static let storageKey = "LumeNote.selectedLanguage"

    @Published var language: AppLanguage {
        didSet {
            storage?.set(language.rawValue, forKey: Self.storageKey)
        }
    }

    private let storage: UserDefaults?

    init(storage: UserDefaults? = .standard) {
        self.storage = storage
        if let rawValue = storage?.string(forKey: Self.storageKey),
           let savedLanguage = AppLanguage(rawValue: rawValue) {
            language = savedLanguage
        } else {
            language = .simplifiedChinese
        }
    }

    subscript(_ key: L10nKey) -> String {
        Self.table[language]?[key] ?? Self.table[.simplifiedChinese]?[key] ?? key.rawValue
    }

    func format(_ key: L10nKey, _ arguments: CVarArg...) -> String {
        String(format: self[key], locale: language.locale, arguments: arguments)
    }

    func time(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.dateFormat = "HH:mm"
        return formatter.string(from: date)
    }

    func fullDate(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .none
        return formatter.string(from: date)
    }

    func headerDate(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.setLocalizedDateFormatFromTemplate(language == .english ? "MMMMdEEEE" : "MdEEEE")
        return formatter.string(from: date)
    }

    func dayTitle(_ date: Date) -> String {
        let calendar = Calendar.current
        if calendar.isDateInToday(date) {
            return self[.todayWord]
        }
        if calendar.isDateInTomorrow(date) {
            return self[.tomorrow]
        }
        if calendar.isDateInYesterday(date) {
            return self[.yesterday]
        }

        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.setLocalizedDateFormatFromTemplate(language == .english ? "EEEEMMMMd" : "EEEEMd")
        return formatter.string(from: date)
    }

    func scheduleDayTitle(_ date: Date) -> String {
        let calendar = Calendar.current
        let today = calendar.startOfDay(for: .now)
        let target = calendar.startOfDay(for: date)
        let daysFromToday = calendar.dateComponents([.day], from: today, to: target).day ?? 0

        if daysFromToday == 0 {
            return self[.todayWord]
        }
        if daysFromToday == 1 {
            return self[.tomorrow]
        }
        if isInNextWeek(target, calendar: calendar) {
            return nextWeekdayTitle(for: target, calendar: calendar)
        }
        if daysFromToday == 2 {
            return self[.dayAfterTomorrow]
        }

        return fullDate(date)
    }

    private func isInNextWeek(_ date: Date, calendar: Calendar) -> Bool {
        let today = calendar.startOfDay(for: .now)
        guard
            let currentWeekStart = mondayWeekStart(for: today, calendar: calendar),
            let nextWeekStart = calendar.date(byAdding: .day, value: 7, to: currentWeekStart),
            let weekAfterNextStart = calendar.date(byAdding: .day, value: 14, to: currentWeekStart)
        else {
            return false
        }
        return date >= nextWeekStart && date < weekAfterNextStart
    }

    private func mondayWeekStart(for date: Date, calendar: Calendar) -> Date? {
        let weekday = calendar.component(.weekday, from: date)
        let daysFromMonday = (weekday + 5) % 7
        return calendar.date(byAdding: .day, value: -daysFromMonday, to: calendar.startOfDay(for: date))
    }

    private func nextWeekdayTitle(for date: Date, calendar: Calendar) -> String {
        switch calendar.component(.weekday, from: date) {
        case 2:
            self[.nextMonday]
        case 3:
            self[.nextTuesday]
        case 4:
            self[.nextWednesday]
        case 5:
            self[.nextThursday]
        case 6:
            self[.nextFriday]
        case 7:
            self[.nextSaturday]
        default:
            self[.nextSunday]
        }
    }

    func statusText(_ status: ReminderStatus) -> String {
        switch status {
        case .pending: self[.schedule]
        case .ready: self[.activeAlert]
        case .triggered: self[.activeAlert]
        case .overdue: self[.overdue]
        case .acknowledged: self[.stop]
        case .completed: self[.completion]
        case .cancelled: self[.cancel]
        }
    }

    func repeatText(_ repeatRule: RepeatRule) -> String {
        switch repeatRule {
        case .none: self[.none]
        case .daily: self[.daily]
        case .weekly: self[.weekly]
        case .monthly: self[.monthly]
        case .weekdays: self[.weekdays]
        case .weekends: self[.weekends]
        case .biweekly: self[.biweekly]
        case .yearly: self[.yearly]
        case .smartSkipHolidays: self[.smartSkipHolidays]
        }
    }

    func categoryText(_ category: ReminderCategory) -> String {
        switch category {
        case .meeting: self[.meeting]
        case .work: self[.work]
        case .businessTrip: self[.businessTrip]
        case .travel: self[.travel]
        case .appointment: self[.appointment]
        case .finance: self[.finance]
        case .health: self[.health]
        case .personal: self[.personal]
        case .other: self[.other]
        }
    }

    private static let table: [AppLanguage: [L10nKey: String]] = [
        .simplifiedChinese: [
            .appName: "荧光笔记",
            .appSubtitle: "极简的智能提醒工具",
            .today: "今日",
            .schedule: "计划",
            .records: "回顾",
            .settings: "设置",
            .my: "我的",
            .list: "列表",
            .calendar: "日历",
            .all: "全部",
            .normal: "普通",
            .important: "重要",
            .overdue: "逾期",
            .recurring: "重复",
            .history: "历史",
            .insights: "洞察",
            .activeAlerts: "进行中的提醒",
            .todayTimeline: "今日待提醒",
            .todayOverdue: "今日已逾期",
            .writeSomething: "写点什么...",
            .done: "完成",
            .snooze: "稍后",
            .stop: "停止",
            .edit: "编辑",
            .save: "保存",
            .cancel: "取消",
            .confirm: "确定",
            .back: "返回",
            .close: "关闭",
            .newReminder: "新建提醒",
            .editReminder: "编辑提醒",
            .reminderDetails: "提醒详情",
            .suggestedTime: "建议时间",
            .parsedSummary: "识别结果",
            .reminderTime: "提醒时间",
            .eventTime: "事件时间",
            .deadlineTime: "截止时间",
            .category: "分类",
            .originalText: "原文",
            .smartParsing: "智能识别",
            .smartParsingHint: "直接写：今晚9点重要会议，提前1小时提醒我",
            .reminderRules: "提醒规则",
            .snoozeDuration: "稍后提醒",
            .normalNagCount: "普通提醒次数",
            .normalNagInterval: "普通提醒间隔",
            .importantNagCount: "重要提醒次数",
            .importantNagInterval: "重要提醒间隔",
            .completionStopsReminder: "完成后不再提醒，并归入已完成",
            .snoozeAgainFormat: "%d 分钟后会再次提醒",
            .timesFormat: "%d 次",
            .noImportantReminders: "没有重要计划",
            .noNormalReminders: "没有普通计划",
            .reschedule: "重新提醒",
            .archived: "已归档",
            .search: "搜索",
            .searchPlaceholder: "搜索标题或分类",
            .title: "标题",
            .date: "日期",
            .time: "时间",
            .options: "选项",
            .details: "详情",
            .created: "创建于",
            .remindBefore: "提前提醒",
            .repeatTitle: "重复",
            .none: "无",
            .daily: "每天",
            .weekly: "每周",
            .monthly: "每月",
            .weekdays: "工作日",
            .weekends: "周末",
            .biweekly: "每两周",
            .yearly: "每年",
            .smartSkipHolidays: "智能跳过节假日",
            .custom: "自定义",
            .location: "地点",
            .office: "办公室",
            .deleteReminder: "删除提醒",
            .reminders: "提醒",
            .reminderStrength: "提醒强度",
            .standard: "标准",
            .sound: "声音",
            .defaultSound: "系统默认通知声",
            .systemRingtone: "系统电话铃声",
            .permissions: "权限",
            .notifications: "通知",
            .exactAlarm: "精确提醒",
            .batteryOptimization: "后台保持",
            .lockScreen: "锁屏显示",
            .data: "数据",
            .exportData: "导出数据",
            .importData: "导入数据",
            .resetApp: "重置 App",
            .appearance: "外观",
            .theme: "主题",
            .system: "跟随系统",
            .light: "浅色",
            .dark: "深色",
            .language: "语言",
            .reminderMethod: "提醒方式",
            .reminderCount: "提醒次数",
            .reminderInterval: "提醒间隔",
            .upcomingReminder: "即将提醒",
            .completedToday: "今日已完成",
            .noCompletedToday: "今天还没有完成的提醒",
            .confirmReminder: "确认提醒信息",
            .completeConfirmTitle: "完成后将不再提醒",
            .customMinutes: "自定义分钟数",
            .thisYear: "本年度",
            .lastSevenDays: "7 天内",
            .customRange: "自定义时间",
            .startDate: "开始日期",
            .endDate: "结束日期",
            .noActiveAlerts: "当前没有进行中的提醒",
            .noOverdue: "没有逾期提醒",
            .noUpcoming: "没有未来计划",
            .noRecords: "还没有历史记录",
            .noInsights: "完成一些提醒后会显示洞察",
            .thisMonth: "本月",
            .createdCount: "已创建",
            .completedCount: "已完成",
            .completionRate: "完成率",
            .yourInsights: "你的洞察",
            .insightNight: "你经常在夜间创建提醒。",
            .insightMorning: "多数提醒发生在 9-11 点。",
            .insightMeetings: "会议是最常见的任务类型。",
            .taskDistribution: "任务分布",
            .meeting: "会议",
            .work: "工作",
            .businessTrip: "出差",
            .travel: "旅行",
            .appointment: "约见",
            .finance: "财务",
            .health: "健康",
            .personal: "个人",
            .other: "其他",
            .resetTitle: "重置荧光笔记？",
            .resetMessage: "这会恢复示例数据。已有提醒会被替换，请确认你已经导出需要保留的数据。",
            .resetConfirm: "确认重置",
            .exportCopied: "提醒数据已复制到剪贴板。",
            .importUnavailable: "当前预览版本暂未启用导入。",
            .remindersSentFormat: "%d/5 次提醒",
            .minutesFormat: "%d 分钟",
            .reminderBeforeFormat: "提前 %d 分钟",
            .importantReminderMethod: "重要提醒",
            .normalReminderMethod: "普通提醒",
            .reminderSound: "提醒声音",
            .silent: "静音",
            .soundGentle: "轻柔",
            .soundChime: "清脆",
            .soundBell: "铃声",
            .soundAlert: "提示",
            .notificationOffTitle: "关闭通知后将无法收到提醒",
            .notificationOffMessage: "按时收到通知是荧光笔记的核心能力。关闭后，所有提醒都可能无法按时送达。",
            .notificationBlockedTitle: "系统通知未开启",
            .notificationBlockedMessage: "请在系统设置中允许荧光笔记发送通知，否则提醒无法按时送达。",
            .openSettings: "打开设置",
            .softwareUpdate: "软件更新",
            .automaticUpdates: "自动更新",
            .wifiOnlyUpdates: "仅 Wi-Fi 自动更新",
            .checkForUpdates: "检查更新",
            .latestVersion: "已是最新版本",
            .about: "关于",
            .version: "版本",
            .appIntro: "荧光笔记帮你把自然语言快速转成可靠提醒，并按准确时间持续提醒。",
            .features: "功能",
            .keyFeatures: "自然语言识别、今日提醒、计划管理、回顾洞察",
            .quickAddFallback: "新的提醒",
            .addedToToday: "已加入今日",
            .addedToSchedule: "已加入计划",
            .tomorrow: "明天",
            .yesterday: "昨天",
            .todayWord: "今天",
            .dayAfterTomorrow: "后天",
            .nextMonday: "下周一",
            .nextTuesday: "下周二",
            .nextWednesday: "下周三",
            .nextThursday: "下周四",
            .nextFriday: "下周五",
            .nextSaturday: "下周六",
            .nextSunday: "下周日",
            .activeAlert: "提醒中",
            .productReview: "产品评审",
            .completion: "完成"
        ],
        .traditionalChinese: [
            .appName: "螢光筆記",
            .appSubtitle: "極簡的智能提醒工具",
            .today: "今日",
            .schedule: "計劃",
            .records: "回顧",
            .settings: "設定",
            .my: "我的",
            .list: "列表",
            .calendar: "日曆",
            .all: "全部",
            .normal: "普通",
            .important: "重要",
            .overdue: "逾期",
            .recurring: "重複",
            .history: "歷史",
            .insights: "洞察",
            .activeAlerts: "進行中的提醒",
            .todayTimeline: "今日待提醒",
            .todayOverdue: "今日已逾期",
            .writeSomething: "寫點什麼...",
            .done: "完成",
            .snooze: "稍後",
            .stop: "停止",
            .edit: "編輯",
            .save: "儲存",
            .cancel: "取消",
            .confirm: "確定",
            .back: "返回",
            .close: "關閉",
            .newReminder: "新增提醒",
            .editReminder: "編輯提醒",
            .reminderDetails: "提醒詳情",
            .suggestedTime: "建議時間",
            .parsedSummary: "識別結果",
            .reminderTime: "提醒時間",
            .eventTime: "事件時間",
            .deadlineTime: "截止時間",
            .category: "分類",
            .originalText: "原文",
            .smartParsing: "智能識別",
            .smartParsingHint: "直接寫：今晚9點重要會議，提前1小時提醒我",
            .reminderRules: "提醒規則",
            .snoozeDuration: "稍後提醒",
            .normalNagCount: "普通提醒次數",
            .normalNagInterval: "普通提醒間隔",
            .importantNagCount: "重要提醒次數",
            .importantNagInterval: "重要提醒間隔",
            .completionStopsReminder: "完成後不再提醒，並歸入已完成",
            .snoozeAgainFormat: "%d 分鐘後會再次提醒",
            .timesFormat: "%d 次",
            .noImportantReminders: "沒有重要計劃",
            .noNormalReminders: "沒有普通計劃",
            .reschedule: "重新提醒",
            .archived: "已歸檔",
            .search: "搜尋",
            .searchPlaceholder: "搜尋標題或分類",
            .title: "標題",
            .date: "日期",
            .time: "時間",
            .options: "選項",
            .details: "詳情",
            .created: "建立於",
            .remindBefore: "提前提醒",
            .repeatTitle: "重複",
            .none: "無",
            .daily: "每天",
            .weekly: "每週",
            .monthly: "每月",
            .weekdays: "工作日",
            .weekends: "週末",
            .biweekly: "每兩週",
            .yearly: "每年",
            .smartSkipHolidays: "智能跳過節假日",
            .custom: "自訂",
            .location: "地點",
            .office: "辦公室",
            .deleteReminder: "刪除提醒",
            .reminders: "提醒",
            .reminderStrength: "提醒強度",
            .standard: "標準",
            .sound: "聲音",
            .defaultSound: "系統預設通知聲",
            .systemRingtone: "系統電話鈴聲",
            .permissions: "權限",
            .notifications: "通知",
            .exactAlarm: "精確提醒",
            .batteryOptimization: "背景保持",
            .lockScreen: "鎖定畫面",
            .data: "資料",
            .exportData: "匯出資料",
            .importData: "匯入資料",
            .resetApp: "重置 App",
            .appearance: "外觀",
            .theme: "主題",
            .system: "跟隨系統",
            .light: "淺色",
            .dark: "深色",
            .language: "語言",
            .reminderMethod: "提醒方式",
            .reminderCount: "提醒次數",
            .reminderInterval: "提醒間隔",
            .upcomingReminder: "即將提醒",
            .completedToday: "今日已完成",
            .noCompletedToday: "今天還沒有完成的提醒",
            .confirmReminder: "確認提醒資訊",
            .completeConfirmTitle: "完成後將不再提醒",
            .customMinutes: "自訂分鐘數",
            .thisYear: "本年度",
            .lastSevenDays: "7 天內",
            .customRange: "自訂時間",
            .startDate: "開始日期",
            .endDate: "結束日期",
            .noActiveAlerts: "目前沒有進行中的提醒",
            .noOverdue: "沒有逾期提醒",
            .noUpcoming: "沒有未來計劃",
            .noRecords: "還沒有歷史記錄",
            .noInsights: "完成一些提醒後會顯示洞察",
            .thisMonth: "本月",
            .createdCount: "已建立",
            .completedCount: "已完成",
            .completionRate: "完成率",
            .yourInsights: "你的洞察",
            .insightNight: "你經常在夜間建立提醒。",
            .insightMorning: "多數提醒發生在 9-11 點。",
            .insightMeetings: "會議是最常見的任務類型。",
            .taskDistribution: "任務分佈",
            .meeting: "會議",
            .work: "工作",
            .businessTrip: "出差",
            .travel: "旅行",
            .appointment: "約見",
            .finance: "財務",
            .health: "健康",
            .personal: "個人",
            .other: "其他",
            .resetTitle: "重置螢光筆記？",
            .resetMessage: "這會恢復範例資料。已有提醒會被替換，請確認你已匯出需要保留的資料。",
            .resetConfirm: "確認重置",
            .exportCopied: "提醒資料已複製到剪貼簿。",
            .importUnavailable: "目前預覽版本暫未啟用匯入。",
            .remindersSentFormat: "%d/5 次提醒",
            .minutesFormat: "%d 分鐘",
            .reminderBeforeFormat: "提前 %d 分鐘",
            .importantReminderMethod: "重要提醒",
            .normalReminderMethod: "普通提醒",
            .reminderSound: "提醒聲音",
            .silent: "靜音",
            .soundGentle: "輕柔",
            .soundChime: "清脆",
            .soundBell: "鈴聲",
            .soundAlert: "提示",
            .notificationOffTitle: "關閉通知後將無法收到提醒",
            .notificationOffMessage: "準時收到通知是螢光筆記的核心能力。關閉後，所有提醒都可能無法準時送達。",
            .notificationBlockedTitle: "系統通知未開啟",
            .notificationBlockedMessage: "請在系統設定中允許螢光筆記發送通知，否則提醒無法準時送達。",
            .openSettings: "開啟設定",
            .softwareUpdate: "軟體更新",
            .automaticUpdates: "自動更新",
            .wifiOnlyUpdates: "僅 Wi-Fi 自動更新",
            .checkForUpdates: "檢查更新",
            .latestVersion: "已是最新版本",
            .about: "關於",
            .version: "版本",
            .appIntro: "螢光筆記幫你把自然語言快速轉成可靠提醒，並按準確時間持續提醒。",
            .features: "功能",
            .keyFeatures: "自然語言識別、今日提醒、計劃管理、回顧洞察",
            .quickAddFallback: "新的提醒",
            .addedToToday: "已加入今日",
            .addedToSchedule: "已加入計劃",
            .tomorrow: "明天",
            .yesterday: "昨天",
            .todayWord: "今天",
            .dayAfterTomorrow: "後天",
            .nextMonday: "下週一",
            .nextTuesday: "下週二",
            .nextWednesday: "下週三",
            .nextThursday: "下週四",
            .nextFriday: "下週五",
            .nextSaturday: "下週六",
            .nextSunday: "下週日",
            .activeAlert: "提醒中",
            .productReview: "產品評審",
            .completion: "完成"
        ],
        .english: [
            .appName: "LumeNote",
            .appSubtitle: "Smart Reminders & Notes",
            .today: "Today",
            .schedule: "Schedule",
            .records: "Review",
            .settings: "Settings",
            .my: "Me",
            .list: "List",
            .calendar: "Calendar",
            .all: "All",
            .normal: "Normal",
            .important: "Important",
            .overdue: "Overdue",
            .recurring: "Recurring",
            .history: "History",
            .insights: "Insights",
            .activeAlerts: "Active Alerts",
            .todayTimeline: "Today's Upcoming Reminders",
            .todayOverdue: "Overdue Today",
            .writeSomething: "Write something...",
            .done: "Done",
            .snooze: "Snooze",
            .stop: "Stop",
            .edit: "Edit",
            .save: "Save",
            .cancel: "Cancel",
            .confirm: "OK",
            .back: "Back",
            .close: "Close",
            .newReminder: "New Reminder",
            .editReminder: "Edit Reminder",
            .reminderDetails: "Reminder Details",
            .suggestedTime: "Suggested Time",
            .parsedSummary: "Parsed Result",
            .reminderTime: "Reminder Time",
            .eventTime: "Event Time",
            .deadlineTime: "Deadline",
            .category: "Category",
            .originalText: "Original Text",
            .smartParsing: "Smart Parsing",
            .smartParsingHint: "Try: important meeting tonight at 9, remind me 1 hour before",
            .reminderRules: "Reminder Rules",
            .snoozeDuration: "Snooze Duration",
            .normalNagCount: "Normal Reminder Count",
            .normalNagInterval: "Normal Reminder Interval",
            .importantNagCount: "Important Reminder Count",
            .importantNagInterval: "Important Reminder Interval",
            .completionStopsReminder: "Done stops future reminders and moves it to completed",
            .snoozeAgainFormat: "Will remind again in %d minutes",
            .timesFormat: "%d times",
            .noImportantReminders: "No important plans",
            .noNormalReminders: "No normal plans",
            .reschedule: "Remind Again",
            .archived: "Archived",
            .search: "Search",
            .searchPlaceholder: "Search title or category",
            .title: "Title",
            .date: "Date",
            .time: "Time",
            .options: "Options",
            .details: "Details",
            .created: "Created",
            .remindBefore: "Remind before",
            .repeatTitle: "Repeat",
            .none: "None",
            .daily: "Daily",
            .weekly: "Weekly",
            .monthly: "Monthly",
            .weekdays: "Weekdays",
            .weekends: "Weekends",
            .biweekly: "Every 2 Weeks",
            .yearly: "Yearly",
            .smartSkipHolidays: "Skip Holidays",
            .custom: "Custom",
            .location: "Location",
            .office: "Office",
            .deleteReminder: "Delete Reminder",
            .reminders: "Reminders",
            .reminderStrength: "Reminder Strength",
            .standard: "Standard",
            .sound: "Sound",
            .defaultSound: "System Default Notification Sound",
            .systemRingtone: "System Ringtone",
            .permissions: "Permissions",
            .notifications: "Notifications",
            .exactAlarm: "Exact Alarm",
            .batteryOptimization: "Battery Optimization",
            .lockScreen: "Lock Screen",
            .data: "Data",
            .exportData: "Export Data",
            .importData: "Import Data",
            .resetApp: "Reset App",
            .appearance: "Appearance",
            .theme: "Theme",
            .system: "System",
            .light: "Light",
            .dark: "Dark",
            .language: "Language",
            .reminderMethod: "Reminder Method",
            .reminderCount: "Reminder Count",
            .reminderInterval: "Reminder Interval",
            .upcomingReminder: "Upcoming",
            .completedToday: "Completed Today",
            .noCompletedToday: "No reminders completed today",
            .confirmReminder: "Confirm Reminder",
            .completeConfirmTitle: "Completing stops future reminders",
            .customMinutes: "Custom Minutes",
            .thisYear: "This Year",
            .lastSevenDays: "Last 7 Days",
            .customRange: "Custom Range",
            .startDate: "Start Date",
            .endDate: "End Date",
            .noActiveAlerts: "No active alerts",
            .noOverdue: "No overdue reminders",
            .noUpcoming: "No upcoming reminders",
            .noRecords: "No history yet",
            .noInsights: "Complete reminders to unlock insights",
            .thisMonth: "This Month",
            .createdCount: "Created",
            .completedCount: "Completed",
            .completionRate: "Completion Rate",
            .yourInsights: "Your Insights",
            .insightNight: "You often create tasks at night.",
            .insightMorning: "Most reminders happen between 9-11 AM.",
            .insightMeetings: "Meetings are your most frequent task type.",
            .taskDistribution: "Task Distribution",
            .meeting: "Meeting",
            .work: "Work",
            .businessTrip: "Business Trip",
            .travel: "Travel",
            .appointment: "Appointment",
            .finance: "Finance",
            .health: "Health",
            .personal: "Personal",
            .other: "Other",
            .resetTitle: "Reset LumeNote?",
            .resetMessage: "This restores the sample data and replaces current reminders. Export anything you need first.",
            .resetConfirm: "Reset",
            .exportCopied: "Reminder data copied to clipboard.",
            .importUnavailable: "Import is not enabled in this preview build.",
            .remindersSentFormat: "%d/5 reminders",
            .minutesFormat: "%d min",
            .reminderBeforeFormat: "%d min before",
            .importantReminderMethod: "Important Reminders",
            .normalReminderMethod: "Normal Reminders",
            .reminderSound: "Reminder Sound",
            .silent: "Silent",
            .soundGentle: "Gentle",
            .soundChime: "Chime",
            .soundBell: "Bell",
            .soundAlert: "Alert",
            .notificationOffTitle: "Notifications are required for reminders",
            .notificationOffMessage: "LumeNote depends on timely notifications. If you turn this off, reminders may not arrive on time.",
            .notificationBlockedTitle: "System Notifications Are Off",
            .notificationBlockedMessage: "Allow LumeNote notifications in system settings so reminders can arrive on time.",
            .openSettings: "Open Settings",
            .softwareUpdate: "Software Update",
            .automaticUpdates: "Automatic Updates",
            .wifiOnlyUpdates: "Wi-Fi Only Updates",
            .checkForUpdates: "Check for Updates",
            .latestVersion: "You're up to date",
            .about: "About",
            .version: "Version",
            .appIntro: "LumeNote turns natural language into reliable reminders and keeps nudging at the right time.",
            .features: "Features",
            .keyFeatures: "Natural parsing, today alerts, schedule planning, review insights",
            .quickAddFallback: "New reminder",
            .addedToToday: "Added to Today",
            .addedToSchedule: "Added to Schedule",
            .tomorrow: "Tomorrow",
            .yesterday: "Yesterday",
            .todayWord: "Today",
            .dayAfterTomorrow: "Day After Tomorrow",
            .nextMonday: "Next Monday",
            .nextTuesday: "Next Tuesday",
            .nextWednesday: "Next Wednesday",
            .nextThursday: "Next Thursday",
            .nextFriday: "Next Friday",
            .nextSaturday: "Next Saturday",
            .nextSunday: "Next Sunday",
            .activeAlert: "Active",
            .productReview: "Product review",
            .completion: "Completed"
        ]
    ]
}
