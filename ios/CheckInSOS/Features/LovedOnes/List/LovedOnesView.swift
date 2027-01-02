import SwiftUI

struct LovedOnesView: View {
    @State var viewModel: LovedOnesViewModel

    var body: some View {
        FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.errorMessage, errorCount: viewModel.errorCount, onRetry: viewModel.load) {
            if viewModel.isEmpty {
                MessageText(viewModel.emptyText, testID: "lovedOnes.empty")
            }
            GroupedList(items: viewModel.lovedOnes) { person in
                Button { viewModel.select(person) } label: {
                    PersonRow(name: person.name, subtitle: viewModel.subtitle(for: person), score: person.lastCheckIn?.score,
                              showsChevron: true)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("lovedOnes.row.\(person.id)")
            }
        } actions: {
            Button("Add a loved one", action: viewModel.add)
                .buttonStyle(.primary)
                .accessibilityIdentifier("lovedOnes.add")
        }
        .navigationTitle("Loved ones")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
