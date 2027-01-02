import SwiftUI

/// Standard screen layout: optional step progress, scrolling content, then the progress indicator or error.
/// The actions are pinned at the bottom.
struct FlowScreen<Content: View, Actions: View>: View {
    var step: Int?
    var totalSteps: Int?
    var isLoading = false
    var errorMessage: String?
    /// How often something has failed. Each time, the error scrolls into view, even if it says the same as before.
    var errorCount = 0
    /// Adds "Try again" under the error.
    var onRetry: (() async -> Void)?
    @ViewBuilder var content: Content
    @ViewBuilder var actions: Actions

    var body: some View {
        ScrollViewReader { proxy in
            scrollingContent
                .onChange(of: errorCount) { proxy.scrollTo(errorScrollID) }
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

    private var scrollingContent: some View {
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
                    VStack(alignment: .leading, spacing: 24) {
                        ErrorBanner(message: errorMessage)
                        if let onRetry {
                            Button("Try again") { Task { await onRetry() } }
                                .buttonStyle(.secondary)
                                .accessibilityIdentifier("error.retry")
                        }
                    }
                    .scrolledToOnError()
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(Theme.spacing)
        }
    }
}

private let errorScrollID = "FlowScreen.error"

extension View {
    /// Marks the error that `FlowScreen` scrolls to. Only needed for errors a screen draws in its own content.
    func scrolledToOnError() -> some View { id(errorScrollID) }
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
