import SwiftUI
import UserNotifications

#if canImport(UIKit)
import UIKit
#endif

struct SettingsView: View {
    @EnvironmentObject private var store: ReminderStore
    @EnvironmentObject private var language: LanguageManager

    @AppStorage("LumeNote.notificationsEnabled") private var notificationsEnabled = true
    @AppStorage(AppTheme.storageKey) private var appTheme = AppTheme.system.rawValue

    @State private var showingResetAlert = false
    @State private var notificationAlert: NotificationAlert?
    @State private var restoringNotificationToggle = false

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 18) {
                        PageHeader(title: language[.settings]) {
                            EmptyView()
                        }

                        settingsGroup {
                            SettingsRow(title: language[.notifications], systemImage: "bell.badge.fill", iconColor: LumeNoteTheme.danger) {
                                Toggle("", isOn: $notificationsEnabled)
                                    .labelsHidden()
                                    .tint(LumeNoteTheme.purple)
                            }

                            ThinDivider()

                            Menu {
                                    ForEach(AppTheme.allCases) { theme in
                                        Button {
                                            appTheme = theme.rawValue
                                        } label: {
                                            HStack {
                                                Text(themeTitle(theme))
                                                if appTheme == theme.rawValue {
                                                    Image(systemName: "checkmark")
                                                }
                                            }
                                        }
                                    }
                            } label: {
                                SettingsRow(title: language[.theme], systemImage: "circle.lefthalf.filled", iconColor: LumeNoteTheme.purple) {
                                    RowValue(text: themeTitle(AppTheme(rawValue: appTheme) ?? .system))
                                }
                            }

                            ThinDivider()

                            Menu {
                                    ForEach(AppLanguage.allCases) { appLanguage in
                                        Button {
                                            language.language = appLanguage
                                        } label: {
                                            HStack {
                                                Text(appLanguage.displayName)
                                                if language.language == appLanguage {
                                                    Image(systemName: "checkmark")
                                                }
                                            }
                                        }
                                    }
                            } label: {
                                SettingsRow(title: language[.language], systemImage: "globe", iconColor: LumeNoteTheme.blue) {
                                    RowValue(text: language.language.displayName)
                                }
                            }
                        }

                        settingsGroup {
                            NavigationLink {
                                ReminderMethodSettingsView()
                                    .environmentObject(language)
                            } label: {
                                SettingsRow(title: language[.reminderMethod], systemImage: "bell.and.waves.left.and.right.fill", iconColor: LumeNoteTheme.warning) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                }
                            }
                            .buttonStyle(.plain)

                            ThinDivider()

                            NavigationLink {
                                ReminderSoundSettingsView()
                                    .environmentObject(language)
                            } label: {
                                SettingsRow(title: language[.reminderSound], systemImage: "speaker.wave.2.fill", iconColor: LumeNoteTheme.success) {
                                    RowValue(text: soundTitle(ReminderRuleSettings.soundOption))
                                }
                            }
                            .buttonStyle(.plain)
                        }

                        settingsGroup {
                            NavigationLink {
                                SoftwareUpdateView()
                                    .environmentObject(language)
                            } label: {
                                SettingsRow(title: language[.softwareUpdate], systemImage: "arrow.down.circle.fill", iconColor: LumeNoteTheme.blue) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                }
                            }
                            .buttonStyle(.plain)

                            ThinDivider()

                            NavigationLink {
                                AboutView()
                                    .environmentObject(language)
                            } label: {
                                SettingsRow(title: language[.about], systemImage: "info.circle.fill", iconColor: LumeNoteTheme.secondaryInk) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                }
                            }
                            .buttonStyle(.plain)
                        }

                        settingsGroup {
                            Button(role: .destructive) {
                                showingResetAlert = true
                            } label: {
                                SettingsRow(title: language[.resetApp], systemImage: "trash.fill", iconColor: LumeNoteTheme.danger) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.danger)
                                }
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 22)
                    .padding(.bottom, 88)
                }
            }
            .alert(language[.resetTitle], isPresented: $showingResetAlert) {
                Button(language[.cancel], role: .cancel) {}
                Button(language[.resetConfirm], role: .destructive) {
                    store.resetToSamples()
                }
            } message: {
                Text(language[.resetMessage])
            }
            .alert(item: $notificationAlert) { alert in
                switch alert {
                case .disableConfirmation:
                    return Alert(
                        title: Text(language[.notificationOffTitle]),
                        message: Text(language[.notificationOffMessage]),
                        primaryButton: .destructive(Text(language[.confirm])),
                        secondaryButton: .cancel(Text(language[.cancel])) {
                            restoringNotificationToggle = true
                            notificationsEnabled = true
                        }
                    )
                case .blocked:
                    return Alert(
                        title: Text(language[.notificationBlockedTitle]),
                        message: Text(language[.notificationBlockedMessage]),
                        primaryButton: .default(Text(language[.openSettings])) {
                            openSystemSettings()
                        },
                        secondaryButton: .cancel()
                    )
                }
            }
            .onChange(of: notificationsEnabled) { _, enabled in
                if restoringNotificationToggle {
                    restoringNotificationToggle = false
                    return
                }

                if enabled {
                    enableNotifications()
                } else {
                    notificationAlert = .disableConfirmation
                }
            }
            .onAppear {
                if notificationsEnabled {
                    verifyNotificationAuthorization()
                }
            }
        }
    }

    private func settingsGroup<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 0) {
            content()
        }
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(LumeNoteTheme.card)
                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
        )
    }

    private func enableNotifications() {
        NotificationScheduler.shared.requestAuthorization { granted in
            Task { @MainActor in
                if granted {
                    verifyNotificationAuthorization()
                } else {
                    notificationsEnabled = false
                    notificationAlert = .blocked
                }
            }
        }
    }

    private func verifyNotificationAuthorization() {
        NotificationScheduler.shared.notificationSettings { settings in
            let authorizationStatus = settings.authorizationStatus
            Task { @MainActor in
                switch authorizationStatus {
                case .authorized, .provisional, .ephemeral:
                    notificationsEnabled = true
                case .notDetermined:
                    NotificationScheduler.shared.requestAuthorization { granted in
                        Task { @MainActor in
                            notificationsEnabled = granted
                            if !granted {
                                notificationAlert = .blocked
                            }
                        }
                    }
                default:
                    notificationsEnabled = false
                    notificationAlert = .blocked
                }
            }
        }
    }

    private func openSystemSettings() {
        #if canImport(UIKit)
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
        #endif
    }

    private func themeTitle(_ theme: AppTheme) -> String {
        switch theme {
        case .system:
            language[.system]
        case .light:
            language[.light]
        case .dark:
            language[.dark]
        }
    }

    private func soundTitle(_ option: ReminderSoundOption) -> String {
        switch option {
        case .systemDefault:
            return language[.defaultSound]
        case .systemRingtone:
            return language[.systemRingtone]
        case .silent:
            return language[.silent]
        }
    }
}

