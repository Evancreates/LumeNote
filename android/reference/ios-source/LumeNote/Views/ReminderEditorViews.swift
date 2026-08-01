import SwiftUI

struct NewReminderView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager
    @Environment(\.dismiss) private var dismiss

    @State private var text: String
    @State private var triggerTime: Date
    @State private var isImportant = false
    @State private var remindBeforeMinutes = 0
    @State private var repeatRule: RepeatRule = .none
    @State private var location = ""
    @State private var category: ReminderCategory = .other

    init(initialText: String) {
        let seed = initialText.trimmingCharacters(in: .whitespacesAndNewlines)
        let parsed = ReminderParser.parse(seed.isEmpty ? "明天上午9点提醒我" : seed)
        _text = State(initialValue: seed)
        _triggerTime = State(initialValue: parsed.triggerTime)
        _isImportant = State(initialValue: parsed.importance == .important)
        _remindBeforeMinutes = State(initialValue: parsed.remindBeforeMinutes)
        _location = State(initialValue: parsed.location ?? "")
        _category = State(initialValue: parsed.category)
    }

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 22) {
                        inputCard
                        parsedSummaryCard
                        suggestedTimeCard
                        optionsCard
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 18)
                    .padding(.bottom, 28)
                }
            }
            .navigationTitle(language[.newReminder])
            .cueInlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(language[.cancel]) {
                        dismiss()
                    }
                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                }

                ToolbarItem(placement: .confirmationAction) {
                    Button(language[.save]) {
                        createReminder()
                    }
                    .fontWeight(.bold)
                    .foregroundStyle(LumeNoteTheme.purple)
                    .disabled(text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
            .onChange(of: text) { _, newText in
                applyParsedValues(from: newText)
            }
        }
    }

    private var parsed: ReminderParseResult {
        ReminderParser.parse(text)
    }

    private var inputCard: some View {
        ZStack(alignment: .bottomTrailing) {
            ZStack(alignment: .topLeading) {
                TextEditor(text: $text)
                    .font(.system(size: 22, weight: .semibold, design: .rounded))
                    .foregroundStyle(LumeNoteTheme.ink)
                    .frame(minHeight: 142)
                    .scrollContentBackground(.hidden)
                    .padding(2)

                if text.isEmpty {
                    Text(language[.writeSomething])
                        .font(.system(size: 22, weight: .semibold, design: .rounded))
                        .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.45))
                        .padding(.top, 10)
                        .padding(.leading, 6)
                }
            }

            Button(action: createReminder) {
                Image(systemName: "paperplane.fill")
                    .font(.system(size: 18, weight: .bold))
                    .foregroundStyle(Color.white)
                    .frame(width: 46, height: 46)
                    .background(Circle().fill(LumeNoteTheme.purple))
            }
            .disabled(text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        }
        .cueCard(padding: 18, radius: 22)
    }

    private var suggestedTimeCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionLabel(title: language[.reminderTime], color: LumeNoteTheme.secondaryInk)
            CenteredDateTimePicker(selection: $triggerTime, fill: LumeNoteTheme.purpleSoft)
        }
    }

    private var parsedSummaryCard: some View {
        let result = parsed

        return VStack(alignment: .leading, spacing: 12) {
            SectionLabel(title: language[.parsedSummary], color: LumeNoteTheme.purple)

            VStack(spacing: 0) {
                DetailRow(title: language[.title], value: result.title)
                ThinDivider()
                DetailRow(title: language[.reminderTime], value: "\(language.dayTitle(triggerTime)) \(language.time(triggerTime))")
                if let deadlineTime = result.deadlineTime {
                    ThinDivider()
                    DetailRow(title: language[.deadlineTime], value: "\(language.dayTitle(deadlineTime)) \(language.time(deadlineTime))")
                } else if let eventTime = result.eventTime,
                          abs(eventTime.timeIntervalSince(triggerTime)) >= 60 {
                    ThinDivider()
                    DetailRow(title: language[.eventTime], value: "\(language.dayTitle(eventTime)) \(language.time(eventTime))")
                }
                ThinDivider()
                DetailRow(title: language[.category], value: language.categoryText(category))
            }
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(LumeNoteTheme.card)
                    .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
            )
        }
    }

    private var optionsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionLabel(title: language[.options], color: LumeNoteTheme.secondaryInk)

            VStack(spacing: 0) {
                SettingsRow(title: language[.category], systemImage: category.systemImage) {
                    Menu {
                        ForEach(ReminderCategory.allCases) { item in
                            Button(language.categoryText(item)) {
                                category = item
                            }
                        }
                    } label: {
                        RowPlainValue(text: language.categoryText(category))
                    }
                }
                ThinDivider()
                SettingsRow(title: language[.important], systemImage: "star.fill") {
                    Toggle("", isOn: $isImportant)
                        .labelsHidden()
                        .tint(LumeNoteTheme.purple)
                }
                ThinDivider()
                SettingsRow(title: language[.remindBefore], systemImage: "clock") {
                    ReminderBeforeControl(minutes: $remindBeforeMinutes)
                        .environmentObject(language)
                }
                ThinDivider()
                SettingsRow(title: language[.repeatTitle], systemImage: "arrow.triangle.2.circlepath") {
                    RepeatRuleControl(repeatRule: $repeatRule)
                        .environmentObject(language)
                }
                ThinDivider()
                SettingsRow(title: language[.location], systemImage: "mappin.and.ellipse") {
                    TextField(language[.office], text: $location)
                        .multilineTextAlignment(.trailing)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                        .frame(maxWidth: 130)
                }
            }
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(LumeNoteTheme.card)
                    .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
            )
        }
    }

    private func createReminder() {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        let result = ReminderParser.parse(trimmed)
        store.add(
            rawText: trimmed,
            triggerTime: triggerTime,
            eventTime: result.eventTime,
            deadlineTime: result.deadlineTime,
            title: result.title,
            category: category,
            importance: isImportant ? .important : .normal,
            remindBeforeMinutes: remindBeforeMinutes,
            repeatRule: repeatRule,
            location: location.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : location
        )
        NotificationScheduler.shared.requestAuthorization()
        dismiss()
    }

    private func applyParsedValues(from rawText: String) {
        let result = ReminderParser.parse(rawText)
        triggerTime = result.triggerTime
        isImportant = result.importance == .important
        category = result.category
        location = result.location ?? ""
        remindBeforeMinutes = result.remindBeforeMinutes
    }
}

