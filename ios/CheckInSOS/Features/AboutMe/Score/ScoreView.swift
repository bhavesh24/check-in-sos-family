import SwiftUI

struct ScoreView: View {
    @State var viewModel: ScoreViewModel

    var body: some View {
        FlowScreen(step: viewModel.step, totalSteps: viewModel.totalSteps) {
            ScoreRing(score: viewModel.score, band: viewModel.band)
                .accessibilityIdentifier("score.value")
                .padding(.vertical, 24)
            if viewModel.showsReassurance {
                message(viewModel.reassuranceText, "score.reassurance")
            }
            if viewModel.showsFamilyNotified {
                message(viewModel.notificationText, "score.familyNotified")
            }
            if viewModel.showsNoFamily {
                message(viewModel.noFamilyText, "score.noFamily")
            }
            if let urgentHelp = viewModel.urgentHelpText {
                BodyText(urgentHelp, testID: "score.urgentHelp")
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
            }
        } actions: {
            if viewModel.showsNoFamily {
                Button("Add family") { viewModel.addFamily() }
                    .buttonStyle(.secondary)
                    .accessibilityIdentifier("score.addFamily")
            }
            Button("Done") { viewModel.done() }
                .buttonStyle(.primary)
                .accessibilityIdentifier("score.done")
        }
        .navigationTitle("Score")
        .withBackButton()
    }

    private func message(_ text: String, _ testID: String) -> some View {
        MessageText(text, testID: testID)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
    }
}
