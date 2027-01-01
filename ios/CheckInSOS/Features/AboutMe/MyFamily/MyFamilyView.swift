import SwiftUI

struct MyFamilyView: View {
    @State var viewModel: MyFamilyViewModel

    var body: some View {
        FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.errorMessage, errorCount: viewModel.errorCount,
                   onRetry: viewModel.canRetry ? { await viewModel.load() } : nil) {
            BodyText("These people are told if your score is low or you miss a check-in. They can see your scores, but not your answers.")
            if viewModel.isEmpty {
                MessageText(viewModel.emptyText, testID: "family.empty")
            }
            GroupedList(items: viewModel.family) { member in
                FamilyMemberRow(id: member.id, name: member.name, since: viewModel.sinceText(for: member),
                                canRemove: !viewModel.isRemoving) {
                    viewModel.askToRemove(member)
                }
            }
        } actions: {
            Button("Invite family", action: viewModel.invite)
                .buttonStyle(.primary)
                .disabled(viewModel.isRemoving)
                .accessibilityIdentifier("family.invite")
        }
        .alert(viewModel.removeTitle, isPresented: $viewModel.isConfirmingRemove) {
            Button("Remove", role: .destructive) { Task { await viewModel.confirmRemove() } }
                .accessibilityIdentifier("family.confirmRemove")
            Button("Cancel", role: .cancel) {}
                .accessibilityIdentifier("family.cancelRemove")
        } message: {
            Text(viewModel.removeMessage)
        }
        .navigationTitle("My family")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
