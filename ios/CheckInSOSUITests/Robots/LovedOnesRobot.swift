import XCTest

final class LovedOnesRobot: Robot {
    @discardableResult
    func assertLovedOnesShown() -> Self {
        assertTitle("Loved ones")
        XCTAssertTrue(waitFor("lovedOnes.row.p-1").label.contains("Margaret Wilson"))
        XCTAssertTrue(element("lovedOnes.row.p-1").label.contains("Score 76"))
        XCTAssertTrue(element("lovedOnes.row.p-1").label.contains("Last check-in Today, 08:00"))
        XCTAssertTrue(element("lovedOnes.row.p-2").label.contains("Score 38"))
        XCTAssertTrue(element("lovedOnes.row.p-3").label.contains("No score yet"))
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

    /// Opens "Add a loved one", types the code and taps Add.
    func add(code: String) {
        tap("lovedOnes.add")
        assertTitle("Add a loved one")
        assertEnabled("redeem.submit", false)
        enterCode(code)
    }

    /// Replaces what is in the code field and taps Add.
    func enterCode(_ code: String) {
        let field = waitFor("redeem.code")
        field.tap()
        if let old = field.value as? String, old != field.placeholderValue {
            field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: old.count))
        }
        field.typeText(code)
        tap("redeem.submit")
    }

    @discardableResult
    func assertMissedAfter(_ hours: Int) -> Self {
        let row = scrollIntoView("status.missedAfter", barId: "status.timeline")
        XCTAssertEqual(row.label, "Tell me if they don't check in for")
        let shown = XCTNSPredicateExpectation(predicate: NSPredicate(format: "value == %@", "\(hours) hours"), object: row)
        XCTAssertEqual(XCTWaiter.wait(for: [shown], timeout: timeout), .completed, "Shows \(row.value ?? "nothing")")
        return self
    }

    func chooseMissedAfter(_ hours: Int) {
        tapAboveBar("status.missedAfter", barId: "status.timeline")
        tap("status.missedAfter.\(hours)")
    }

    /// Opens "Stop following …?" and answers it.
    func stopFollowing(_ name: String, confirm: Bool = true) {
        tapAboveBar("status.stopFollowing", barId: "status.timeline")
        let alert = app.alerts["Stop following \(name)?"]
        XCTAssertTrue(alert.waitForExistence(timeout: timeout))
        XCTAssertTrue(alert.staticTexts["You won't see their scores or be told if they need help."].exists)
        tap(confirm ? "status.confirmStop" : "status.cancelStop")
        XCTAssertTrue(alert.waitForNonExistence(timeout: timeout))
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
