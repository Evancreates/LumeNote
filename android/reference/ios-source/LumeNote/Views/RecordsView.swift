import SwiftUI

private enum RecordsMode: String, CaseIterable, Identifiable {
    case history
    case insights

    var id: String { rawValue }
}

private enum InsightRange: String, CaseIterable, Identifiable {
    case thisMonth
    case thisYear
    case lastSevenDays
    case custom

    var id: String { rawValue }
}

struct RecordsView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    @State private var mode: RecordsMode = .history
    @State private var selectedReminder: Reminder?
    @State private var isSearching = false
    @State private var searchText = ""
    @State private var selectedDay: Date?
    @State private var calendarMonth = Calendar.current.startOfMonth(for: .now)

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground(variant: .lavender)

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 20) {
                        PageHeader(title: language[.records]) {
                            Button {
                                withAnimation(.easeInOut(duration: 0.18)) {
                                    isSearching.toggle()
                                    if !isSearching {
                                        searchText = ""
                                    }
                                }
                            } label: {
                                Image(systemName: isSearching ? "xmark" : "magnifyingglass")
                                    .font(.system(size: 17, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.ink)
                                    .frame(width: 34, height: 34)
                                    .background(Circle().fill(LumeNoteTheme.card))
                            }
                            .buttonStyle(.plain)
                        }

                        if isSearching {
                            searchBar
                        }

                        Picker("", selection: $mode) {
                            Text(language[.history]).tag(RecordsMode.history)
                            Text(language[.insights]).tag(RecordsMode.insights)
                        }
                        .pickerStyle(.segmented)
                        .tint(LumeNoteTheme.purple)

                        if mode == .history {
                            historyList
                        } else {
                            InsightsPanel()
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 22)
                    .padding(.bottom, 88)
                }
            }
            .sheet(item: $selectedReminder) { reminder in
                ReminderDetailView(reminderID: reminder.id, context: .archived)
                    .environmentObject(store)
                    .environmentObject(language)
            }
        }
    }

    private var searchBar: some View {
        HStack(spacing: 9) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 14, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
            TextField(language[.searchPlaceholder], text: $searchText)
                .font(.system(size: 14, weight: .semibold))
                .textInputAutocapitalization(.never)
            if !searchText.isEmpty {
                Button {
                    searchText = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.7))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 14)
        .frame(height: 44)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(LumeNoteTheme.card)
                .shadow(color: Color.black.opacity(0.04), radius: 12, y: 6)
        )
    }

    private var historyList: some View {
        let reminders = visibleHistoryReminders
        let grouped = Dictionary(grouping: reminders) { Calendar.current.startOfDay(for: $0.triggerTime) }
        let days = grouped.keys.sorted(by: >)

        return VStack(alignment: .leading, spacing: 18) {
            if store.historyReminders.isEmpty {
                EmptyState(title: language[.noRecords], systemImage: "tray")
            } else {
                HistoryCalendarView(
                    month: calendarMonth,
                    selectedDay: selectedDay,
                    recordDays: historyRecordDays,
                    onPreviousMonth: {
                        calendarMonth = Calendar.current.date(byAdding: .month, value: -1, to: calendarMonth) ?? calendarMonth
                    },
                    onNextMonth: {
                        calendarMonth = Calendar.current.date(byAdding: .month, value: 1, to: calendarMonth) ?? calendarMonth
                    },
                    onSelect: { day in
                        selectedDay = Calendar.current.startOfDay(for: day)
                    },
                    onClearSelection: {
                        selectedDay = nil
                    }
                )
                .environmentObject(language)

                if reminders.isEmpty {
                    EmptyState(title: language[.noRecords], systemImage: "tray")
                }

                ForEach(days, id: \.self) { day in
                    VStack(alignment: .leading, spacing: 8) {
                        Text(language.fullDate(day))
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(LumeNoteTheme.ink)

                        VStack(spacing: 0) {
                            ForEach(Array((grouped[day] ?? []).enumerated()), id: \.element.id) { index, reminder in
                                HistoryRow(reminder: reminder) {
                                    selectedReminder = reminder
                                }
                                if index < (grouped[day] ?? []).count - 1 {
                                    ThinDivider()
                                }
                            }
                        }
                        .cueCard(padding: 0)
                    }
                }
            }
        }
    }

    private var visibleHistoryReminders: [Reminder] {
        store.historyReminders.filter { reminder in
            let matchesSearch = searchText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || matchesSearch(reminder)
            let matchesDay = selectedDay == nil || Calendar.current.isDate(reminder.triggerTime, inSameDayAs: selectedDay ?? reminder.triggerTime)
            return matchesSearch && matchesDay
        }
    }

    private var historyRecordDays: Set<Date> {
        Set(store.historyReminders
            .filter { searchText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || matchesSearch($0) }
            .map { Calendar.current.startOfDay(for: $0.triggerTime) })
    }

    private func matchesSearch(_ reminder: Reminder) -> Bool {
        let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !query.isEmpty else { return true }
        return reminder.title.localizedCaseInsensitiveContains(query)
            || reminder.rawText.localizedCaseInsensitiveContains(query)
            || language.categoryText(reminder.category).localizedCaseInsensitiveContains(query)
    }
}

