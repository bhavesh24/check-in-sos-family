import SwiftUI

struct HomeView: View {
    @State var viewModel: HomeViewModel

    var body: some View {
        FlowScreen {
            Text("Are you")
                .font(.title.weight(.bold))
                .foregroundStyle(Theme.text)
                .accessibilityAddTraits(.isHeader)
            VStack(spacing: 12) {
                ForEach(viewModel.options) { option in
                    RoleCard(title: option.title, description: option.description,
                             systemImage: option.flow.systemImage, tint: Theme.color(for: option.flow)) {
                        viewModel.select(option.flow)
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

private extension AppFlow {
    var systemImage: String {
        switch self {
        case .aboutMe: "person.fill.checkmark"
        case .lovedOnes: "person.2.fill"
        }
    }
}
