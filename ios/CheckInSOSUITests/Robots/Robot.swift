import XCTest

/// Base page object: finds elements by the shared test IDs from docs/screens.md.
class Robot {
    let app: XCUIApplication
    let timeout: TimeInterval = 5

    required init(_ app: XCUIApplication) { self.app = app }

    func element(_ id: String) -> XCUIElement {
        app.descendants(matching: .any).matching(identifier: id).firstMatch
    }

    @discardableResult
    func waitFor(_ id: String, file: StaticString = #filePath, line: UInt = #line) -> XCUIElement {
        let el = element(id)
        XCTAssertTrue(el.waitForExistence(timeout: timeout), "Missing element '\(id)'", file: file, line: line)
        return el
    }

    func tap(_ id: String, file: StaticString = #filePath, line: UInt = #line) {
        waitFor(id, file: file, line: line).tap()
    }

    /// Scrolls until `id` sits clear of the pinned action bar (whose top button is `barId`) and the
    /// keyboard, then returns it.
    @discardableResult
    func scrollIntoView(_ id: String, barId: String, file: StaticString = #filePath, line: UInt = #line) -> XCUIElement {
        let target = waitFor(id, file: file, line: line)
        var attempts = 0
        // The keyboard's suggestion bar is also a scroll view, so pick the one holding the target.
        let scrollView = app.scrollViews.containing(.any, identifier: id).firstMatch
        while target.frame.maxY > visibleBottom(barId: barId) - 24, attempts < 6 {
            scrollView.swipeUp(velocity: .slow)
            attempts += 1
        }
        return target
    }

    /// Scrolls towards the top until `id` sits clear of the navigation bar, then returns it.
    func scrollDownTo(_ id: String, file: StaticString = #filePath, line: UInt = #line) -> XCUIElement {
        let target = waitFor(id, file: file, line: line), bar = app.navigationBars.firstMatch
        for _ in 0..<6 where target.frame.minY < bar.frame.maxY { app.scrollViews.firstMatch.swipeDown(velocity: .slow) }
        return target
    }

    func tapAboveBar(_ id: String, barId: String, file: StaticString = #filePath, line: UInt = #line) {
        scrollIntoView(id, barId: barId, file: file, line: line).tap()
    }

    private func visibleBottom(barId: String) -> CGFloat {
        var bottom = app.windows.firstMatch.frame.maxY
        let bar = element(barId)
        if bar.exists { bottom = min(bottom, bar.frame.minY) }
        let keyboard = app.keyboards.firstMatch
        if keyboard.exists { bottom = min(bottom, keyboard.frame.minY) }
        return bottom
    }

    func assertLabel(_ id: String, _ expected: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(waitFor(id, file: file, line: line).label, expected, file: file, line: line)
    }

    /// Whether any of `id` is inside the window and below the navigation bar (elements scrolled away still exist).
    func assertOnScreen(_ id: String, _ expected: Bool = true, file: StaticString = #filePath, line: UInt = #line) {
        let frame = waitFor(id, file: file, line: line).frame
        let shown = app.windows.firstMatch.frame.intersects(frame) && frame.maxY > app.navigationBars.firstMatch.frame.maxY
        XCTAssertEqual(shown, expected, "'\(id)' on screen", file: file, line: line)
    }

    /// Where `id` is once scrolling has stopped, including any bounce.
    func settledFrame(_ id: String) -> CGRect {
        let target = element(id)
        var last = target.frame
        for _ in 0..<20 {
            Thread.sleep(forTimeInterval: 0.2)
            let now = target.frame
            if now == last { break }
            last = now
        }
        return last
    }

    /// Waits until all of `id` is between the navigation bar and the pinned action bar.
    func assertScrolledIntoView(_ id: String, file: StaticString = #filePath, line: UInt = #line) {
        let target = waitFor(id, file: file, line: line), top = app.navigationBars.firstMatch, bar = element("actionBar")
        let inView = XCTNSPredicateExpectation(predicate: NSPredicate { _, _ in
            target.frame.minY >= top.frame.maxY && target.frame.maxY <= bar.frame.minY
        }, object: nil)
        XCTAssertEqual(XCTWaiter.wait(for: [inView], timeout: 3), .completed,
                       "'\(id)' at \(target.frame) isn't between \(top.frame) and \(bar.frame)", file: file, line: line)
    }

    func assertMissing(_ id: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertFalse(element(id).exists, "Unexpected element '\(id)'", file: file, line: line)
    }

