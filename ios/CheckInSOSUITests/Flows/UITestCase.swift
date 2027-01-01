import XCTest

/// Launches the app with fresh mock data and the fixed clock (`-ui-testing`).
class UITestCase: XCTestCase {
    var app: XCUIApplication!
    /// Launch arguments besides `-ui-testing`.
    var extraArguments: [String] { [] }

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launchArguments = ["-ui-testing"] + extraArguments
        app.launch()
    }

    var home: HomeRobot { HomeRobot(app).assertShown() }
}
