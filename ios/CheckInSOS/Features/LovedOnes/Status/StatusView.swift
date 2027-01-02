import SwiftUI

struct StatusView: View {
    @Environment(\.flowTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State var viewModel: StatusViewModel

    var body: some View {
        FlowScreen(isLoading: viewModel.isLoading, errorMessage: viewModel.errorMessage, errorCount: viewModel.errorCount,
                   onRetry: viewModel.canRetry ? { await viewModel.load() } : nil) {
            if viewModel.status != nil {
                VStack(spacing: 8) {
                    Text(viewModel.scoreCaption)
                        .font(.headline)
                        .foregroundStyle(Theme.secondaryText)
                    if let score = viewModel.score, let band = viewModel.band {
                        ScoreRing(score: score, band: band, size: 160)
                            .accessibilityIdentifier("status.score")
                    } else {
                        ScoreNumeral(score: nil)
                            .accessibilityIdentifier("status.score")
                    }
                    Label(viewModel.lastCheckInText, systemImage: "clock")
                        .font(.subheadline)
                        .foregroundStyle(Theme.secondaryText)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityElement(children: .combine)
                        .accessibilityIdentifier("status.lastCheckIn")
                }
                .frame(maxWidth: .infinity)

                if viewModel.showsTrend {
                    section(viewModel.trendTitle) {
                        ScoreTrendChart(records: viewModel.history, accessibilityText: viewModel.trendAccessibilityText)
                            .padding(Theme.spacing)
                            .background(theme.surfaceTint, in: RoundedRectangle(cornerRadius: Theme.cornerRadius + 4))
                            .accessibilityIdentifier("status.trend")
                    }
                }

                missedAfter
                Button(action: viewModel.askToStop) {
                    Text("Stop following")
                        .font(.headline)
                        .foregroundStyle(viewModel.isBusy ? Theme.disabledText : Theme.statusCritical)
                        .frame(maxWidth: .infinity, minHeight: Theme.minTouchTarget)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(viewModel.isBusy)
                .accessibilityIdentifier("status.stopFollowing")
            }
        } actions: {
            Button("Timeline", action: viewModel.openTimeline)
                .buttonStyle(.secondary)
                .disabled(viewModel.isBusy)
                .accessibilityIdentifier("status.timeline")
        }
        .alert(viewModel.stopTitle, isPresented: $viewModel.isConfirmingStop) {
            Button("Stop following", role: .destructive) { Task { await viewModel.confirmStop() } }
                .accessibilityIdentifier("status.confirmStop")
            Button("Cancel", role: .cancel) {}
                .accessibilityIdentifier("status.cancelStop")
        } message: {
            Text(viewModel.stopMessage)
        }
        .navigationTitle(viewModel.title)
        .withBackButton()
        .task { await viewModel.load() }
    }

    /// "Tell me if they don't check in for", with the hours to choose from in a menu.
    private var missedAfter: some View {
        Menu {
            ForEach(StatusViewModel.missedAfterChoices, id: \.self) { hours in
                Toggle(StatusViewModel.hoursText(hours), isOn: Binding(
                    get: { hours == viewModel.missedAfterHours },
                    set: { _ in Task { await viewModel.setMissedAfter(hours) } }))
                    .accessibilityIdentifier("status.missedAfter.\(hours)")
            }
        } label: {
            AdaptiveStack(vertical: dynamicTypeSize.isAccessibilitySize) {
                Text(viewModel.missedAfterTitle)
                    .foregroundStyle(Theme.text)
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                HStack(spacing: 4) {
                    Text(viewModel.missedAfterText).fontWeight(.semibold).fixedSize()
                    Image(systemName: "chevron.up.chevron.down").font(.footnote.weight(.semibold))
                }
                .foregroundStyle(viewModel.isBusy ? Theme.disabledText : theme.primary)
            }
            .font(.body)
            .padding(.horizontal, Theme.spacing)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: Theme.primaryButtonHeight)
            .background(theme.surfaceTint, in: RoundedRectangle(cornerRadius: Theme.cornerRadius + 4))
            .contentShape(Rectangle())
        }
        .disabled(viewModel.isBusy)
        .accessibilityLabel(viewModel.missedAfterTitle)
        .accessibilityValue(viewModel.missedAfterText)
        .accessibilityIdentifier("status.missedAfter")
    }

    private func section(_ title: String, @ViewBuilder content: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(.headline)
                .foregroundStyle(Theme.text)
                .accessibilityAddTraits(.isHeader)
            content()
        }
    }
}
