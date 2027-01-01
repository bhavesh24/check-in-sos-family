import XCTest

final class FamilyRobot: Robot {
    @discardableResult
    func assertLovedOnesShown() -> Self {
        assertTitle("Your loved ones")
        XCTAssertTrue(waitFor("lovedOnes.row.oa-1").label.contains("Margaret Wilson"))
        XCTAssertTrue(element("lovedOnes.row.oa-1").label.contains("Score 76"))
        XCTAssertTrue(element("lovedOnes.row.oa-1").label.contains("Last check-in Today, 08:00"))
        XCTAssertTrue(element("lovedOnes.row.oa-2").label.contains("Score 38"))
        XCTAssertTrue(element("lovedOnes.row.oa-3").label.contains("No score yet"))
        return self
    }

    @discardableResult
    func openStatus(_ id: String, name: String) -> Self {
        tap("lovedOnes.row.\(id)")
        assertTitle(name)
        return self
    }

    @discardableResult
    func assertStatus(scoreLabel: String) -> Self {
        assertLabel("status.score", scoreLabel)
        return self
    }

    /// "Last check-in …" line, and the trend chart's label (nil when it is hidden).
    @discardableResult
    func assertCheckIns(lastCheckIn: String, trend: String?) -> Self {
        assertLabel("status.lastCheckIn", lastCheckIn)
        if let trend { assertLabel("status.trend", trend) } else { assertMissing("status.trend") }
        return self
    }

    @discardableResult
    func openTimeline() -> Self {
        tap("status.timeline")
        assertTitle("Timeline")
        return self
    }

    @discardableResult
    func assertTimeline(_ events: [String]) -> Self {
        for (index, text) in events.enumerated() {
            assertLabel("timeline.event.\(index)", text)
        }
        assertMissing("timeline.event.\(events.count)")
        return self
    }
}