enum ReminderDetailContext {
    case current
    case archived
}

struct ReminderDetailView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager
    @Environment(\.dismiss) private var dismiss

    let reminderID: UUID
    let context: ReminderDetailContext
    @State private var showingEdit = false
    @State private var showingReschedule = false
    @State private var completionCandidate: Reminder?

    init(reminderID: UUID, context: ReminderDetailContext = .current) {
        self.reminderID = reminderID
        self.context = context
    }

    private var reminder: Reminder? {
        store.reminder(id: reminderID)
    }

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                if let reminder {
                    ScrollView(showsIndicators: false) {
                        VStack(spacing: 24) {
                            VStack(spacing: 12) {
                                IconCircle(systemName: "calendar.badge.clock", color: LumeNoteTheme.danger, size: 72)
                                Text(reminder.title)
                                    .font(.system(size: 24, weight: .bold, design: .rounded))
                                    .foregroundStyle(LumeNoteTheme.ink)
                                    .multilineTextAlignment(.center)
                                Text("\(language.dayTitle(reminder.triggerTime)) · \(language.time(reminder.triggerTime))")
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                                Text(statusPillText(for: reminder))
                                    .font(.system(size: 12, weight: .bold))
                                    .foregroundStyle(statusPillColor(for: reminder))
                                    .padding(.horizontal, 12)
                                    .frame(height: 28)
                                    .background(Capsule().fill(statusPillColor(for: reminder).opacity(0.10)))
                            }
                            .padding(.top, 18)

                            actionSection(for: reminder)

                            detailsCard(for: reminder)
                        }
                        .padding(.horizontal, 20)
                        .padding(.bottom, 26)
                    }
                } else {
                    EmptyState(title: language[.noRecords], systemImage: "tray")
                        .padding(20)
                }
            }
            .navigationTitle(language[.reminderDetails])
            .cueInlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(language[.close]) {
                        dismiss()
                    }
                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
            }
            .sheet(isPresented: $showingEdit) {
                if let reminder {
                    EditReminderView(reminder: reminder)
                        .environmentObject(store)
                        .environmentObject(language)
                }
            }
            .sheet(isPresented: $showingReschedule) {
                if let reminder {
                    RescheduleReminderView(reminder: reminder, reactivatesExisting: context == .current)
                        .environmentObject(store)
                        .environmentObject(language)
                }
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
                    dismiss()
                }
            }
        }
    }

    @ViewBuilder
    private func actionSection(for reminder: Reminder) -> some View {
        if context == .archived {
            VStack(spacing: 10) {
                HStack(spacing: 8) {
                    Image(systemName: "archivebox.fill")
                        .font(.system(size: 13, weight: .bold))
                    Text(language[.archived])
                        .font(.system(size: 13, weight: .bold))
                }
                .foregroundStyle(LumeNoteTheme.secondaryInk)

                Button {
                    showingReschedule = true
                } label: {
                    HStack(spacing: 8) {
                        Image(systemName: "arrow.clockwise")
                            .font(.system(size: 14, weight: .bold))
                        Text(language[.reschedule])
                            .font(.system(size: 15, weight: .bold))
                    }
                    .foregroundStyle(Color.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 46)
                    .background(
                        RoundedRectangle(cornerRadius: 15, style: .continuous)
                            .fill(LumeNoteTheme.purple)
                    )
                }
                .buttonStyle(.plain)
            }
            .cueCard(padding: 12, radius: 16)
        } else {
            let isOverdue = reminder.status == .overdue || (reminder.isScheduled && reminder.triggerTime < Calendar.current.startOfDay(for: .now))
            HStack(spacing: 8) {
                if reminder.isOpen {
                    CompactReminderActionButton(title: language[.done], systemImage: "checkmark", color: LumeNoteTheme.success) {
                        completionCandidate = reminder
                    }
                }
                if reminder.status == .triggered {
                    CompactReminderActionButton(title: language[.snooze], systemImage: "clock", color: LumeNoteTheme.warning) {
                        store.snooze(reminder.id)
                        dismiss()
                    }
                    CompactReminderActionButton(title: language[.stop], systemImage: "stop.fill", color: LumeNoteTheme.danger) {
                        store.stop(reminder.id)
                        dismiss()
                    }
                }
                Spacer(minLength: 0)
                if isOverdue {
                    CompactReminderActionButton(title: language[.reschedule], systemImage: "arrow.clockwise", color: LumeNoteTheme.purple) {
                        showingReschedule = true
                    }
                } else {
                    CompactReminderActionButton(title: language[.edit], systemImage: "pencil", color: LumeNoteTheme.purple) {
                        showingEdit = true
                    }
                }
            }
        }
    }

    private func statusPillText(for reminder: Reminder) -> String {
        switch reminder.status {
        case .pending, .ready:
            language[.upcomingReminder]
        case .triggered:
            language.format(.remindersSentFormat, max(reminder.nagCount, 1))
        case .overdue:
            language[.overdue]
        default:
            language.statusText(reminder.status)
        }
    }

    private func statusPillColor(for reminder: Reminder) -> Color {
        switch reminder.status {
        case .pending, .ready:
            LumeNoteTheme.purple
        case .overdue:
            LumeNoteTheme.warning
        case .completed:
            LumeNoteTheme.success
        case .cancelled:
            LumeNoteTheme.danger
        case .acknowledged:
            LumeNoteTheme.secondaryInk
        case .triggered:
            LumeNoteTheme.danger
        }
    }

    private func detailsCard(for reminder: Reminder) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            SectionLabel(title: language[.details], color: LumeNoteTheme.secondaryInk)
            VStack(spacing: 0) {
                DetailRow(title: language[.category], value: language.categoryText(reminder.category))
                ThinDivider()
                DetailRow(title: language[.reminderTime], value: "\(language.dayTitle(reminder.triggerTime)) \(language.time(reminder.triggerTime))")
                if let deadlineTime = reminder.deadlineTime {
                    ThinDivider()
                    DetailRow(title: language[.deadlineTime], value: "\(language.dayTitle(deadlineTime)) \(language.time(deadlineTime))")
                } else if let eventTime = reminder.eventTime {
                    ThinDivider()
                    DetailRow(title: language[.eventTime], value: "\(language.dayTitle(eventTime)) \(language.time(eventTime))")
                }
                ThinDivider()
                DetailRow(title: language[.important], value: reminder.importance == .important ? language[.important] : language[.none])
                if let location = reminder.location, !location.isEmpty {
                    ThinDivider()
                    DetailRow(title: language[.location], value: location)
                }
                ThinDivider()
                DetailRow(title: language[.repeatTitle], value: language.repeatText(reminder.repeatRule))
                ThinDivider()
                DetailRow(title: language[.created], value: "\(language.fullDate(reminder.createdAt)) \(language.time(reminder.createdAt))")
            }
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(LumeNoteTheme.card)
                    .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
            )
        }
    }
}

