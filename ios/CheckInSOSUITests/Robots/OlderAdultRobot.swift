import XCTest

final class OlderAdultRobot: Robot {
    @discardableResult
    func assertAssessmentShown() -> Self {
        assertTitle("Assessment")
        assertStep(1, of: 2)
        return self
    }

    @discardableResult
    func answer(physical: String, mood: String) -> Self {
        tapAboveBar("assessment.physical.\(physical)", barId: "assessment.submit")
        tapAboveBar("assessment.mood.\(mood)", barId: "assessment.submit")
        XCTAssertTrue(element("assessment.physical.\(physical)").isSelected)
        XCTAssertTrue(element("assessment.mood.\(mood)").isSelected)
        return self
    }

    @discardableResult
    func submit() -> Self {
        tap("assessment.submit")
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
        return self
    }

    func done() -> HomeRobot { tap("score.done"); return HomeRobot(app) }
}
