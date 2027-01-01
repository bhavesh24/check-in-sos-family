import XCTest

final class MyFamilyRobot: Robot {
    @discardableResult
    func assertShown() -> Self {
        assertTitle("My family")
        return self
    }

    @discardableResult
    func assertPriyaShown() -> Self {
        assertShown()
        assertLabel("family.row.l-1", "Priya Shah, Since 1 Jan 2026")
        assertLabel("family.remove.l-1", "Remove Priya Shah")
        assertMissing("family.empty")
        return self
    }

    @discardableResult
    func assertEmpty() -> Self {
        assertShown()
        assertLabel("family.empty", "You haven't added any family yet.")
        assertMissing("family.row.l-1")
        return self
    }

    /// Opens "Remove Priya Shah?" and answers it.
    @discardableResult
    func removePriya(confirm: Bool = true) -> Self {
        tap("family.remove.l-1")
        let alert = app.alerts["Remove Priya Shah?"]
        XCTAssertTrue(alert.waitForExistence(timeout: timeout))
        XCTAssertTrue(alert.staticTexts["They won't see your scores or be told if you need help."].exists)
        tap(confirm ? "family.confirmRemove" : "family.cancelRemove")
        XCTAssertTrue(alert.waitForNonExistence(timeout: timeout))
        return self
    }

    func invite() -> InviteRobot { tap("family.invite"); return InviteRobot(app) }
}

final class InviteRobot: Robot {
    @discardableResult
    func assertCode(_ code: String) -> Self {
        assertTitle("Invite family")
        XCTAssertTrue(element("invite.code").wait(for: \.label, toEqual: code, timeout: timeout))
        assertLabel("invite.expires", "Works once, until 22 Jan, 09:00")
        assertEnabled("invite.share", true)
        return self
    }

    @discardableResult
    func makeAnother() -> Self {
        tap("invite.another")
        return self
    }
}
