import SwiftUI

struct AddLovedOneView: View {
    @State var viewModel: AddLovedOneViewModel

    var body: some View {
        FlowScreen(errorMessage: viewModel.errorMessage) {
            BodyText("Ask them to open My family and tap Invite family.")
            VStack(alignment: .leading, spacing: 8) {
                Text("Code")
                    .font(.headline)
                    .foregroundStyle(Theme.text)
                    .accessibilityHidden(true) // the field has the same label
                TextField("", text: $viewModel.code)
                    .font(.title3.monospaced())
                    .foregroundStyle(Theme.text)
                    .textInputAutocapitalization(.characters)
                    .autocorrectionDisabled()
                    .submitLabel(.done)
                    .onSubmit(submit)
                    .padding(.horizontal, Theme.spacing)
                    .frame(minHeight: Theme.primaryButtonHeight)
                    .overlay(RoundedRectangle(cornerRadius: Theme.cornerRadius)
                        .stroke(viewModel.codeError == nil ? Theme.secondaryText : Theme.statusCritical, lineWidth: 1))
                    .accessibilityLabel("Code")
                    .accessibilityIdentifier("redeem.code")
                if let error = viewModel.codeError {
                    ErrorBanner(message: error, testID: "redeem.error")
                }
            }
        } actions: {
            Button("Add", action: submit)
                .buttonStyle(.primary)
                .disabled(!viewModel.canSubmit)
                .accessibilityIdentifier("redeem.submit")
        }
        .navigationTitle("Add a loved one")
        .withBackButton()
    }

    private func submit() { Task { await viewModel.submit() } }
}
