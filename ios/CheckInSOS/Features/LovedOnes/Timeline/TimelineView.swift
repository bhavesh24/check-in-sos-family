import SwiftUI

struct TimelineView: View {
    @State var viewModel: TimelineViewModel

    var body: some View {
        let rows = viewModel.rows
        ScrollViewReader { proxy in
            FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.canRetry ? viewModel.errorMessage : nil, errorCount: viewModel.errorCount,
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
                        ErrorBanner(message: error).scrolledToOnError()
                    }
                }
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(rows) { row in
                        TimelineRow(title: row.title, time: row.time, kind: row.kind,
                                    isFirst: row.index == 0, isLast: row.index == rows.count - 1)
                            .accessibilityIdentifier(row.testID)
                    }
                }
                .background(StaysInPlace(firstID: rows.first?.id))
            } actions: {
                EmptyView()
            }
            // Opens at the newest event.
            .onChange(of: rows.first?.id) { oldFirst, _ in
                if oldFirst == nil, let newest = rows.last?.id { proxy.scrollTo(newest, anchor: .bottom) }
            }
        }
        .navigationTitle("Timeline")
        .withBackButton()
        .task { await viewModel.load() }
    }
}
