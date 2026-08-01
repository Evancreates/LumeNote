import SwiftUI

struct CueLogo: View {
    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 6, style: .continuous)
                .fill(LumeNoteTheme.purple)
            RoundedRectangle(cornerRadius: 4, style: .continuous)
                .stroke(Color.white, lineWidth: 2)
                .padding(4)
            Circle()
                .fill(Color.white)
                .frame(width: 5, height: 5)
                .offset(x: 4, y: -4)
        }
        .frame(width: 22, height: 22)
    }
}

struct IconCircle: View {
    let systemName: String
    let color: Color
    var size: CGFloat = 34

    var body: some View {
        ZStack {
            Circle()
                .fill(color.opacity(0.13))
            Image(systemName: systemName)
                .font(.system(size: size * 0.42, weight: .semibold))
                .foregroundStyle(color)
        }
        .frame(width: size, height: size)
    }
}

extension ReminderCategory {
    var systemImage: String {
        switch self {
        case .meeting: "person.2.fill"
        case .work: "doc.text.fill"
        case .businessTrip: "briefcase.fill"
        case .travel: "airplane.departure"
        case .appointment: "person.crop.circle.badge.clock"
        case .finance: "creditcard.fill"
        case .health: "heart.fill"
        case .personal: "house.fill"
        case .other: "sparkle"
        }
    }

    var tint: Color {
        switch self {
        case .meeting: LumeNoteTheme.purple
        case .work: LumeNoteTheme.blue
        case .businessTrip: Color(red: 0.14, green: 0.56, blue: 0.72)
        case .travel: LumeNoteTheme.success
        case .appointment: LumeNoteTheme.warning
        case .finance: LumeNoteTheme.danger
        case .health: Color.pink
        case .personal: LumeNoteTheme.ink
        case .other: LumeNoteTheme.secondaryInk
        }
    }
}

struct CategoryBadge: View {
    @EnvironmentObject private var language: LanguageManager

    let category: ReminderCategory

    var body: some View {
        HStack(spacing: 5) {
            Image(systemName: category.systemImage)
                .font(.system(size: 10, weight: .bold))
            Text(language.categoryText(category))
                .font(.system(size: 11, weight: .bold))
                .lineLimit(1)
        }
        .foregroundStyle(category.tint)
        .padding(.horizontal, 8)
        .frame(minWidth: 58)
        .frame(height: 24)
        .background(Capsule().fill(category.tint.opacity(0.12)))
    }
}

struct ReminderTimeSummary: View {
    @EnvironmentObject private var language: LanguageManager

    let reminder: Reminder

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text("\(language[.reminderTime]) \(language.dayTitle(reminder.triggerTime)) \(language.time(reminder.triggerTime))")
            if let deadlineTime = reminder.deadlineTime {
                Text("\(language[.deadlineTime]) \(language.dayTitle(deadlineTime)) \(language.time(deadlineTime))")
            } else if let eventTime = reminder.eventTime,
                      abs(eventTime.timeIntervalSince(reminder.triggerTime)) >= 60 {
                Text("\(language[.eventTime]) \(language.dayTitle(eventTime)) \(language.time(eventTime))")
            }
        }
        .font(.system(size: 12, weight: .semibold))
        .foregroundStyle(LumeNoteTheme.secondaryInk)
        .lineLimit(1)
        .minimumScaleFactor(0.85)
    }
}

struct PageHeader<Actions: View>: View {
    let title: String
    let subtitle: String?
    let actions: Actions

    init(title: String, subtitle: String? = nil, @ViewBuilder actions: () -> Actions) {
        self.title = title
        self.subtitle = subtitle
        self.actions = actions()
    }

    var body: some View {
        HStack(alignment: .top) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 30, weight: .bold, design: .rounded))
                    .foregroundStyle(LumeNoteTheme.ink)
                if let subtitle {
                    Text(subtitle)
                        .font(.subheadline)
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
            }

            Spacer(minLength: 16)
            actions
        }
    }
}

struct SectionLabel: View {
    let title: String
    var color: Color = LumeNoteTheme.purple

    var body: some View {
        Text(title.uppercased())
            .font(.system(size: 12, weight: .bold))
            .foregroundStyle(color)
            .tracking(0)
    }
}

struct FilterChip<Value: Hashable>: View {
    let title: String
    let value: Value
    @Binding var selection: Value

    var body: some View {
        Button {
            selection = value
        } label: {
            Text(title)
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(selection == value ? Color.white : LumeNoteTheme.ink)
                .padding(.horizontal, 14)
                .frame(height: 34)
                .background(
                    Capsule()
                        .fill(selection == value ? LumeNoteTheme.purple : LumeNoteTheme.card)
                )
        }
        .buttonStyle(.plain)
    }
}