private enum NotificationAlert: Identifiable {
    case disableConfirmation
    case blocked

    var id: String {
        switch self {
        case .disableConfirmation: "disable"
        case .blocked: "blocked"
        }
    }
}

private struct ReminderMethodSettingsView: View {
    @EnvironmentObject private var language: LanguageManager

    var body: some View {
        ZStack {
            LumeNoteBackground()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 18) {
                    settingsGroup {
                        NavigationLink {
                            ReminderRuleDetailView(
                                title: language[.importantReminderMethod],
                                countKey: ReminderRuleSettings.importantNagCountKey,
                                intervalKey: ReminderRuleSettings.importantNagIntervalMinutesKey,
                                defaultCount: ReminderRuleSettings.defaultImportantNagCount,
                                defaultInterval: ReminderRuleSettings.defaultImportantNagIntervalMinutes,
                                color: LumeNoteTheme.warning
                            )
                            .environmentObject(language)
                        } label: {
                            SettingsRow(
                                title: language[.importantReminderMethod],
                                subtitle: ruleSummary(for: .important),
                                systemImage: "exclamationmark.circle.fill",
                                iconColor: LumeNoteTheme.warning
                            ) {
                                Image(systemName: "chevron.right")
                                    .font(.system(size: 12, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                            }
                        }
                        .buttonStyle(.plain)

                        ThinDivider()

                        NavigationLink {
                            ReminderRuleDetailView(
                                title: language[.normalReminderMethod],
                                countKey: ReminderRuleSettings.normalNagCountKey,
                                intervalKey: ReminderRuleSettings.normalNagIntervalMinutesKey,
                                defaultCount: ReminderRuleSettings.defaultNormalNagCount,
                                defaultInterval: ReminderRuleSettings.defaultNormalNagIntervalMinutes,
                                color: LumeNoteTheme.purple
                            )
                            .environmentObject(language)
                        } label: {
                            SettingsRow(
                                title: language[.normalReminderMethod],
                                subtitle: ruleSummary(for: .normal),
                                systemImage: "circle",
                                iconColor: LumeNoteTheme.secondaryInk
                            ) {
                                Image(systemName: "chevron.right")
                                    .font(.system(size: 12, weight: .bold))
                                    .foregroundStyle(LumeNoteTheme.secondaryInk)
                            }
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(20)
            }
        }
        .navigationTitle(language[.reminderMethod])
        .cueInlineNavigationTitle()
    }

    private func settingsGroup<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 0) {
            content()
        }
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(LumeNoteTheme.card)
                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
        )
    }

