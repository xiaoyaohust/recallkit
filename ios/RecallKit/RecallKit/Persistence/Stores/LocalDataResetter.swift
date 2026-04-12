import Foundation
import SwiftData

enum LocalDataResetter {
    static func resetLearningData(context: ModelContext) throws {
        try CardProgressStore(context: context).deleteAll()
        try StudySessionStore(context: context).deleteAll()
    }
}