private struct HistoryCalendarView: View {
    @EnvironmentObject private var language: LanguageManager

    let month: Date
    let selectedDay: Date?
    let recordDays: Set<Date>
    let onPreviousMonth: () -> Void
    let onNextMonth: () -> Void
    let onSelect: (Date) -> Void
    let onClearSelection: () -> Void

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 6), count: 7)

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button(action: onPreviousMonth) {
                    Image(systemName: "chevron.left")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.ink)
                        .frame(width: 30, height: 30)
                        .background(Circle().fill(LumeNoteTheme.card))
                }
                .buttonStyle(.plain)

                Spacer()

                Text(monthTitle)
                    .font(.system(size: 15, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.ink)

                Spacer()

                Button(action: onNextMonth) {
                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.ink)
                        .frame(width: 30, height: 30)
                        .background(Circle().fill(LumeNoteTheme.card))
                }
                .buttonStyle(.plain)
            }

            LazyVGrid(columns: columns, spacing: 7) {
                ForEach(weekdaySymbols, id: \.self) { symbol in
                    Text(symbol)
                        .font(.system(size: 11, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                        .frame(height: 22)
                }

                ForEach(calendarCells.indices, id: \.self) { index in
                    if let day = calendarCells[index] {
                        dayButton(day)
                    } else {
                        Color.clear.frame(height: 34)
                    }
                }
            }

            if selectedDay != nil {
                Button(action: onClearSelection) {
                    Text(language[.all])
                        .font(.system(size: 12, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.purple)
                        .padding(.horizontal, 12)
                        .frame(height: 30)
                        .background(Capsule().fill(LumeNoteTheme.purpleSoft))
                }
                .buttonStyle(.plain)
            }
        }
        .cueCard(padding: 14, radius: 18)
    }

    private func dayButton(_ day: Date) -> some View {
        let calendar = Calendar.current
        let normalized = calendar.startOfDay(for: day)
        let hasRecord = recordDays.contains(normalized)
        let isSelected = selectedDay.map { calendar.isDate($0, inSameDayAs: day) } ?? false

        return Button {
            onSelect(day)
        } label: {
            VStack(spacing: 3) {
                Text("\(calendar.component(.day, from: day))")
                    .font(.system(size: 13, weight: .bold))
                Circle()
                    .fill(hasRecord ? (isSelected ? Color.white : LumeNoteTheme.purple) : Color.clear)
                    .frame(width: 4, height: 4)
            }
            .foregroundStyle(isSelected ? Color.white : (hasRecord ? LumeNoteTheme.ink : LumeNoteTheme.secondaryInk))
            .frame(maxWidth: .infinity)
            .frame(height: 34)
            .background(
                RoundedRectangle(cornerRadius: 10, style: .continuous)
                    .fill(isSelected ? LumeNoteTheme.purple : Color.clear)
            )
        }
        .buttonStyle(.plain)
    }

    private var monthTitle: String {
        let formatter = DateFormatter()
        formatter.locale = language.language.locale
        formatter.setLocalizedDateFormatFromTemplate(language.language == .english ? "MMMM yyyy" : "yyyyMMMM")
        return formatter.string(from: month)
    }

    private var weekdaySymbols: [String] {
        let formatter = DateFormatter()
        formatter.locale = language.language.locale
        return formatter.shortStandaloneWeekdaySymbols
    }

    private var calendarCells: [Date?] {
        let calendar = Calendar.current
        let start = calendar.startOfMonth(for: month)
        guard let range = calendar.range(of: .day, in: .month, for: start) else { return [] }
        let leading = calendar.component(.weekday, from: start) - 1
        let days = range.compactMap { day -> Date? in
            calendar.date(byAdding: .day, value: day - 1, to: start)
        }
        return Array(repeating: nil, count: leading) + days
    }
}

