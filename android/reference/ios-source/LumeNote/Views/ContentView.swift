import SwiftUI

private enum AppTab: Hashable {
    case today
    case schedule
    case my
}

struct ContentView: View {
    @EnvironmentObject private var language: LanguageManager
    @State private var selection: AppTab

    init() {
        let arguments = ProcessInfo.processInfo.arguments
        if arguments.contains("-LumeNotePreviewTabSchedule") {
            _selection = State(initialValue: .schedule)
        } else if arguments.contains("-LumeNotePreviewTabMy") {
            _selection = State(initialValue: .my)
        } else {
            _selection = State(initialValue: .today)
        }
    }

    var body: some View {
        TabView(selection: $selection) {
            TodayView {
                selection = .my
            }
            .tabItem {
                Label(language[.today], systemImage: "calendar.day.timeline.left")
            }
            .tag(AppTab.today)

            ScheduleView()
                .tabItem {
                    Label(language[.schedule], systemImage: "calendar")
                }
                .tag(AppTab.schedule)

            MineView()
                .tabItem {
                    Label(language[.my], systemImage: "person.crop.circle")
                }
                .tag(AppTab.my)
        }
        .tint(LumeNoteTheme.purple)
    }
}

private struct MineView: View {
    @EnvironmentObject private var language: LanguageManager

    var body: some View {
        NavigationStack {
            ZStack {
                LumeNoteBackground()

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 22) {
                        PageHeader(title: language[.my], subtitle: language[.appName]) {
                            EmptyView()
                        }

                        VStack(spacing: 0) {
                            NavigationLink {
                                RecordsView()
                            } label: {
                                SettingsRow(title: language[.records], systemImage: "chart.bar.doc.horizontal", iconColor: LumeNoteTheme.blue) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                }
                            }
                            .buttonStyle(.plain)

                            ThinDivider()

                            NavigationLink {
                                SettingsView()
                            } label: {
                                SettingsRow(title: language[.settings], systemImage: "gearshape", iconColor: LumeNoteTheme.secondaryInk) {
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 12, weight: .bold))
                                        .foregroundStyle(LumeNoteTheme.secondaryInk)
                                }
                            }
                            .buttonStyle(.plain)
                        }
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(LumeNoteTheme.card)
                                .shadow(color: Color.black.opacity(0.04), radius: 14, y: 7)
                        )
                    }
                    .padding(.horizontal, 20)
                    .padding(.top, 22)
                    .padding(.bottom, 88)
                }
            }
        }
    }
}

struct ContentView_Previews: PreviewProvider {
    @MainActor
    static var previews: some View {
        ContentView()
            .environmentObject(ReminderStore())
            .environmentObject(LanguageManager(storage: nil))
            .previewDisplayName("简体中文")
    }
}
