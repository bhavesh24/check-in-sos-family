import SwiftUI

struct HomeView: View {
    @State var viewModel: HomeViewModel

    var body: some View {
        FlowScreen {
            VStack(spacing: 12) {
                ForEach(viewModel.options) { option in
                    RoleCard(title: option.title, description: option.description,
                             systemImage: option.card.systemImage, tint: Theme.color(for: option.card.flow)) {
                        viewModel.select(option.card)
                    }
                    .accessibilityIdentifier(option.id)
                }
            }
        } actions: {
            EmptyView()
        }
        .navigationTitle("Home")
    }
}

private extension HomeCard {
    var systemImage: String {
        switch self {
        case .checkIn: "person.fill.checkmark"
        case .family: "person.2.fill"
        case .lovedOnes: "heart.fill"
        }
    }
}