struct RescheduleReminderView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager
    @Environment(\.dismiss) private var dismiss

    let reminder: Reminder
    let reactivatesExisting: Bool
    @State private var title: String
    @State private var triggerTime: Date
    @State private var isImportant: Bool
    @State private var remindBeforeMinutes: Int
    @State private var repeatRule: RepeatRule
    @State private var location: String
    @State private var category: ReminderCategory

    init(reminder: Reminder, reactivatesExisting: Bool = false) {
        self.reminder = reminder
        self.reactivatesExisting = reactivatesExisting
        let fallback = Calendar.current.date(byAdding: .hour, value: 1, to: .now) ?? .now
        _title = State(initialValue: reminder.title)
        _triggerTime = State(initialValue: reminder.triggerTime > .now ? reminder.triggerTime : fallback)
        _isImportant = State(initialValue: reminder.importance == .important)
        _remindBeforeMinutes = State(initialValue: reminder.remindBeforeMinutes)
        _repeatRule = State(initialValue: reminder.repeatRule)
        _location = State(initialValue: reminder.location ?? "")
        _category = State(initialValue: reminder.category)
    }

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 20) {
                        VStack(alignment: .leading, spacing: 8) {
                            SectionLabel(title: language[.title], color: LumeNoteTheme.secondaryInk)
                            TextField(language[.title], text: $title)
                                .font(.system(size: 17, weight: .semibold))
                                .padding(14)
                                .background(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .fill(LumeNoteTheme.card)
                                )
                        }

                        VStack(alignment: .leading, spacing: 10) {
                            SectionLabel(title: language[.reminderTime], color: LumeNoteTheme.purple)
                            CenteredDateTimePicker(selection: $triggerTime)
                        }

                        VStack(spacing: 0) {
                            SettingsRow(title: language[.category], systemImage: category.systemImage) {
                                Menu {
                                    ForEach(ReminderCategory.allCases) { item in
                                        Button(language.categoryText(item)) {
                                            category = item
                                        }
                                    }
                                } label: {
                                    RowPlainValue(text: language.categoryText(category))
                                }
                            }
                            ThinDivider()
                            SettingsRow(title: language[.important], systemImage: "star.fill") {
                                Toggle("", isOn: $isImportant)
                                    .labelsHidden()
                                    .tint(LumeNoteTheme.purple)
                            }
                            ThinDivider()
                            SettingsRow(title: language[.remindBefore], systemImage: "clock") {
                                ReminderBeforeControl(minutes: $remindBeforeMinutes)
                                    .environmentObject(language)
                            }
                            ThinDivider()
                            SettingsRow(title: language[.repeatTitle], systemImage: "arrow.triangle.2.circlepath") {
                                RepeatRuleControl(repeatRule: $repeatRule)
                                    .environmentObject(language)
                            }
                            ThinDivider()
                            SettingsRow(title: language[.location], systemImage: "mappin.and.ellipse") {
                                TextField(language[.office], text: $location)
                                    .multilineTextAlignment(.trailing)
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                                    .frame(maxWidth: 130)
                            }
                        }
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(LumeNoteTheme.card)
                                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                        )
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 18)
                    .padding(.bottom, 28)
                }
            }
            .navigationTitle(language[.reschedule])
            .cueInlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(language[.cancel]) {
                        dismiss()
                    }
                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(language[.save]) {
                        let importance: ReminderImportance = isImportant ? .important : .normal
                        let cleanTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
                        let cleanLocation = location.trimmingCharacters(in: .whitespacesAndNewlines)
                        if reactivatesExisting {
                            store.reactivate(
                                reminder.id,
                                title: cleanTitle.isEmpty ? reminder.title : cleanTitle,
                                triggerTime: triggerTime,
                                category: category,
                                importance: importance,
                                remindBeforeMinutes: remindBeforeMinutes,
                                repeatRule: repeatRule,
                                location: cleanLocation.isEmpty ? nil : cleanLocation
                            )
                        } else {
                            store.add(
                                rawText: reminder.rawText,
                                triggerTime: triggerTime,
                                title: cleanTitle.isEmpty ? reminder.title : cleanTitle,
                                category: category,
                                importance: importance,
                                remindBeforeMinutes: remindBeforeMinutes,
                                repeatRule: repeatRule,
                                location: cleanLocation.isEmpty ? nil : cleanLocation
                            )
                        }
                        NotificationScheduler.shared.requestAuthorization()
                        dismiss()
                    }
                    .fontWeight(.bold)
                    .foregroundStyle(LumeNoteTheme.purple)
                }
            }
        }
    }
}