    private func ruleSummary(for importance: ReminderImportance) -> String {
        let count = ReminderRuleSettings.nagCount(for: importance)
        let interval = ReminderRuleSettings.nagIntervalMinutes(for: importance)
        return "\(language.format(.timesFormat, count)) · \(language.format(.minutesFormat, interval))"
    }
}

private struct ReminderRuleDetailView: View {
    @EnvironmentObject private var language: LanguageManager

    let title: String
    let color: Color

    @AppStorage private var count: Int
    @AppStorage private var interval: Int

    init(
        title: String,
        countKey: String,
        intervalKey: String,
        defaultCount: Int,
        defaultInterval: Int,
        color: Color
    ) {
        self.title = title
        self.color = color
        _count = AppStorage(wrappedValue: defaultCount, countKey)
        _interval = AppStorage(wrappedValue: defaultInterval, intervalKey)
    }

    var body: some View {
        ZStack {
            LumeNoteBackground()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 14) {
                    RuleControlCard(
                        title: language[.reminderCount],
                        systemImage: "number.circle.fill",
                        valueText: language.format(.timesFormat, count),
                        minimumText: language.format(.timesFormat, 1),
                        maximumText: language.format(.timesFormat, ReminderRuleSettings.maximumNagCount),
                        color: color
                    ) {
                        Slider(
                            value: Binding(
                                get: { Double(count) },
                                set: { count = Int($0.rounded()) }
                            ),
                            in: 1...Double(ReminderRuleSettings.maximumNagCount),
                            step: 1
                        )
                        .tint(color)
                    }

                    RuleControlCard(
                        title: language[.reminderInterval],
                        systemImage: "timer",
                        valueText: language.format(.minutesFormat, interval),
                        minimumText: language.format(.minutesFormat, 1),
                        maximumText: language.format(.minutesFormat, 120),
                        color: color
                    ) {
                        Slider(
                            value: Binding(
                                get: { Double(interval) },
                                set: { interval = Int($0.rounded()) }
                            ),
                            in: 1...120,
                            step: 1
                        )
                        .tint(color)
                    }
                }
                .padding(.horizontal, 20)
                .padding(.top, 18)
                .padding(.bottom, 28)
            }
        }
        .navigationTitle(title)
        .cueInlineNavigationTitle()
    }
}

private struct RuleControlCard<Control: View>: View {
    let title: String
    let systemImage: String
    let valueText: String
    let minimumText: String
    let maximumText: String
    let color: Color
    let control: Control

    init(
        title: String,
        systemImage: String,
        valueText: String,
        minimumText: String,
        maximumText: String,
        color: Color,
        @ViewBuilder control: () -> Control
    ) {
        self.title = title
        self.systemImage = systemImage
        self.valueText = valueText
        self.minimumText = minimumText
        self.maximumText = maximumText
        self.color = color
        self.control = control()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 10) {
                IconCircle(systemName: systemImage, color: color, size: 34)
                Text(title)
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(LumeNoteTheme.ink)
                Spacer()
                Text(valueText)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(color)
                    .padding(.horizontal, 10)
                    .frame(height: 28)
                    .background(Capsule().fill(color.opacity(0.12)))
            }

            control
                .padding(.horizontal, 2)

            HStack {
                Text(minimumText)
                Spacer()
                Text(maximumText)
            }
            .font(.system(size: 11, weight: .semibold))
            .foregroundStyle(LumeNoteTheme.secondaryInk)
        }
        .padding(16)
        .background(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .fill(LumeNoteTheme.card)
                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
        )
    }
}

private struct ReminderSoundSettingsView: View {
    @EnvironmentObject private var language: LanguageManager
    @AppStorage(ReminderRuleSettings.soundOptionKey) private var soundOption = ReminderSoundOption.systemDefault.rawValue

