import SwiftUI

struct TodayView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    let openSettings: () -> Void

    @State private var draft = ""
    @State private var showingNewReminder = false
    @State private var selectedReminder: Reminder?
    @State private var snoozeMessage: String?
    @State private var completionCandidate: Reminder?
    @State private var quickConfirmation: QuickReminderDraft?
    @State private var highlightedReminderID: UUID?
    @State private var createdFeedback: CreatedReminderFeedback?

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 22) {
                        PageHeader(title: language[.today], subtitle: language.headerDate(.now)) {
                            EmptyView()
                        }

                        activeAlertsSection
                        timelineSection
                        overdueSection
                        completedTodaySection
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 18)
                    .padding(.bottom, 104)
                }
            }
            .safeAreaInset(edge: .bottom) {
                quickComposer
                    .padding(.horizontal, 20)
                    .padding(.bottom, 8)
            }
            .overlay(alignment: .bottom) {
                if let createdFeedback {
                    CreatedReminderToast(feedback: createdFeedback)
                        .environmentObject(language)
                        .padding(.horizontal, 20)
                        .padding(.bottom, 86)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .sheet(isPresented: $showingNewReminder) {
                NewReminderView(initialText: draft)
                    .environmentObject(store)
                    .environmentObject(language)
            }
            .sheet(item: $selectedReminder) { reminder in
                ReminderDetailView(reminderID: reminder.id)
                    .environmentObject(store)
                    .environmentObject(language)
            }
            .sheet(item: $quickConfirmation) { draft in
                QuickReminderConfirmSheet(draft: draft, onCancel: {
                    quickConfirmation = nil
                }, onConfirm: { editedDraft in
                    confirmQuickReminder(editedDraft)
                })
                .environmentObject(language)
            }
            .alert(language[.snooze], isPresented: Binding(
                get: { snoozeMessage != nil },
                set: { if !$0 { snoozeMessage = nil } }
            )) {
                Button(language[.done], role: .cancel) {
                    snoozeMessage = nil
                }
            } message: {
                Text(snoozeMessage ?? "")
            }
            .alert(language[.completeConfirmTitle], isPresented: Binding(
                get: { completionCandidate != nil },
                set: { if !$0 { completionCandidate = nil } }
            )) {
                Button(language[.cancel], role: .cancel) {
                    completionCandidate = nil
                }
                Button(language[.confirm]) {
                    if let reminder = completionCandidate {
                        store.complete(reminder.id)
                    }
                    completionCandidate = nil
                }
            }
            .onAppear {
                store.refreshDueStates()
            }
        }
    }

    private var activeAlertsSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            CountedSectionLabel(title: language[.activeAlerts], count: store.activeReminders.count, color: LumeNoteTheme.danger)

            if store.activeReminders.isEmpty {
                EmptyState(title: language[.noActiveAlerts], systemImage: "bell.slash")
            } else {
                ForEach(store.activeReminders) { reminder in
                    ActiveReminderCard(reminder: reminder, onSelect: {
                        selectedReminder = reminder
                    }, onComplete: {
                        completionCandidate = reminder
                    }, onSnooze: {
                        store.snooze(reminder.id)
                        snoozeMessage = language.format(.snoozeAgainFormat, ReminderRuleSettings.snoozeMinutes)
                    }, onToggleImportance: {
                        store.toggleImportance(reminder.id)
                    })
                }
            }
        }
    }

    private var timelineSection: some View {
        let todayReminders = store.reminders(on: .now)
            .filter { $0.isScheduled && $0.triggerTime > .now }

        return VStack(alignment: .leading, spacing: 10) {
            CountedSectionLabel(title: language[.todayTimeline], count: todayReminders.count, color: LumeNoteTheme.purple)

            if todayReminders.isEmpty {
                EmptyState(title: language[.noUpcoming], systemImage: "calendar")
            } else {
                VStack(spacing: 0) {
                    ForEach(Array(todayReminders.enumerated()), id: \.element.id) { index, reminder in
                        TimelineRow(reminder: reminder, onSelect: {
                            selectedReminder = reminder
                        }, onToggleImportance: {
                            store.toggleImportance(reminder.id)
                        }, isHighlighted: highlightedReminderID == reminder.id)
                        if index < todayReminders.count - 1 {
                            ThinDivider(color: LumeNoteTheme.purple.opacity(0.18))
                        }
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .fill(
                            LinearGradient(
                                colors: [
                                    LumeNoteTheme.purpleSoft.opacity(0.88),
                                    LumeNoteTheme.blue.opacity(0.08)
                                ],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: LumeNoteTheme.purple.opacity(0.08), radius: 16, y: 8)
                )
            }
        }
    }

    private var overdueSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            CountedSectionLabel(title: language[.todayOverdue], count: store.overdueReminders.count, color: LumeNoteTheme.warning)

            if store.overdueReminders.isEmpty {
                EmptyState(title: language[.noOverdue], systemImage: "clock.badge.checkmark")
            } else {
                VStack(spacing: 0) {
                    ForEach(Array(store.overdueReminders.enumerated()), id: \.element.id) { index, reminder in
                        OverdueRow(reminder: reminder, onSelect: {
                            selectedReminder = reminder
                        }, onToggleImportance: {
                            store.toggleImportance(reminder.id)
                        })
                        if index < store.overdueReminders.count - 1 {
                            ThinDivider(color: LumeNoteTheme.warning.opacity(0.20))
                        }
                    }
                }
                .padding(.vertical, 2)
                .background(
                    RoundedRectangle(cornerRadius: 22, style: .continuous)
                        .fill(
                            LinearGradient(
                                colors: [
                                    LumeNoteTheme.warning.opacity(0.16),
                                    LumeNoteTheme.card
                                ],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: LumeNoteTheme.warning.opacity(0.10), radius: 16, y: 8)
                )
            }
        }
    }

    private var completedTodaySection: some View {
        VStack(alignment: .leading, spacing: 10) {
            CountedSectionLabel(title: language[.completedToday], count: store.todayCompletedReminders.count, color: LumeNoteTheme.success)

            if store.todayCompletedReminders.isEmpty {
                EmptyState(title: language[.noCompletedToday], systemImage: "checkmark.circle")
            } else {
                VStack(spacing: 0) {
                    ForEach(Array(store.todayCompletedReminders.enumerated()), id: \.element.id) { index, reminder in
                        CompletedTodayRow(reminder: reminder) {
                            selectedReminder = reminder
                        }
                        if index < store.todayCompletedReminders.count - 1 {
                            ThinDivider()
                        }
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .fill(LumeNoteTheme.card)
                        .shadow(color: LumeNoteTheme.success.opacity(0.08), radius: 16, y: 8)
                )
            }
        }
    }

    private var quickComposer: some View {
        HStack(spacing: 10) {
            TextField(language[.writeSomething], text: $draft, axis: .vertical)
                .lineLimit(1...3)
                .font(.system(size: 15, weight: .medium))
                .padding(.horizontal, 14)
                .frame(minHeight: 48)
                .background(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .fill(LumeNoteTheme.card)
                        .shadow(color: Color.black.opacity(0.07), radius: 14, y: 6)
                )
                .onSubmit(createQuickReminder)

            Button(action: createQuickReminder) {
                Image(systemName: "paperplane.fill")
                    .font(.system(size: 17, weight: .bold))
                    .foregroundStyle(Color.white)
                    .frame(width: 48, height: 48)
                    .background(Circle().fill(LumeNoteTheme.purple))
                    .shadow(color: LumeNoteTheme.purple.opacity(0.30), radius: 16, y: 6)
            }
            .buttonStyle(.plain)
        }
    }

    private func createQuickReminder() {
        let trimmed = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty {
            showingNewReminder = true
            return
        }
        quickConfirmation = QuickReminderDraft(text: trimmed)
    }

    private func confirmQuickReminder(_ editedDraft: QuickReminderEditedDraft) {
        withAnimation(.spring(response: 0.36, dampingFraction: 0.86)) {
            if let reminder = store.add(
                rawText: editedDraft.rawText,
                triggerTime: editedDraft.triggerTime,
                eventTime: editedDraft.eventTime,
                deadlineTime: editedDraft.deadlineTime,
                title: editedDraft.title,
                category: editedDraft.category,
                importance: editedDraft.importance,
                remindBeforeMinutes: editedDraft.remindBeforeMinutes,
                location: editedDraft.location
            ) {
                highlightedReminderID = reminder.id
                createdFeedback = CreatedReminderFeedback(reminder: reminder)
            }
        }
        NotificationScheduler.shared.requestAuthorization()
        draft = ""
        quickConfirmation = nil

        DispatchQueue.main.asyncAfter(deadline: .now() + 2.6) {
            withAnimation(.easeOut(duration: 0.25)) {
                highlightedReminderID = nil
                createdFeedback = nil
            }
        }
    }
}

private struct CountedSectionLabel: View {
    let title: String
    let count: Int
    let color: Color

    var body: some View {
        HStack(spacing: 6) {
            SectionLabel(title: title, color: color)
            Text("\(count)")
                .font(.system(size: 10, weight: .bold))
                .foregroundStyle(Color.white)
                .frame(width: 18, height: 18)
                .background(Circle().fill(color))
        }
    }
}

private struct QuickReminderDraft: Identifiable {
    let id = UUID()
    let text: String
    let parsed: ReminderParseResult

    init(text: String) {
        self.text = text
        self.parsed = ReminderParser.parse(text)
    }
}

private struct QuickReminderEditedDraft {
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

private struct CreatedReminderFeedback: Identifiable {
    let id: UUID
    let title: String
    let triggerTime: Date
    let category: ReminderCategory
    let importance: ReminderImportance

    init(reminder: Reminder) {
        id = reminder.id
        title = reminder.title
        triggerTime = reminder.triggerTime
        category = reminder.category
        importance = reminder.importance
    }
}

private struct QuickReminderConfirmSheet: View {
    @EnvironmentObject private var language: LanguageManager

    let draft: QuickReminderDraft
    let onCancel: () -> Void
    let onConfirm: (QuickReminderEditedDraft) -> Void

    @State private var title: String
    @State private var triggerTime: Date
    @State private var eventTime: Date?
    @State private var deadlineTime: Date?
    @State private var category: ReminderCategory
    @State private var importance: ReminderImportance
    @State private var remindBeforeMinutes: Int
    @State private var location: String
    @State private var showingCustomMinutes = false
    @State private var customMinutesText = ""

    private let remindBeforeOptions = [0, 5, 10, 15, 30, 60]

    init(
        draft: QuickReminderDraft,
        onCancel: @escaping () -> Void,
        onConfirm: @escaping (QuickReminderEditedDraft) -> Void
    ) {
        self.draft = draft
        self.onCancel = onCancel
        self.onConfirm = onConfirm
        _title = State(initialValue: draft.parsed.title)
        _triggerTime = State(initialValue: draft.parsed.triggerTime)
        _eventTime = State(initialValue: draft.parsed.eventTime)
        _deadlineTime = State(initialValue: draft.parsed.deadlineTime)
        _category = State(initialValue: draft.parsed.category)
        _importance = State(initialValue: draft.parsed.importance)
        _remindBeforeMinutes = State(initialValue: draft.parsed.remindBeforeMinutes)
        _location = State(initialValue: draft.parsed.location ?? "")
    }

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 12) {
                        SectionLabel(title: language[.confirmReminder], color: LumeNoteTheme.purple)

                        VStack(spacing: 0) {
                            ConfirmEditableRow(title: language[.title], systemImage: "textformat") {
                                TextField(language[.title], text: $title)
                                    .font(.system(size: 14, weight: .bold))
                                    .multilineTextAlignment(.trailing)
                                    .foregroundStyle(LumeNoteTheme.ink)
                            }
                            ThinDivider()
                            ConfirmEditableRow(title: language[.reminderTime], systemImage: "bell.badge") {
                                compactDateTimePicker(selection: $triggerTime)
                            }
                            if eventTime != nil {
                                ThinDivider()
                                ConfirmEditableRow(title: language[.eventTime], systemImage: "calendar.badge.clock") {
                                    compactDateTimePicker(selection: eventTimeBinding)
                                }
                            }
                            if deadlineTime != nil {
                                ThinDivider()
                                ConfirmEditableRow(title: language[.deadlineTime], systemImage: "flag.fill") {
                                    compactDateTimePicker(selection: deadlineTimeBinding)
                                }
                            }
                            ThinDivider()
                            ConfirmEditableRow(title: language[.category], systemImage: category.systemImage) {
                                Menu {
                                    ForEach(ReminderCategory.allCases) { item in
                                        Button(language.categoryText(item)) {
                                            category = item
                                        }
                                    }
                                } label: {
                                    ConfirmValue(text: language.categoryText(category))
                                }
                            }
                            ThinDivider()
                            ConfirmEditableRow(title: language[.important], systemImage: "exclamationmark.circle.fill") {
                                Menu {
                                    Button(language[.important]) {
                                        importance = .important
                                    }
                                    Button(language[.normal]) {
                                        importance = .normal
                                    }
                                } label: {
                                    ImportanceBadge(importance: importance)
                                }
                            }
                            ThinDivider()
                            ConfirmEditableRow(title: language[.remindBefore], systemImage: "clock") {
                                Menu {
                                    ForEach(remindBeforeOptions, id: \.self) { option in
                                        Button(language.format(.minutesFormat, option)) {
                                            setRemindBefore(option)
                                        }
                                    }
                                    Button(language[.custom]) {
                                        customMinutesText = "\(remindBeforeMinutes)"
                                        showingCustomMinutes = true
                                    }
                                } label: {
                                    ConfirmValue(text: language.format(.minutesFormat, remindBeforeMinutes))
                                }
                            }
                            if !location.isEmpty {
                                ThinDivider()
                                ConfirmEditableRow(title: language[.location], systemImage: "mappin.and.ellipse") {
                                    TextField(language[.location], text: $location)
                                        .font(.system(size: 14, weight: .bold))
                                        .multilineTextAlignment(.trailing)
                                        .foregroundStyle(LumeNoteTheme.ink)
                                }
                            }
                        }
                        .background(
                            RoundedRectangle(cornerRadius: 18, style: .continuous)
                                .fill(LumeNoteTheme.card)
                                .shadow(color: Color.black.opacity(0.05), radius: 16, y: 8)
                        )

                        HStack(spacing: 10) {
                            Button(action: onCancel) {
                                Text(language[.cancel])
                                    .font(.system(size: 15, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 46)
                                    .background(RoundedRectangle(cornerRadius: 15, style: .continuous).fill(LumeNoteTheme.card))
                            }
                            .buttonStyle(.plain)

                            Button {
                                onConfirm(editedDraft)
                            } label: {
                                Text(language[.confirm])
                                    .font(.system(size: 15, weight: .bold))
                                    .foregroundStyle(Color.white)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 46)
                                    .background(RoundedRectangle(cornerRadius: 15, style: .continuous).fill(LumeNoteTheme.purple))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(20)
                }
            }
            .navigationTitle(language[.newReminder])
            .cueInlineNavigationTitle()
            .alert(language[.customMinutes], isPresented: $showingCustomMinutes) {
                TextField(language[.customMinutes], text: $customMinutesText)
                    .keyboardType(.numberPad)
                Button(language[.cancel], role: .cancel) {}
                Button(language[.confirm]) {
                    if let value = Int(customMinutesText.trimmingCharacters(in: .whitespacesAndNewlines)) {
                        setRemindBefore(max(0, value))
                    }
                }
            }
        }
    }

    private var eventTimeBinding: Binding<Date> {
        Binding(
            get: { eventTime ?? triggerTime },
            set: { newValue in
                eventTime = newValue
                updateTriggerTime(from: newValue)
            }
        )
    }

    private var deadlineTimeBinding: Binding<Date> {
        Binding(
            get: { deadlineTime ?? triggerTime },
            set: { newValue in
                deadlineTime = newValue
                updateTriggerTime(from: newValue)
            }
        )
    }

    private var editedDraft: QuickReminderEditedDraft {
        QuickReminderEditedDraft(
            rawText: draft.text,
            title: title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? draft.parsed.title : title,
            triggerTime: triggerTime,
            eventTime: eventTime,
            deadlineTime: deadlineTime,
            category: category,
            importance: importance,
            remindBeforeMinutes: remindBeforeMinutes,
            location: location.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : location
        )
    }

    private func setRemindBefore(_ minutes: Int) {
        remindBeforeMinutes = minutes
        if let eventTime {
            updateTriggerTime(from: eventTime)
        } else if let deadlineTime {
            updateTriggerTime(from: deadlineTime)
        }
    }

    private func updateTriggerTime(from targetTime: Date) {
        guard remindBeforeMinutes > 0 else {
            triggerTime = targetTime
            return
        }
        triggerTime = Calendar.current.date(
            byAdding: .minute,
            value: -remindBeforeMinutes,
            to: targetTime
        ) ?? targetTime
    }

    private func compactDateTimePicker(selection: Binding<Date>) -> some View {
        HStack(spacing: 2) {
            DatePicker("", selection: selection, displayedComponents: .date)
                .labelsHidden()
                .datePickerStyle(.compact)
                .tint(LumeNoteTheme.purple)
            DatePicker("", selection: selection, displayedComponents: .hourAndMinute)
                .labelsHidden()
                .datePickerStyle(.compact)
                .environment(\.locale, Locale(identifier: "en_GB"))
                .tint(LumeNoteTheme.purple)
        }
    }
}

