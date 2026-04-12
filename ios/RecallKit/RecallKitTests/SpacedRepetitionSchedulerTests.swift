import Foundation
import XCTest
@testable import RecallKit

final class SpacedRepetitionSchedulerTests: XCTestCase {
    func testSchedulerCasesMatchSharedSpec() throws {
        let casesDocument = try loadCasesDocument()
        let now = ISO8601DateFormatter().date(from: "2026-04-10T12:00:00Z")!

        for testCase in casesDocument.cases {
            let scheduledProgress = SpacedRepetitionScheduler.schedule(
                cardId: "test-card",
                deckId: "test-deck",
                existingProgress: testCase.input.userProgress,
                feedback: try XCTUnwrap(StudyFeedback(rawValue: testCase.rating)),
                mode: try XCTUnwrap(StudyMode(rawValue: testCase.mode)),
                now: now,
                calendar: Calendar(identifier: .gregorian)
            )

            XCTAssertEqual(scheduledProgress.status.rawValue, testCase.expected.status, testCase.id)
            XCTAssertEqual(scheduledProgress.easinessFactor, testCase.expected.easinessFactor, accuracy: 0.0001, testCase.id)
            XCTAssertEqual(scheduledProgress.intervalDays, testCase.expected.intervalDays, testCase.id)
            XCTAssertEqual(scheduledProgress.repetitionCount, testCase.expected.repetitionCount, testCase.id)
            XCTAssertEqual(scheduledProgress.lapseCount, testCase.expected.lapseCount, testCase.id)
            XCTAssertEqual(scheduledProgress.lastResult?.rawValue, testCase.expected.lastResult, testCase.id)
        }
    }

    private func loadCasesDocument() throws -> SchedulerCasesDocument {
        let bundle = Bundle(for: SpacedRepetitionSchedulerTests.self)
        let url = try XCTUnwrap(
            bundle.url(forResource: "scheduler-cases", withExtension: "json", subdirectory: "shared-content/rules")
        )
        let data = try Data(contentsOf: url)
        return try JSONDecoder().decode(SchedulerCasesDocument.self, from: data)
    }
}

private struct SchedulerCasesDocument: Decodable {
    let version: String
    let cases: [SchedulerCase]
}

private struct SchedulerCase: Decodable {
    let id: String
    let mode: String
    let rating: String
    let input: SchedulerProgress
    let expected: SchedulerProgress
}

private struct SchedulerProgress: Decodable {
    let status: String
    let easinessFactor: Double
    let intervalDays: Int
    let repetitionCount: Int
    let lapseCount: Int
    let lastResult: String?

    var userProgress: UserCardProgress {
        UserCardProgress(
            cardId: "test-card",
            deckId: "test-deck",
            status: CardProgressStatus(rawValue: status) ?? .new,
            easinessFactor: easinessFactor,
            intervalDays: intervalDays,
            repetitionCount: repetitionCount,
            lapseCount: lapseCount,
            lastReviewedAt: nil,
            nextReviewAt: nil,
            lastResult: lastResult.flatMap(StudyFeedback.init(rawValue:)),
            firstLearnedAt: nil,
            updatedAt: Date(timeIntervalSince1970: 0)
        )
    }
}
