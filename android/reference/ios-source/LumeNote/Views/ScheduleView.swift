import SwiftUI

private enum ScheduleMode: String, CaseIterable, Identifiable {
    case list
    case calendar

    var id: String { rawValue }
}

private enum ScheduleFilter: String, CaseIterable, Identifiable {
    case all
    case important
    case normal

    var id: String { rawValue }
}

struct ScheduleView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    @State private var filter: ScheduleFilter = .all
    @State private var showingNewReminder = false
    @State private var selectedReminder: Reminder?
    @State private var collapsedDays: Set<Date> = []
    @State private var isSearching = false
    @State private var searchText = ""

    var body: some View {
        NavigationStack {
            ZStack(alignment: .bottomTrailing) {
                LumeNoteBackground(variant: .lavender)

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 20) {
                        PageHeader(title: language[.schedule]) {
                            Button {
                                withAnimation(.spring(response: 0.28, dampingFraction: 0.86)) {
                                    isSearching.toggle()
                                    if !isSearching {
                                        searchText = ""
                                    }
                                }
                            } label: {
                                Image(systemName: isSearching ? "xmark" : "magnifyingglass")
                                    .font(.system(size: 18, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.ink)
                                    .frame(width: 34, height: 34)
                                    .background(Circle().fill(LumeNoteTheme.card))
                            }
                            .buttonStyle(.plain)
                        }

                        if isSearching {
                            searchBar
                                .transition(.opacity.combined(with: .move(edge: .top)))
                        }

                        filterBar
                        scheduleList
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 22)
                    .padding(.bottom, 104)
                }

                Button {
                    showingNewReminder = true
                } label: {
                    Image(systemName: "plus")
                        .font(.system(size: 24, weight: .semibold))
                        .foregroundStyle(Color.white)
                        .frame(width: 58, height: 58)
                        .background(Circle().fill(LumeNoteTheme.purple))
                        .shadow(color: LumeNoteTheme.purple.opacity(0.32), radius: 18, y: 8)
                }
                .buttonStyle(.plain)
                .padding(.trailing, 22)
                .padding(.bottom, 22)
            }
            .sheet(isPresented: $showingNewReminder) {
                NewReminderView(initialText: "")
                    .environmentObject(store)
                    .environmentObject(language)
            }
            .sheet(item: $selectedReminder) { reminder in
                ReminderDetailView(reminderID: reminder.id)
                    .environmentObject(store)
                    .environmentObject(language)
            }
        }
    }

    private var filterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                FilterChip(title: language[.all], value: ScheduleFilter.all, selection: $filter)
                FilterChip(title: language[.important], value: ScheduleFilter.important, selection: $filter)
                FilterChip(title: language[.normal], value: ScheduleFilter.normal, selection: $filter)
            }
        }
    }

    private var searchBar: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
            TextField(language[.searchPlaceholder], text: $searchText)
                .font(.system(size: 14, weight: .medium))
                .textInputAutocapitalization(.never)
                .disableAutocorrection(true)
            if !searchText.isEmpty {
                Button {
                    searchText = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.75))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 12)
        .frame(height: 42)
        .background(
            RoundedRectangle(cornerRadius: 15, style: .continuous)
                .fill(LumeNoteTheme.card)
        )
    }

    private var scheduleList: some View {
        let reminders = visibleReminders
        let grouped = Dictionary(grouping: reminders) { Calendar.current.startOfDay(for: $0.triggerTime) }
        let days = grouped.keys.sorted()

        return VStack(alignment: .leading, spacing: 14) {
            if reminders.isEmpty {
                EmptyState(title: emptyTitle, systemImage: "calendar.badge.exclamationmark")
            } else {
                ForEach(days, id: \.self) { day in
                    VStack(alignment: .leading, spacing: 8) {
                        HStack(spacing: 4) {
                            Text(language.scheduleDayTitle(day))
                                .font(.system(size: 14, weight: .bold))
                                .foregroundStyle(LumeNoteTheme.purple)
                            Text("· \(language.fullDate(day))")
                                .font(.system(size: 12, weight: .semibold))
                                .foregroundStyle(LumeNoteTheme.secondaryInk)
                            Spacer()
                            Button {
                                toggleDay(day)
                            } label: {
                                Image(systemName: collapsedDays.contains(day) ? "chevron.right" : "chevron.down")
                                    .font(.system(size: 12, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.7))
                                    .frame(width: 30, height: 30)
                                    .background(Circle().fill(LumeNoteTheme.card))
                            }
                            .buttonStyle(.plain)
                        }

                        if !collapsedDays.contains(day) {
                            VStack(spacing: 0) {
                                ForEach(Array((grouped[day] ?? []).enumerated()), id: \.element.id) { index, reminder in
                                    ScheduleRow(reminder: reminder) {
                                        selectedReminder = reminder
                                    }
                                    if index < (grouped[day] ?? []).count - 1 {
                                        ThinDivider()
                                    }
                                }
                            }
                            .cueCard(padding: 0)
                            .transition(.opacity.combined(with: .move(edge: .top)))
                        }
                    }
                }
            }
        }
    }

    private func toggleDay(_ day: Date) {
        withAnimation(.easeInOut(duration: 0.18)) {
            if collapsedDays.contains(day) {
                collapsedDays.remove(day)
            } else {
                collapsedDays.insert(day)
            }
        }
    }

    private var filteredReminders: [Reminder] {
        switch filter {
        case .all:
            store.upcomingReminders
        case .important:
            store.upcomingReminders.filter { $0.importance == .important }
        case .normal:
            store.upcomingReminders.filter { $0.importance == .normal }
        }
    }

    private var visibleReminders: [Reminder] {
        let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !query.isEmpty else {
            return filteredReminders
        }
        let keywords = query
            .split(whereSeparator: \.isWhitespace)
            .map(String.init)
            .filter { !$0.isEmpty }
        guard !keywords.isEmpty else {
            return filteredReminders
        }
        return filteredReminders.filter { reminder in
            keywords.allSatisfy { reminder.title.localizedCaseInsensitiveContains($0) }
        }
    }

    private var emptyTitle: String {
        switch filter {
        case .all:
            language[.noUpcoming]
        case .important:
            language[.noImportantReminders]
        case .normal:
            language[.noNormalReminders]
        }
    }
}

private struct ScheduleRow: View {
    @EnvironmentObject private var store: ReminderStore

    let reminder: Reminder
    let onSelect: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onSelect) {
                HStack(spacing: 12) {
                    IconCircle(systemName: reminder.category.systemImage, color: reminder.category.tint, size: 32)

                    VStack(alignment: .leading, spacing: 4) {
                        Text(reminder.title)
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(LumeNoteTheme.ink)
                            .lineLimit(1)
                        ReminderTimeSummary(reminder: reminder)
                    }

                    Spacer(minLength: 0)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity)

            VStack(alignment: .trailing, spacing: 6) {
                ImportanceToggle(importance: reminder.importance) {
                    store.toggleImportance(reminder.id)
                }
                if reminder.isRecurring {
                    Image(systemName: "arrow.triangle.2.circlepath")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 13)
    }
}
