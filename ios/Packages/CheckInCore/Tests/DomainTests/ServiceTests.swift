import Foundation
import Testing
@testable import Domain

@Suite struct ScoreThresholdTests {
    @Test(arguments: [(69, false), (70, true), (100, true), (0, false)])
    func goodThreshold(score: Int, good: Bool) {
        #expect(ScoreThreshold.isGood(score) == good)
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

    @Test func timeProviders() {
        #expect(FixedTimeProvider(t0).now() == t0)
        #expect(abs(SystemTimeProvider().now().timeIntervalSinceNow) < 5)
    }
}