struct EditReminderView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager
    @Environment(\.dismiss) private var dismiss

    let reminder: Reminder

    @State private var title: String
    @State private var triggerTime: Date
    @State private var isImportant: Bool
    @State private var remindBeforeMinutes: Int
    @State private var repeatRule: RepeatRule
    @State private var location: String
    @State private var category: ReminderCategory
    @State private var showingDeleteAlert = false

    init(reminder: Reminder) {
        self.reminder = reminder
        _title = State(initialValue: reminder.title)
        _triggerTime = State(initialValue: reminder.triggerTime)
        _isImportant = State(initialValue: reminder.importance == .important)
        _remindBeforeMinutes = State(initialValue: reminder.remindBeforeMinutes)
        _repeatRule = State(initialValue: reminder.repeatRule)
        _location = State(initialValue: reminder.location ?? "")
        _category = State(initialValue: reminder.category)
    }

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 22) {
                        VStack(alignment: .leading, spacing: 8) {
                            SectionLabel(title: language[.title], color: LumeNoteTheme.secondaryInk)
                            TextField(language[.title], text: $title)
                                .font(.system(size: 17, weight: .semibold))
                                .padding(14)
                                .background(
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .fill(LumeNoteTheme.card)
                                )
                        }

                        VStack(alignment: .leading, spacing: 10) {
                            SectionLabel(title: language[.time], color: LumeNoteTheme.secondaryInk)
                            CenteredDateTimePicker(selection: $triggerTime)
                        }

                        VStack(alignment: .leading, spacing: 10) {
                            SectionLabel(title: language[.options], color: LumeNoteTheme.secondaryInk)
                            VStack(spacing: 0) {
                                SettingsRow(title: language[.category], systemImage: category.systemImage) {
                                    Menu {
                                        ForEach(ReminderCategory.allCases) { item in
                                            Button(language.categoryText(item)) {
                                                category = item
                                            }
                                        }
                                    } label: {
                                        RowPlainValue(text: language.categoryText(category))
                                    }
                                }
                                ThinDivider()
                                SettingsRow(title: language[.important], systemImage: "star.fill") {
                                    Toggle("", isOn: $isImportant)
                                        .labelsHidden()
                                        .tint(LumeNoteTheme.purple)
                                }
                                ThinDivider()
                                SettingsRow(title: language[.remindBefore], systemImage: "clock") {
                                    ReminderBeforeControl(minutes: $remindBeforeMinutes)
                                        .environmentObject(language)
                                }
                                ThinDivider()
                                SettingsRow(title: language[.repeatTitle], systemImage: "arrow.triangle.2.circlepath") {
                                    RepeatRuleControl(repeatRule: $repeatRule)
                                        .environmentObject(language)
                                }
                                ThinDivider()
                                SettingsRow(title: language[.location], systemImage: "mappin.and.ellipse") {
                                    TextField(language[.office], text: $location)
                                        .multilineTextAlignment(.trailing)
                                        .font(.system(size: 14, weight: .semibold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                        .frame(maxWidth: 130)
                                }
                            }
                            .background(
                                RoundedRectangle(cornerRadius: 16, style: .continuous)
                                    .fill(LumeNoteTheme.card)
                                    .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                            )
                        }

                        Button(role: .destructive) {
                            showingDeleteAlert = true
                        } label: {
                            Text(language[.deleteReminder])
                                .font(.system(size: 15, weight: .bold))
                                .foregroundStyle(LumeNoteTheme.danger)
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 18)
                    .padding(.bottom, 28)
                }
            }
            .navigationTitle(language[.editReminder])
            .cueInlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(language[.cancel]) {
                        dismiss()
                    }
                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(language[.save]) {
                        saveReminder()
                    }
                    .fontWeight(.bold)
                    .foregroundStyle(LumeNoteTheme.purple)
                    .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
            .alert(language[.deleteReminder], isPresented: $showingDeleteAlert) {
                Button(language[.cancel], role: .cancel) {}
                Button(language[.deleteReminder], role: .destructive) {
                    store.delete(reminder.id)
                    dismiss()
                }
            }
        }
    }

    private func saveReminder() {
        var updated = reminder
        updated.title = title.trimmingCharacters(in: .whitespacesAndNewlines)
        updated.triggerTime = triggerTime
        updated.category = category
        updated.importance = isImportant ? .important : .normal
        updated.remindBeforeMinutes = remindBeforeMinutes
        updated.repeatRule = repeatRule
        updated.location = location.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : location
        store.update(updated)
        dismiss()
    }
}

