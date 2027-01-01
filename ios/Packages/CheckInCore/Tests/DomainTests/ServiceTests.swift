import Foundation
import Testing
@testable import Domain

@Suite struct ScoreCalculatorTests {
    @Test func reproducesPrototypeExamples() {
        #expect(ScoreCalculator.score(Assessment(physical: .good, mood: .pleasant)) == 76)
        #expect(ScoreCalculator.score(Assessment(physical: .ill, mood: .anxious)) == 38)
    }

    @Test func scoresStayWithinZeroToHundred() {
        for p in PhysicalWellbeing.allCases {
            for m in Mood.allCases {
                #expect((0...100).contains(ScoreCalculator.score(Assessment(physical: p, mood: m))))
            }
        }
        #expect(ScoreCalculator.score(Assessment(physical: .fine, mood: .happy)) == 100)
        #expect(ScoreCalculator.score(Assessment(physical: .verySick, mood: .depressed)) == 10)
    }

    @Test(arguments: [(69, false), (70, true), (100, true), (0, false)])
    func goodThreshold(score: Int, good: Bool) {
        #expect(ScoreCalculator.isGood(score) == good)
    }
}

@Suite struct EntityTests {
    @Test(arguments: [
        (TimelineEventKind.score(38), "Score 38", TimelineSeverity.critical),
        (.score(76), "Score 76", .ok),
        (.lowScoreAlert, "You were alerted: low score", .critical),
        (.missedCheckInAlert, "You were alerted: missed check-in", .critical),
    ])
    func timelineCopyAndSeverity(kind: TimelineEventKind, title: String, severity: TimelineSeverity) {
        #expect(kind.title == title)
        #expect(kind.severity == severity)
    }

    @Test func oneRolePerHomeCard() {
        #expect(Role.allCases == [.olderAdult, .family])
    }

    @Test func timeProviders() {
        #expect(FixedTimeProvider(t0).now() == t0)
        #expect(abs(SystemTimeProvider().now().timeIntervalSinceNow) < 5)
    }
}
