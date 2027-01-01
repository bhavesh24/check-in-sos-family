import Domain
import SwiftUI

// SwiftUI previews live here so they stay out of coverage (`/Previews/` is excluded by the script).
#Preview("Home") {
    RootView(container: AppContainer.make(arguments: [AppContainer.uiTestingArgument]))
}

#Preview("Design system") {
    ScrollView {
        VStack(spacing: 16) {
            StepProgress(step: 2, total: 4)
            ScoreNumeral(score: 76)
            ScoreRing(score: 76, band: .good)
            RoleCard(title: "Concerned family", description: "See how your loved ones are doing",
                     systemImage: "person.2.fill", tint: Theme.color(for: .lovedOnes)) {}
            ChoiceGrid(items: ["Good", "Ill"]) { title in
                ChoiceTile(title: title, systemImage: "star.fill", isSelected: title == "Good") {}
            }
            PersonRow(name: "Margaret Wilson", subtitle: "Last check-in Today, 08:00", score: 76, showsChevron: true)
            TimelineRow(title: "Score 38", time: "06:00", kind: .score(38), isFirst: true)
            Button("Primary") {}.buttonStyle(.primary)
            Button("Secondary") {}.buttonStyle(.secondary)
        }
        .padding()
    }
}

#Preview("Flow themes") {
    ScrollView {
        VStack(spacing: 24) {
            ForEach(AppFlow.allCases, id: \.self) { flow in
                VStack(spacing: 12) {
                    StepProgress(step: 1, total: 2)
                    ChoiceGrid(items: ["Good", "Ill"]) { title in
                        ChoiceTile(title: title, systemImage: "star.fill", isSelected: title == "Good") {}
                    }
                    PersonRow(name: "Margaret Wilson", score: 76)
                    Button("Primary") {}.buttonStyle(.primary)
                    Button("Secondary") {}.buttonStyle(.secondary)
                }
                .flowTheme(flow)
            }
        }
        .padding()
    }
}