private struct HistoryRow: View {
    @EnvironmentObject private var language: LanguageManager

    let reminder: Reminder
    let onSelect: () -> Void

    var body: some View {
        Button(action: onSelect) {
            HStack(spacing: 12) {
                IconCircle(systemName: reminder.category.systemImage, color: iconColor, size: 32)

                VStack(alignment: .leading, spacing: 3) {
                    Text(reminder.title)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(LumeNoteTheme.ink)
                        .lineLimit(1)
                    HStack(spacing: 6) {
                        HistoryStatusBadge(status: reminder.status)
                        Text("\(language.dayTitle(reminder.triggerTime)) \(language.time(reminder.triggerTime))")
                            .font(.caption)
                            .foregroundStyle(LumeNoteTheme.secondaryInk)
                    }
                }

                Spacer()
                ImportanceBadge(importance: reminder.importance)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 13)
        }
        .buttonStyle(.plain)
    }

    private var iconName: String {
        switch reminder.status {
        case .completed: "checkmark.circle.fill"
        case .cancelled: "xmark.circle.fill"
        case .acknowledged: "pause.circle.fill"
        default: "circle.fill"
        }
    }

    private var iconColor: Color {
        switch reminder.status {
        case .completed: LumeNoteTheme.success
        case .overdue: LumeNoteTheme.warning
        case .cancelled: LumeNoteTheme.danger
        case .acknowledged: LumeNoteTheme.secondaryInk
        case .pending, .ready, .triggered: LumeNoteTheme.blue
        }
    }
}

private struct HistoryStatusBadge: View {
    @EnvironmentObject private var language: LanguageManager

    let status: ReminderStatus

    var body: some View {
        Text(language.statusText(status))
            .font(.system(size: 10, weight: .bold))
            .foregroundStyle(color)
            .padding(.horizontal, 7)
            .frame(height: 20)
            .background(Capsule().fill(color.opacity(0.12)))
    }

    private var color: Color {
        switch status {
        case .completed: LumeNoteTheme.success
        case .overdue: LumeNoteTheme.warning
        case .cancelled: LumeNoteTheme.danger
        case .acknowledged: LumeNoteTheme.secondaryInk
        case .pending, .ready, .triggered: LumeNoteTheme.blue
        }
    }
}

