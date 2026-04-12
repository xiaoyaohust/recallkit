import SwiftUI

extension Color {
    init(hex: UInt, opacity: Double = 1.0) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: opacity
        )
    }

    static let rkBackground = Color(hex: 0xF6F2E8)
    static let rkSurface = Color(hex: 0xFFFCF8)
    static let rkSurfaceSecondary = Color(hex: 0xF0E9DD)
    static let rkPrimary = Color(hex: 0x2F6B5F)
    static let rkPrimarySoft = Color(hex: 0xDDEBE6)
    static let rkAccent = Color(hex: 0xB66D3C)
    static let rkTextPrimary = Color(hex: 0x1E2724)
    static let rkTextSecondary = Color(hex: 0x586661)
    static let rkBorder = Color(hex: 0xDDD2C0)
}
