import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

enum AppTheme: String, CaseIterable, Identifiable {
    case system
    case light
    case dark

    static let storageKey = "LumeNote.appTheme"

    var id: String { rawValue }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
    }
}

enum LumeNoteTheme {
    static let purple = adaptiveColor(
        light: Color(red: 0.40, green: 0.22, blue: 0.88),
        dark: Color(red: 0.58, green: 0.42, blue: 1.00)
    )
    static let purpleSoft = adaptiveColor(
        light: Color(red: 0.93, green: 0.90, blue: 1.00),
        dark: Color(red: 0.20, green: 0.16, blue: 0.32)
    )
    static let lavender = adaptiveColor(
        light: Color(red: 0.78, green: 0.70, blue: 1.00),
        dark: Color(red: 0.46, green: 0.38, blue: 0.76)
    )
    static let ink = adaptiveColor(
        light: Color(red: 0.08, green: 0.08, blue: 0.12),
        dark: Color(red: 0.94, green: 0.94, blue: 0.98)
    )
    static let secondaryInk = adaptiveColor(
        light: Color(red: 0.43, green: 0.45, blue: 0.55),
        dark: Color(red: 0.68, green: 0.70, blue: 0.78)
    )
    static let card = adaptiveColor(
        light: Color.white.opacity(0.92),
        dark: Color(red: 0.14, green: 0.14, blue: 0.20).opacity(0.96)
    )
    static let line = adaptiveColor(
        light: Color(red: 0.90, green: 0.91, blue: 0.95),
        dark: Color(red: 0.24, green: 0.24, blue: 0.31)
    )
    static let success = Color(red: 0.10, green: 0.72, blue: 0.36)
    static let warning = Color(red: 1.00, green: 0.62, blue: 0.12)
    static let danger = Color(red: 1.00, green: 0.27, blue: 0.25)
    static let blue = Color(red: 0.35, green: 0.55, blue: 0.95)

    private static func adaptiveColor(light: Color, dark: Color) -> Color {
        #if canImport(UIKit)
        Color(UIColor { traitCollection in
            traitCollection.userInterfaceStyle == .dark ? UIColor(dark) : UIColor(light)
        })
        #else
        light
        #endif
    }
}

struct LumeNoteBackground: View {
    enum Variant {
        case standard
        case lavender
    }

    @Environment(\.colorScheme) private var colorScheme
    var variant: Variant = .standard

    var body: some View {
        LinearGradient(
            colors: colorScheme == .dark ? darkColors : lightColors,
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
        .ignoresSafeArea()
    }

    private var lightColors: [Color] {
        switch variant {
        case .standard:
            [
                Color(red: 0.98, green: 0.98, blue: 1.00),
                Color.white,
                Color(red: 0.96, green: 0.94, blue: 1.00)
            ]
        case .lavender:
            [
                Color(red: 0.97, green: 0.96, blue: 1.00),
                Color(red: 0.99, green: 0.985, blue: 1.00),
                Color(red: 0.95, green: 0.93, blue: 0.99)
            ]
        }
    }

    private var darkColors: [Color] {
        [
            Color(red: 0.06, green: 0.06, blue: 0.09),
            Color(red: 0.09, green: 0.09, blue: 0.13),
            Color(red: 0.12, green: 0.10, blue: 0.18)
        ]
    }
}

struct CueCardModifier: ViewModifier {
    var padding: CGFloat = 16
    var radius: CGFloat = 18

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(
                RoundedRectangle(cornerRadius: radius, style: .continuous)
                    .fill(LumeNoteTheme.card)
                    .shadow(color: Color.black.opacity(0.05), radius: 16, y: 8)
            )
    }
}

extension View {
    func cueCard(padding: CGFloat = 16, radius: CGFloat = 18) -> some View {
        modifier(CueCardModifier(padding: padding, radius: radius))
    }

    @ViewBuilder
    func cueInlineNavigationTitle() -> some View {
        #if os(iOS)
        navigationBarTitleDisplayMode(.inline)
        #else
        self
        #endif
    }
}
