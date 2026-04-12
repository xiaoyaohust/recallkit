import SwiftUI
import SwiftData

@main
struct RecallKitApp: App {
    var body: some Scene {
        WindowGroup {
            AppRootView()
                .preferredColorScheme(.light)
        }
        .modelContainer(for: [CardProgressRecord.self, StudySessionRecord.self])
    }
}
