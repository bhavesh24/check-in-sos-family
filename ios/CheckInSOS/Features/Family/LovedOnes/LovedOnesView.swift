import SwiftUI

struct LovedOnesView: View {
    @State var viewModel: LovedOnesViewModel

    var body: some View {
        FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.errorMessage, onRetry: viewModel.load) {
            GroupedList(items: viewModel.lovedOnes) { person in
                Button { viewModel.select(person) } label: {
                    PersonRow(name: person.name, subtitle: viewModel.subtitle(for: person), score: person.lastCheckIn?.score,
                              showsChevron: true)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("lovedOnes.row.\(person.id)")
            }
        } actions: {
            EmptyView()
        }
        .navigationTitle("Your loved ones")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