private struct InsightsPanel: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    @State private var selectedRange: InsightRange = .thisMonth
    @State private var customStart = Calendar.current.date(byAdding: .day, value: -7, to: .now) ?? .now
    @State private var customEnd = Date()

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            HStack {
                Spacer()
                Menu {
                    ForEach(InsightRange.allCases) { range in
                        Button(rangeTitle(range)) {
                            selectedRange = range
                        }
                    }
                } label: {
                    HStack(spacing: 8) {
                        Text(rangeTitle(selectedRange))
                            .font(.system(size: 13, weight: .semibold))
                        Image(systemName: "chevron.down")
                            .font(.system(size: 10, weight: .bold))
                    }
                    .foregroundStyle(LumeNoteTheme.ink)
                    .padding(.horizontal, 16)
                    .frame(height: 38)
                    .background(Capsule().fill(LumeNoteTheme.card))
                }
                Spacer()
            }

            if selectedRange == .custom {
                VStack(spacing: 0) {
                    DatePicker(language[.startDate], selection: $customStart, displayedComponents: .date)
                        .datePickerStyle(.compact)
                        .tint(LumeNoteTheme.purple)
                        .padding(.horizontal, 12)
                        .frame(minHeight: 44)
                    ThinDivider()
                    DatePicker(language[.endDate], selection: $customEnd, displayedComponents: .date)
                        .datePickerStyle(.compact)
                        .tint(LumeNoteTheme.purple)
                        .padding(.horizontal, 12)
                        .frame(minHeight: 44)
                }
                .background(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .fill(LumeNoteTheme.card)
                        .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                )
            }

            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 2), spacing: 10) {
                MetricCard(value: "\(insightReminders.count)", title: language[.createdCount], color: LumeNoteTheme.purple)
                MetricCard(value: "\(completedCount)", title: language[.completedCount], color: LumeNoteTheme.success)
                MetricCard(value: "\(overdueCount)", title: language[.overdue], color: LumeNoteTheme.warning)
                MetricCard(value: "\(completionRate)%", title: language[.completionRate], color: LumeNoteTheme.blue)
            }

            VStack(alignment: .leading, spacing: 14) {
                Text(language[.yourInsights])
                    .font(.system(size: 17, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.ink)

                InsightRow(systemImage: "moon.stars.fill", color: LumeNoteTheme.purple, text: language[.insightNight])
                InsightRow(systemImage: "clock.fill", color: LumeNoteTheme.blue, text: language[.insightMorning])
                InsightRow(systemImage: "calendar.badge.clock", color: LumeNoteTheme.warning, text: language[.insightMeetings])
            }

            VStack(alignment: .leading, spacing: 16) {
                Text(language[.taskDistribution])
                    .font(.system(size: 17, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.ink)

                HStack(spacing: 24) {
                    DistributionRing(values: distributionValues)
                        .frame(width: 126, height: 126)

                    VStack(alignment: .leading, spacing: 12) {
                        DistributionLegend(color: LumeNoteTheme.purple, title: language[.meeting], value: percentageText(for: .meeting))
                        DistributionLegend(color: LumeNoteTheme.blue, title: language[.work], value: percentageText(for: .work))
                        DistributionLegend(color: LumeNoteTheme.warning, title: language[.personal], value: percentageText(for: .personal))
                        DistributionLegend(color: LumeNoteTheme.secondaryInk.opacity(0.6), title: language[.other], value: percentageText(for: .other))
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    private var insightReminders: [Reminder] {
        store.historyReminders.filter { reminder in
            let interval = selectedInterval
            return reminder.createdAt >= interval.start && reminder.createdAt < interval.end
        }
    }

    private var completedCount: Int {
        insightReminders.filter { $0.status == .completed }.count
    }

    private var overdueCount: Int {
        insightReminders.filter { $0.status == .overdue }.count
    }

    private var completionRate: Int {
        guard !insightReminders.isEmpty else { return 0 }
        return Int((Double(completedCount) / Double(insightReminders.count) * 100).rounded())
    }

    private var distributionValues: [Double] {
        [.meeting, .work, .personal, .other].map { category in
            Double(categoryCount(category))
        }
    }

    private var selectedInterval: (start: Date, end: Date) {
        let calendar = Calendar.current
        switch selectedRange {
        case .thisMonth:
            let start = calendar.startOfMonth(for: .now)
            let end = calendar.date(byAdding: .month, value: 1, to: start) ?? .now
            return (start, end)
        case .thisYear:
            let components = calendar.dateComponents([.year], from: .now)
            let start = calendar.date(from: components) ?? calendar.startOfDay(for: .now)
            let end = calendar.date(byAdding: .year, value: 1, to: start) ?? .now
            return (start, end)
        case .lastSevenDays:
            let end = calendar.date(byAdding: .day, value: 1, to: calendar.startOfDay(for: .now)) ?? .now
            let start = calendar.date(byAdding: .day, value: -6, to: calendar.startOfDay(for: .now)) ?? .now
            return (start, end)
        case .custom:
            let start = calendar.startOfDay(for: min(customStart, customEnd))
            let endDay = calendar.startOfDay(for: max(customStart, customEnd))
            let end = calendar.date(byAdding: .day, value: 1, to: endDay) ?? endDay
            return (start, end)
        }
    }

    private func rangeTitle(_ range: InsightRange) -> String {
        switch range {
        case .thisMonth:
            language[.thisMonth]
        case .thisYear:
            language[.thisYear]
        case .lastSevenDays:
            language[.lastSevenDays]
        case .custom:
            language[.customRange]
        }
    }

    private func categoryCount(_ category: ReminderCategory) -> Int {
        insightReminders.filter { $0.category == category }.count
    }

    private func percentageText(for category: ReminderCategory) -> String {
        guard !insightReminders.isEmpty else { return "0%" }
        let percentage = Double(categoryCount(category)) / Double(insightReminders.count) * 100
        return "\(Int(percentage.rounded()))%"
    }
}

private struct InsightRow: View {
    let systemImage: String
    let color: Color
    let text: String

    var body: some View {
        HStack(spacing: 12) {
            IconCircle(systemName: systemImage, color: color, size: 36)
            Text(text)
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
                .fixedSize(horizontal: false, vertical: true)
            Spacer()
        }
        .cueCard(padding: 12, radius: 16)
    }
}

private struct DistributionRing: View {
    let values: [Double]

    private let colors: [Color] = [
        LumeNoteTheme.purple,
        LumeNoteTheme.blue,
        LumeNoteTheme.warning,
        LumeNoteTheme.secondaryInk.opacity(0.6)
    ]

    var body: some View {
        ZStack {
            Circle()
                .stroke(LumeNoteTheme.line, lineWidth: 22)
            if total > 0 {
                ForEach(values.indices, id: \.self) { index in
                    ringSegment(
                        from: startFraction(for: index),
                        to: endFraction(for: index),
                        color: colors[index]
                    )
                }
            }
        }
        .rotationEffect(.degrees(-90))
    }

    private var total: Double {
        values.reduce(0, +)
    }

    private func startFraction(for index: Int) -> CGFloat {
        guard total > 0 else { return 0 }
        let prefix = values.prefix(index).reduce(0, +)
        return CGFloat(prefix / total)
    }

    private func endFraction(for index: Int) -> CGFloat {
        guard total > 0 else { return 0 }
        let prefix = values.prefix(index + 1).reduce(0, +)
        return CGFloat(prefix / total)
    }

    private func ringSegment(from: CGFloat, to: CGFloat, color: Color) -> some View {
        Circle()
            .trim(from: from, to: to)
            .stroke(color, style: StrokeStyle(lineWidth: 22, lineCap: .butt))
    }
}

private struct DistributionLegend: View {
    let color: Color
    let title: String
    let value: String

    var body: some View {
        HStack(spacing: 8) {
            Circle()
                .fill(color)
                .frame(width: 9, height: 9)
            Text(title)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.ink)
            Spacer(minLength: 12)
            Text(value)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
        }
        .frame(minWidth: 134)
    }
}

private extension Calendar {
    func startOfMonth(for date: Date) -> Date {
        let components = dateComponents([.year, .month], from: date)
        return self.date(from: components) ?? startOfDay(for: date)
    }
}
