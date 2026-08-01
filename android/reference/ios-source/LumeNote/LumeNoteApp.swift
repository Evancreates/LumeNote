import SwiftUI

@main
struct LumeNoteApp: App {
    @StateObject private var store = ReminderStore()
    @StateObject private var language = LanguageManager()
    @AppStorage(AppTheme.storageKey) private var appTheme = AppTheme.system.rawValue

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(store)
                .environmentObject(language)
                .preferredColorScheme(AppTheme(rawValue: appTheme)?.colorScheme)
        }
    }
}