    /// "Can't connect" with a "Try again" button; taps it and waits for the error to go.
    func retryAfterOffline(auditing: Bool = false, file: StaticString = #filePath, line: UInt = #line) {
        assertLabel("error.message", "Can't connect. Check your internet and try again.", file: file, line: line)
        if auditing { audit(file: file, line: line) }
        assertLabel("error.retry", "Try again", file: file, line: line)
        tap("error.retry", file: file, line: line)
        XCTAssertTrue(element("error.message").waitForNonExistence(timeout: timeout), file: file, line: line)
        assertMissing("error.retry", file: file, line: line)
    }

    func assertTitle(_ title: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(app.navigationBars[title].waitForExistence(timeout: timeout),
                      "Expected screen '\(title)'", file: file, line: line)
    }

    func assertStep(_ step: Int, of total: Int, file: StaticString = #filePath, line: UInt = #line) {
        assertLabel("stepProgress", "Step \(step) of \(total)", file: file, line: line)
    }

    func assertEnabled(_ id: String, _ enabled: Bool, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(waitFor(id, file: file, line: line).isEnabled, enabled, id, file: file, line: line)
    }

    /// Taps `nav.back` and hands over to the previous screen's robot.
    @discardableResult
    func back<R: Robot>(to _: R.Type = R.self) -> R {
        tap("nav.back")
        return R(app)
    }

    /// Fails the test on any accessibility issue (contrast, hit size, Dynamic Type clipping, missing labels).
    /// Pass `ignoringCutByBar` on screens that scroll under the bar, such as short landscape ones: an element cut in half by the opaque pinned bar
    /// (`actionBar`) is sampled against the bar's pixels, so only that false contrast hit is ignored. Elements
    /// inside the bar, or wholly above or below its top edge, are still audited.
    func audit(ignoringCutByBar: Bool = false, file: StaticString = #filePath, line: UInt = #line) {
        do {
            do {
                try auditFromTop(ignoringCutByBar: ignoringCutByBar)
            } catch let error as NSError where Self.isAuditTimeout(error) {
                // A freshly booted CI simulator can stall for 20-40 s. The audit then gives up without a
                // result, so run it once more. Issues it finds, and a second timeout, still fail the test.
                // The pause matters: straight after a timeout, the audit reports issues that aren't there.
                XCTContext.runActivity(named: "Accessibility audit timed out; running it once more") { _ in }
                Thread.sleep(forTimeInterval: 10)
                try auditFromTop(ignoringCutByBar: ignoringCutByBar)
            }
        } catch {
            XCTFail("Accessibility audit failed: \(error)", file: file, line: line)
        }
    }

    /// For content longer than the screen: audits it from the top, then scrolled to the end. An element cut in half by
    /// the pinned bar at the top is whole at the end, and the other way round for the navigation bar, so each element
    /// is audited in full once.
    func auditTopAndEnd(file: StaticString = #filePath, line: UInt = #line) {
        audit(ignoringCutByBar: true, file: file, line: line)
        app.scrollViews.firstMatch.swipeUp(velocity: .fast)
        app.scrollViews.firstMatch.swipeUp(velocity: .fast)
        // iOS 26 also fades out what is just below the bar (up to about 20 pt). Those elements are in full view at the
        // top, where the audit above has checked their contrast.
        let edge = app.navigationBars.firstMatch.frame.maxY + 20
        do {
            // The Dynamic Type check rescales the text, which leaves content that is scrolled to the end 15-18 pt lower.
            // Some simulators measure contrast after that, in the wrong place, so check contrast first, on its own.
            try app.performAccessibilityAudit(for: .contrast) { issue in
                guard let issueElement = issue.element else { return false }
                return issueElement.frame.minY < edge
            }
            try app.performAccessibilityAudit(for: .all.subtracting(.contrast))
        } catch {
            XCTFail("Accessibility audit failed at the end: \(error)", file: file, line: line)
        }
    }

    /// Content scrolled under the translucent navigation bar would fail contrast, so audit from the top.
    /// The swipes also wait for the app to be idle.
    private func auditFromTop(ignoringCutByBar: Bool) throws {
        let scrollView = app.scrollViews.firstMatch
        if scrollView.exists {
            scrollView.swipeDown(velocity: .fast)
            scrollView.swipeDown(velocity: .fast)
        }
        try app.performAccessibilityAudit { [self] issue in
            guard ignoringCutByBar, issue.auditType == .contrast, let issueElement = issue.element else { return false }
            let bar = element("actionBar")
            guard bar.exists else { return false }
            let edge = bar.frame.minY, frame = issueElement.frame
            return frame.minY < edge && frame.maxY > edge
        }
    }

    /// "Audit failed to complete in time": the audit produced no result, as opposed to finding an issue.
    private static func isAuditTimeout(_ error: NSError) -> Bool {
        error.domain == "com.apple.xcode.xctest.accessibilityAudit" && error.code == -56
    }
}
