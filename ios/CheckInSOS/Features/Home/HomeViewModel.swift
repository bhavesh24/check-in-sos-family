import Observation

/// AppFlow picker — the demo entry point.
@MainActor @Observable
final class HomeViewModel {
    struct Option: Identifiable, Equatable {
        let flow: AppFlow
        let title: String
        let description: String
        let id: String
    }

    /// In the order shown on screen.
    let options: [Option] = AppFlow.allCases.map {
        Option(flow: $0, title: HomeViewModel.title(for: $0), description: HomeViewModel.description(for: $0),
               id: HomeViewModel.testID(for: $0))
    }

    private let onSelect: (AppFlow) -> Void

    init(onSelect: @escaping (AppFlow) -> Void) {
        self.onSelect = onSelect
    }

    func select(_ flow: AppFlow) { onSelect(flow) }

    static func testID(for flow: AppFlow) -> String {
        switch flow {
        case .aboutMe: "home.role.olderAdult"
        case .lovedOnes: "home.role.family"
        }
    }

    static func title(for flow: AppFlow) -> String {
        switch flow {
        case .aboutMe: "Old age adult"
        case .lovedOnes: "Concerned family"
        }
    }

    static func description(for flow: AppFlow) -> String {
        switch flow {
        case .aboutMe: "Do your daily check-in"
        case .lovedOnes: "See how your loved ones are doing"
        }
    }
}