private struct ConfirmEditableRow<Content: View>: View {
    let title: String
    let systemImage: String
    let content: Content

    init(title: String, systemImage: String, @ViewBuilder content: () -> Content) {
        self.title = title
        self.systemImage = systemImage
        self.content = content()
    }

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: systemImage)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(LumeNoteTheme.purple)
                .frame(width: 18)
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.ink)
            Spacer()
            content
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
    }
}

private struct ConfirmValue: View {
    let text: String

    var body: some View {
        HStack(spacing: 5) {
            Text(text)
                .font(.system(size: 14, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
            Image(systemName: "chevron.down")
                .font(.system(size: 9, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.7))
        }
    }
}

private struct CreatedReminderToast: View {
    @EnvironmentObject private var language: LanguageManager

    let feedback: CreatedReminderFeedback

    var body: some View {
        HStack(spacing: 12) {
            IconCircle(systemName: feedback.category.systemImage, color: feedback.category.tint, size: 34)
            VStack(alignment: .leading, spacing: 3) {
                Text(Calendar.current.isDateInToday(feedback.triggerTime) ? language[.addedToToday] : language[.addedToSchedule])
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.purple)
                Text(feedback.title)
                    .font(.system(size: 15, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.ink)
                    .lineLimit(1)
                Text("\(language.dayTitle(feedback.triggerTime)) \(language.time(feedback.triggerTime))")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(LumeNoteTheme.secondaryInk)
            }
            Spacer()
            ImportanceBadge(importance: feedback.importance)
        }
        .cueCard(padding: 12, radius: 18)
        .shadow(color: LumeNoteTheme.purple.opacity(0.12), radius: 18, y: 8)
    }
}

private struct ActiveReminderCard: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    let reminder: Reminder
    let onSelect: () -> Void
    let onComplete: () -> Void
    let onSnooze: () -> Void
    let onToggleImportance: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top, spacing: 12) {
                Button(action: onSelect) {
                    HStack(alignment: .top, spacing: 12) {
                        IconCircle(systemName: reminder.category.systemImage, color: reminder.category.tint)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(reminder.title)
                                .font(.system(size: 18, weight: .bold))
                                .foregroundStyle(LumeNoteTheme.ink)
                                .lineLimit(2)
                            ReminderTimeSummary(reminder: reminder)
                            if let location = reminder.location, !location.isEmpty {
                                Text(location)
                                    .font(.caption)
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                            }
                        }
                        Spacer(minLength: 0)
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .frame(maxWidth: .infinity)

                ImportanceToggle(importance: reminder.importance, action: onToggleImportance)
            }

            HStack(spacing: 8) {
                CompactReminderActionButton(title: language[.done], systemImage: "checkmark", color: LumeNoteTheme.success) {
                    onComplete()
                }
                if reminder.status == .triggered {
                    CompactReminderActionButton(title: language[.snooze], systemImage: "clock", color: LumeNoteTheme.warning) {
                        onSnooze()
                    }
                }
                CompactReminderActionButton(title: language[.stop], systemImage: "stop.fill", color: LumeNoteTheme.danger) {
                    store.stop(reminder.id)
                }
                Spacer(minLength: 0)
                Text(language.format(.remindersSentFormat, max(reminder.nagCount, 1)))
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(Color.white)
                    .padding(.horizontal, 10)
                    .frame(height: 24)
                    .background(Capsule().fill(LumeNoteTheme.danger))
            }
        }
        .padding(14)
        .background(
            RoundedRectangle(cornerRadius: 22, style: .continuous)
                .fill(
                    LumeNoteTheme.danger.opacity(0.14)
                )
                .shadow(color: LumeNoteTheme.danger.opacity(0.12), radius: 18, y: 8)
        )
        .contentShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        .onTapGesture(perform: onSelect)
    }
}

