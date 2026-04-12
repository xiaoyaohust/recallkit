import SwiftUI

struct RecallKitPanel<Content: View>: View {
    private let content: Content

    init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: RecallKitTheme.Spacing.medium) {
            content
        }
        .padding(RecallKitTheme.Spacing.large)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.rkSurface)
        .clipShape(RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.large, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: RecallKitTheme.CornerRadius.large, style: .continuous)
                .stroke(Color.rkBorder.opacity(0.7), lineWidth: 1)
        )
        .shadow(color: .black.opacity(RecallKitTheme.Shadow.opacity), radius: RecallKitTheme.Shadow.radius, y: RecallKitTheme.Shadow.y)
    }
}

#Preview {
    RecallKitPanel {
        Text("Preview")
    }
    .padding()
    .background(Color.rkBackground)
}
