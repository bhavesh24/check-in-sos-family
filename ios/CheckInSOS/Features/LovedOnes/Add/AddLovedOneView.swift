import SwiftUI

struct AddLovedOneView: View {
    @State var viewModel: AddLovedOneViewModel
    @FocusState private var isTyping: Bool

    var body: some View {
        FlowScreen(errorMessage: viewModel.errorMessage, errorCount: viewModel.errorCount) {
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
                    .focused($isTyping)
                    .submitLabel(.done)
                    .onSubmit(submit)
                    .padding(.horizontal, Theme.spacing)
                    .frame(minHeight: Theme.primaryButtonHeight)
                    .overlay(RoundedRectangle(cornerRadius: Theme.cornerRadius)
                        .stroke(viewModel.codeError == nil ? Theme.secondaryText : Theme.statusCritical, lineWidth: 1))
                    .accessibilityLabel("Code")
                    .accessibilityIdentifier("redeem.code")
                if let error = viewModel.codeError {
                    ErrorBanner(message: error, testID: "redeem.error").scrolledToOnError()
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

    private func submit() {
        isTyping = false // the keyboard could cover the error
        Task { await viewModel.submit() }
    }
}
