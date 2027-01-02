import XCTest

final class HomeRobot: Robot {
    @discardableResult
    func assertShown() -> Self {
        assertTitle("Home")
        for id in ["home.checkIn", "home.family", "home.lovedOnes"] {
            waitFor(id)
        }
        assertMissing("nav.back")
        return self
    }

    func openCheckIn() -> CheckInRobot { tap("home.checkIn"); return CheckInRobot(app) }
    func openLovedOnes() -> LovedOnesRobot { tap("home.lovedOnes"); return LovedOnesRobot(app) }
    func openMyFamily() -> MyFamilyRobot { tap("home.family"); return MyFamilyRobot(app) }
}
