import SwiftUI

/// Standard screen layout: optional step progress, scrolling content, then the progress indicator or error.
/// The actions are pinned at the bottom.
struct FlowScreen<Content: View, Actions: View>: View {
    var step: Int?
    var totalSteps: Int?
    var isLoading = false
    var errorMessage: String?
    /// Adds "Try again" under the error.
    var onRetry: (() async -> Void)?
    @ViewBuilder var content: Content
    @ViewBuilder var actions: Actions

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                if let step, let totalSteps {
                    StepProgress(step: step, total: totalSteps)
                }
                content
                if isLoading {
                    ProgressView()
                        .controlSize(.large)
                        .frame(maxWidth: .infinity)
                        .accessibilityLabel("Loading")
                        .accessibilityIdentifier("loading")
                }
                if let errorMessage {
                    ErrorBanner(message: errorMessage)
                    if let onRetry {
                        Button("Try again") { Task { await onRetry() } }
                            .buttonStyle(.secondary)
                            .accessibilityIdentifier("error.retry")
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(Theme.spacing)
        }
        .safeAreaInset(edge: .bottom) {
            if Actions.self != EmptyView.self {
                VStack(spacing: 12) { actions }
                    .padding(Theme.spacing)
                    .background(Theme.background)
                    .accessibilityElement(children: .contain)
                    .accessibilityIdentifier("actionBar")
            }
        }
        .background(Theme.background)
    }
}

/// Normal copy that explains a screen.
struct BodyText: View {
    let text: String
    let testID: String?

    init(_ text: String, testID: String? = nil) {
        self.text = text
        self.testID = testID
    }

    var body: some View {
        Text(text)
            .font(.body)
            .foregroundStyle(Theme.text)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityIdentifier(testID ?? "")
    }
}

/// Large body copy used for messages.
struct MessageText: View {
    let text: String
    let testID: String?

    init(_ text: String, testID: String? = nil) {
        self.text = text
        self.testID = testID
    }

    var body: some View {
        Text(text)
            .font(.title2.weight(.semibold))
            .foregroundStyle(Theme.text)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityIdentifier(testID ?? "")
    }
}