private struct CenteredDateTimePicker: View {
    @Binding var selection: Date
    var fill: Color = LumeNoteTheme.card

    var body: some View {
        HStack(spacing: 10) {
            Spacer(minLength: 0)
            DatePicker("", selection: $selection, displayedComponents: .date)
                .labelsHidden()
                .datePickerStyle(.compact)
                .tint(LumeNoteTheme.purple)

            DatePicker("", selection: $selection, displayedComponents: .hourAndMinute)
                .labelsHidden()
                .datePickerStyle(.compact)
                .environment(\.locale, Locale(identifier: "en_GB"))
                .tint(LumeNoteTheme.purple)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 14)
        .frame(maxWidth: .infinity)
        .frame(minHeight: 54)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(fill)
                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
        )
    }
}

private struct ReminderBeforeControl: View {
    @EnvironmentObject private var language: LanguageManager

    @Binding var minutes: Int
    @State private var showingCustom = false
    @State private var customText = ""

    private let fixedOptions = [0, 5, 10, 15, 30, 60]

    var body: some View {
        Menu {
            ForEach(fixedOptions, id: \.self) { option in
                Button(language.format(.minutesFormat, option)) {
                    minutes = option
                }
            }
            Button(language[.custom]) {
                customText = minutes > 0 ? "\(minutes)" : ""
                showingCustom = true
            }
        } label: {
            RowPlainValue(text: language.format(.minutesFormat, minutes))
        }
        .alert(language[.customMinutes], isPresented: $showingCustom) {
            TextField(language[.customMinutes], text: $customText)
                .keyboardType(.numberPad)
            Button(language[.cancel], role: .cancel) {}
            Button(language[.confirm]) {
                if let value = Int(customText.trimmingCharacters(in: .whitespacesAndNewlines)) {
                    minutes = max(0, value)
                }
            }
        }
    }
}

private struct RepeatRuleControl: View {
    @EnvironmentObject private var language: LanguageManager

    @Binding var repeatRule: RepeatRule

    var body: some View {
        Menu {
            ForEach(RepeatRule.primaryCases) { rule in
                Button(language.repeatText(rule)) {
                    repeatRule = rule
                }
            }
            Menu(language[.custom]) {
                ForEach(RepeatRule.customCases) { rule in
                    Button(language.repeatText(rule)) {
                        repeatRule = rule
                    }
                }
            }
        } label: {
            RowPlainValue(text: language.repeatText(repeatRule))
        }
    }
}

private struct DetailRow: View {
    let title: String
    let value: String

    var body: some View {
        HStack(spacing: 12) {
            Text(title)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
            Spacer()
            Text(value)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.ink)
                .multilineTextAlignment(.trailing)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 13)
    }
}

private struct RowPlainValue: View {
    let text: String

    var body: some View {
        HStack(spacing: 6) {
            Text(text)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
                .lineLimit(1)
                .minimumScaleFactor(0.75)
            Image(systemName: "chevron.right")
                .font(.system(size: 10, weight: .bold))
                .foregroundStyle(LumeNoteTheme.secondaryInk.opacity(0.7))
        }
    }
}