    var body: some View {
        ZStack {
            LumeNoteBackground()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 0) {
                    ForEach(Array(ReminderSoundOption.allCases.enumerated()), id: \.element.id) { index, option in
                        soundRow(option)
                        if index < ReminderSoundOption.allCases.count - 1 {
                            ThinDivider()
                        }
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .fill(LumeNoteTheme.card)
                        .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                )
                .padding(20)
            }
        }
        .navigationTitle(language[.reminderSound])
        .cueInlineNavigationTitle()
    }

    private func soundRow(_ option: ReminderSoundOption) -> some View {
        Button {
            soundOption = option.rawValue
        } label: {
            HStack(spacing: 12) {
                Group {
                    if soundOption == option.rawValue {
                        Image(systemName: "checkmark")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(LumeNoteTheme.purple)
                    } else {
                        Color.clear
                    }
                }
                .frame(width: 16)

                Image(systemName: icon(for: option))
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(color(for: option))
                    .frame(width: 22)

                Text(title(for: option))
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(LumeNoteTheme.ink)

                Spacer(minLength: 12)
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 12)
        .padding(.vertical, 5)
    }

    private func title(for option: ReminderSoundOption) -> String {
        switch option {
        case .systemDefault:
            return language[.defaultSound]
        case .systemRingtone:
            return language[.systemRingtone]
        case .silent:
            return language[.silent]
        }
    }

    private func icon(for option: ReminderSoundOption) -> String {
        switch option {
        case .systemDefault:
            return "speaker.wave.2.fill"
        case .systemRingtone:
            return "phone.fill"
        case .silent:
            return "speaker.slash.fill"
        }
    }

    private func color(for option: ReminderSoundOption) -> Color {
        switch option {
        case .systemDefault:
            return LumeNoteTheme.blue
        case .systemRingtone:
            return LumeNoteTheme.purple
        case .silent:
            return LumeNoteTheme.secondaryInk
        }
    }
}

private struct SoftwareUpdateView: View {
    @EnvironmentObject private var language: LanguageManager
    @AppStorage("LumeNote.automaticUpdates") private var automaticUpdates = true
    @AppStorage("LumeNote.wifiOnlyUpdates") private var wifiOnlyUpdates = true
    @State private var checked = false

    var body: some View {
        ZStack {
            LumeNoteBackground()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 18) {
                    VStack(spacing: 0) {
                        SettingsRow(title: language[.automaticUpdates], systemImage: "arrow.triangle.2.circlepath", iconColor: LumeNoteTheme.blue) {
                            Toggle("", isOn: $automaticUpdates)
                                .labelsHidden()
                                .tint(LumeNoteTheme.purple)
                        }
                        ThinDivider()
                        SettingsRow(title: language[.wifiOnlyUpdates], systemImage: "wifi", iconColor: LumeNoteTheme.success) {
                            Toggle("", isOn: $wifiOnlyUpdates)
                                .labelsHidden()
                                .tint(LumeNoteTheme.purple)
                        }
                    }
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(LumeNoteTheme.card)
                            .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                    )

                    Button {
                        checked = true
                    } label: {
                        HStack {
                            Image(systemName: checked ? "checkmark.circle.fill" : "arrow.clockwise")
                                .font(.system(size: 15, weight: .bold))
                            Text(checked ? language[.latestVersion] : language[.checkForUpdates])
                                .font(.system(size: 15, weight: .bold))
                        }
                        .foregroundStyle(checked ? LumeNoteTheme.success : Color.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 46)
                        .background(
                            RoundedRectangle(cornerRadius: 15, style: .continuous)
                                .fill(checked ? LumeNoteTheme.success.opacity(0.12) : LumeNoteTheme.purple)
                        )
                    }
                    .buttonStyle(.plain)
                }
                .padding(20)
            }
        }
        .navigationTitle(language[.softwareUpdate])
        .cueInlineNavigationTitle()
    }
}

private struct AboutView: View {
    @EnvironmentObject private var language: LanguageManager

    var body: some View {
        ZStack {
            LumeNoteBackground()
            VStack(alignment: .leading, spacing: 18) {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 10) {
                        CueLogo()
                        Text(language[.appName])
                            .font(.system(size: 24, weight: .bold, design: .rounded))
                            .foregroundStyle(LumeNoteTheme.ink)
                    }
                    Text(language[.appSubtitle])
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(LumeNoteTheme.purple)
                    Text(language[.appIntro])
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .cueCard(padding: 16, radius: 18)

                VStack(spacing: 0) {
                    SettingsRow(title: language[.version], systemImage: "number", iconColor: LumeNoteTheme.blue) {
                        RowValue(text: appVersion)
                    }
                    ThinDivider()
                    VStack(alignment: .leading, spacing: 8) {
                        SettingsRow(title: language[.features], systemImage: "sparkles", iconColor: LumeNoteTheme.purple) {
                            EmptyView()
                        }
                        Text(language[.keyFeatures])
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(LumeNoteTheme.secondaryInk)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.horizontal, 12)
                            .padding(.bottom, 12)
                    }
                }
                .background(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .fill(LumeNoteTheme.card)
                        .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                )

                Spacer()
            }
            .padding(20)
        }
        .navigationTitle(language[.about])
        .cueInlineNavigationTitle()
    }

    private var appVersion: String {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0"
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "1"
        return "\(version) (\(build))"
    }
}

private struct RowValue: View {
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