private struct OverdueRow: View {
    let reminder: Reminder
    let onSelect: () -> Void
    let onToggleImportance: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onSelect) {
                HStack(spacing: 12) {
                    IconCircle(systemName: reminder.category.systemImage, color: LumeNoteTheme.warning, size: 30)

                    VStack(alignment: .leading, spacing: 3) {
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

            ImportanceToggle(importance: reminder.importance, action: onToggleImportance)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
    }
}

private struct TimelineRow: View {
    let reminder: Reminder
    let onSelect: () -> Void
    let onToggleImportance: () -> Void
    var isHighlighted = false

    var body: some View {
        HStack(spacing: 12) {
            Button(action: onSelect) {
                HStack(spacing: 12) {
                    IconCircle(systemName: reminder.category.systemImage, color: reminder.category.tint, size: 30)

                    VStack(alignment: .leading, spacing: 3) {
                        Text(reminder.title)
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(reminder.status == .acknowledged ? LumeNoteTheme.secondaryInk : LumeNoteTheme.ink)
                            .lineLimit(1)
                        ReminderTimeSummary(reminder: reminder)
                    }

                    Spacer(minLength: 0)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity)

            ImportanceToggle(importance: reminder.importance, action: onToggleImportance)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(isHighlighted ? LumeNoteTheme.success.opacity(0.16) : Color.clear)
        )
    }
}

private struct CompletedTodayRow: View {
    @EnvironmentObject private var language: LanguageManager

    let reminder: Reminder
    let onSelect: () -> Void

    var body: some View {
        Button(action: onSelect) {
            HStack(spacing: 12) {
                IconCircle(systemName: "checkmark.circle.fill", color: LumeNoteTheme.success, size: 30)
                VStack(alignment: .leading, spacing: 3) {
                    Text(reminder.title)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(LumeNoteTheme.ink)
                        .lineLimit(1)
                    Text("\(language[.completion]) · \(language.dayTitle(reminder.triggerTime)) \(language.time(reminder.triggerTime))")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
                Spacer()
                ImportanceBadge(importance: reminder.importance)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 12)
        }
        .buttonStyle(.plain)
    }
}
