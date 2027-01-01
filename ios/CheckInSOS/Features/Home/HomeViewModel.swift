import Observation

/// The cards on Home, in the order shown.
enum HomeCard: CaseIterable, Sendable {
    case checkIn, family, lovedOnes

    /// The flow the card opens; its badge takes that colour.
    var flow: AppFlow {
        switch self {
        case .checkIn, .family: .aboutMe
        case .lovedOnes: .lovedOnes
        }
    }
}

private extension HomeCard {
    var title: String {
        switch self {
        case .checkIn: "Check in"
        case .family: "My family"
        case .lovedOnes: "Loved ones"
        }
    }

    var description: String {
        switch self {
        case .checkIn: "Do your daily check-in"
        case .family: "Choose who is told if you need help"
        case .lovedOnes: "See how your loved ones are doing"
        }
    }

    var testID: String {
        switch self {
        case .checkIn: "home.checkIn"
        case .family: "home.family"
        case .lovedOnes: "home.lovedOnes"
        }
    }
}

/// Home: one card for each thing the user can do.
@MainActor @Observable
final class HomeViewModel {
    struct Option: Identifiable, Equatable {
        let card: HomeCard
        let title: String
        let description: String
        let id: String
    }

    /// In the order shown on screen.
    let options: [Option] = HomeCard.allCases.map {
        Option(card: $0, title: $0.title, description: $0.description, id: $0.testID)
    }

    private let onSelect: (HomeCard) -> Void

    init(onSelect: @escaping (HomeCard) -> Void) {
        self.onSelect = onSelect
    }

    func select(_ card: HomeCard) { onSelect(card) }
}
