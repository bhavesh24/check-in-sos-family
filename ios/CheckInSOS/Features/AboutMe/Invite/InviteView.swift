import SwiftUI

struct InviteView: View {
    @Environment(\.flowTheme) private var theme
    @State var viewModel: InviteViewModel
    @ScaledMetric(relativeTo: .largeTitle) private var codeSize: CGFloat = 36

    var body: some View {
        FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.errorMessage, errorCount: viewModel.errorCount,
                   onRetry: viewModel.canRetry ? { await viewModel.load() } : nil) {
            BodyText("Give this code to one family member. They enter it in their app to follow you.")
            if let code = viewModel.code {
                VStack(spacing: 12) {
                    Text(code)
                        .font(.system(size: codeSize, weight: .bold, design: .monospaced))
                        .foregroundStyle(theme.primary)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                        .speechSpellsOutCharacters()
                        .accessibilityIdentifier("invite.code")
                    Text(viewModel.expiresText)
                        .font(.subheadline)
                        .foregroundStyle(Theme.secondaryText)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityIdentifier("invite.expires")
                }
                .padding(Theme.spacing)
                .frame(maxWidth: .infinity)
                .background(theme.surfaceTint, in: RoundedRectangle(cornerRadius: Theme.cornerRadius + 4))
            }
        } actions: {
            ShareLink("Share code", item: viewModel.shareText)
                .labelStyle(.titleOnly)
                .buttonStyle(.primary)
                .disabled(!viewModel.canUseButtons)
                .accessibilityIdentifier("invite.share")
            Button("Make another code") { Task { await viewModel.makeAnother() } }
                .buttonStyle(.secondary)
                .disabled(!viewModel.canUseButtons)
                .accessibilityIdentifier("invite.another")
        }
        .navigationTitle("Invite family")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
