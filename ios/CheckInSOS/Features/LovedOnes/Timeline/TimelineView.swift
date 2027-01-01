import SwiftUI

struct TimelineView: View {
    @State var viewModel: TimelineViewModel

    var body: some View {
        let rows = viewModel.rows
        ScrollViewReader { proxy in
            FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.canRetry ? viewModel.errorMessage : nil,
                       onRetry: viewModel.load) {
                if viewModel.isEmpty {
                    MessageText(viewModel.emptyText, testID: "timeline.empty")
                }
                if viewModel.canShowEarlier {
                    Button("Show earlier") { Task { await viewModel.showEarlier() } }
                        .buttonStyle(.secondary)
                        .disabled(viewModel.isLoadingEarlier)
                        .accessibilityIdentifier("timeline.earlier")
                    if let error = viewModel.errorMessage, !viewModel.canRetry {
                        ErrorBanner(message: error)
                    }
                }
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(rows) { row in
                        TimelineRow(title: row.title, time: row.time, kind: row.kind,
                                    isFirst: row.index == 0, isLast: row.index == rows.count - 1)
                            .accessibilityIdentifier(row.testID)
                    }
                }
            } actions: {
                EmptyView()
            }
            // Opens at the newest event. Earlier events then go above what was on screen.
            .onChange(of: rows.first?.id) { oldFirst, _ in
                if let oldFirst {
                    proxy.scrollTo(oldFirst, anchor: .top)
                } else if let newest = rows.last?.id {
                    proxy.scrollTo(newest, anchor: .bottom)
                }
            }
        }
        .navigationTitle("Timeline")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
