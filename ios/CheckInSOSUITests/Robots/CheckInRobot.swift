import XCTest

final class CheckInRobot: Robot {
    @discardableResult
    func assertCheckInShown() -> Self {
        assertTitle("Check-in")
        assertStep(1, of: 2)
        return self
    }

    @discardableResult
    func answer(physical: String, mood: String) -> Self {
        tapAboveBar("checkIn.physical.\(physical)", barId: "checkIn.submit")
        tapAboveBar("checkIn.mood.\(mood)", barId: "checkIn.submit")
        XCTAssertTrue(element("checkIn.physical.\(physical)").isSelected)
        XCTAssertTrue(element("checkIn.mood.\(mood)").isSelected)
        return self
    }

    @discardableResult
    func submit() -> Self {
        tap("checkIn.submit")
        assertTitle("Score")
        assertStep(2, of: 2)
        return self
    }

    @discardableResult
    func assertScore(_ score: Int, familyNotified: Bool) -> Self {
        assertLabel("score.value", "Score \(score) out of 100")
        if familyNotified {
            assertLabel("score.familyNotified", "We're letting your family know you may need them.")
        } else {
            assertMissing("score.familyNotified")
        }
        if score >= 70 {
            assertLabel("score.reassurance", "You're doing well today.")
        } else {
            assertMissing("score.reassurance")
        }
        if score < 70 {
            assertLabel("score.urgentHelp", "If you need urgent help, call 999. For medical advice, call 111.")
        } else {
            assertMissing("score.urgentHelp")
        }
        if score < 70, !familyNotified {
            assertLabel("score.noFamily", "Nobody was told, because you haven't added any family yet.")
        } else {
            assertMissing("score.noFamily")
            assertMissing("score.addFamily")
        }
        return self
    }

    func addFamily() -> MyFamilyRobot { tap("score.addFamily"); return MyFamilyRobot(app) }
    func done() -> HomeRobot { tap("score.done"); return HomeRobot(app) }
}