struct ReminderActionButton: View {
    let title: String
    let systemImage: String
    let color: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 7) {
                Image(systemName: systemImage)
                    .font(.system(size: 18, weight: .bold))
                    .foregroundStyle(color)
                Text(title)
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(LumeNoteTheme.ink)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 64)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(LumeNoteTheme.card)
                    .shadow(color: Color.black.opacity(0.04), radius: 10, y: 4)
            )
        }
        .buttonStyle(.plain)
    }
}

struct CompactReminderActionButton: View {
    let title: String
    let systemImage: String
    let color: Color
    var expandsToFillWidth = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 5) {
                Image(systemName: systemImage)
                    .font(.system(size: 12, weight: .bold))
                Text(title)
                    .font(.system(size: 12, weight: .bold))
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)
            }
            .foregroundStyle(color)
            .padding(.horizontal, 10)
            .frame(minWidth: 64)
            .frame(maxWidth: expandsToFillWidth ? .infinity : nil)
            .frame(height: 34)
            .background(Capsule().fill(color.opacity(0.12)))
        }
        .buttonStyle(.plain)
    }
}

struct ImportanceToggle: View {
    @EnvironmentObject private var language: LanguageManager

    let importance: ReminderImportance
    let action: () -> Void

    private var isImportant: Bool {
        importance == .important
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 4) {
                Image(systemName: isImportant ? "exclamationmark.circle.fill" : "circle")
                    .font(.system(size: 10, weight: .bold))
                Text(isImportant ? language[.important] : language[.normal])
                    .font(.system(size: 11, weight: .bold))
                    .lineLimit(1)
                    .minimumScaleFactor(0.78)
            }
            .foregroundStyle(isImportant ? LumeNoteTheme.warning : LumeNoteTheme.secondaryInk)
            .padding(.horizontal, 8)
            .frame(minWidth: 58)
            .frame(height: 24)
            .background(Capsule().fill((isImportant ? LumeNoteTheme.warning : LumeNoteTheme.secondaryInk).opacity(0.12)))
        }
        .buttonStyle(.plain)
    }
}

struct ImportanceBadge: View {
    @EnvironmentObject private var language: LanguageManager

    let importance: ReminderImportance

    private var isImportant: Bool {
        importance == .important
    }

    var body: some View {
        HStack(spacing: 4) {
            Image(systemName: isImportant ? "exclamationmark.circle.fill" : "circle")
                .font(.system(size: 10, weight: .bold))
            Text(isImportant ? language[.important] : language[.normal])
                .font(.system(size: 11, weight: .bold))
                .lineLimit(1)
                .minimumScaleFactor(0.78)
        }
        .foregroundStyle(isImportant ? LumeNoteTheme.warning : LumeNoteTheme.secondaryInk)
        .padding(.horizontal, 8)
        .frame(minWidth: 58)
        .frame(height: 24)
        .background(Capsule().fill((isImportant ? LumeNoteTheme.warning : LumeNoteTheme.secondaryInk).opacity(0.12)))
    }
}

struct SettingsRow<Trailing: View>: View {
    let title: String
    var subtitle: String?
    var systemImage: String?
    var iconColor: Color
    private let trailing: Trailing

    init(
        title: String,
        subtitle: String? = nil,
        systemImage: String? = nil,
        iconColor: Color = LumeNoteTheme.purple,
        @ViewBuilder trailing: () -> Trailing
    ) {
        self.title = title
        self.subtitle = subtitle
        self.systemImage = systemImage
        self.iconColor = iconColor
        self.trailing = trailing()
    }

    var body: some View {
        HStack(spacing: 12) {
            if let systemImage {
                Image(systemName: systemImage)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(iconColor)
                    .frame(width: 22)
            }

            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(LumeNoteTheme.ink)
                if let subtitle {
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                }
            }

            Spacer(minLength: 12)
            trailing
        }
        .frame(minHeight: 44)
        .padding(.horizontal, 12)
        .padding(.vertical, 5)
        .contentShape(Rectangle())
    }
}

struct EmptyState: View {
    let title: String
    let systemImage: String

    var body: some View {
        VStack(spacing: 10) {
            IconCircle(systemName: systemImage, color: LumeNoteTheme.purple, size: 40)
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .cueCard()
    }
}

struct ThinDivider: View {
    var color: Color = LumeNoteTheme.line

    var body: some View {
        Rectangle()
            .fill(color)
            .frame(height: 1)
            .padding(.horizontal, 12)
    }
}

struct MetricCard: View {
    let value: String
    let title: String
    let color: Color

    var body: some View {
        VStack(spacing: 5) {
            Text(value)
                .font(.system(size: 22, weight: .bold, design: .rounded))
                .foregroundStyle(color)
                .minimumScaleFactor(0.75)
            Text(title)
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(LumeNoteTheme.secondaryInk)
                .lineLimit(1)
                .minimumScaleFactor(0.7)
        }
        .frame(maxWidth: .infinity)
        .frame(height: 72)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(color.opacity(0.11))
        )
    }
}
