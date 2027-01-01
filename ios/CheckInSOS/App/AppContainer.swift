import Data
import Domain
import Foundation

/// Composition root (excluded from coverage): the only presentation file that imports Data.
/// Wires repositories → use cases → ViewModels by constructor injection.
@MainActor
final class AppContainer {
    static let uiTestingArgument = "-ui-testing"

    let time: any TimeProvider
    let timeZone: TimeZone
    let currentOlderAdultId: String

    private let olderAdults: any OlderAdultRepository
    private let timeline: any TimelineRepository

    init(source: MockDataSource, time: any TimeProvider, timeZone: TimeZone,
         currentOlderAdultId: String = MockFixtures.currentOlderAdultId) {
        self.time = time
        self.timeZone = timeZone
        self.currentOlderAdultId = currentOlderAdultId
        olderAdults = OlderAdultRepositoryImpl(source: source)
        timeline = TimelineRepositoryImpl(source: source)
    }

    /// `-ui-testing`: fresh mock data, the fixed clock and UTC times so tests are deterministic.
    static func make(arguments: [String]) -> AppContainer {
        if arguments.contains(uiTestingArgument) {
            let now = MockFixtures.fixedNow
            return AppContainer(source: MockDataSource(now: now), time: FixedTimeProvider(now),
                                timeZone: TimeZone(identifier: "UTC")!)
        }
        return AppContainer(source: MockDataSource(now: Date()), time: SystemTimeProvider(), timeZone: .current)
    }

    // MARK: ViewModels

    func makeHome(onSelect: @escaping (Role) -> Void) -> HomeViewModel {
        HomeViewModel(onSelect: onSelect)
    }

    func makeAssessment(onSubmitted: @escaping (AssessmentResult) -> Void) -> AssessmentViewModel {
        AssessmentViewModel(
            submitAssessment: SubmitAssessment(olderAdults: olderAdults, timeline: timeline, time: time),
            olderAdultId: currentOlderAdultId, onSubmitted: onSubmitted)
    }

    func makeScore(score: Int, familyNotified: Bool, onDone: @escaping () -> Void) -> ScoreViewModel {
        ScoreViewModel(score: score, familyNotified: familyNotified, onDone: onDone)
    }

    func makeLovedOnes(onSelect: @escaping (String) -> Void) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(olderAdults: olderAdults), time: time, timeZone: timeZone,
                           onSelect: onSelect)
    }

    func makeStatus(olderAdultId: String, onTimeline: @escaping (String) -> Void) -> StatusViewModel {
        StatusViewModel(olderAdultId: olderAdultId, getStatus: GetLovedOneStatus(olderAdults: olderAdults),
                        getScoreHistory: GetScoreHistory(olderAdults: olderAdults), time: time, timeZone: timeZone,
                        onTimeline: onTimeline)
    }

    func makeTimeline(olderAdultId: String) -> TimelineViewModel {
        TimelineViewModel(olderAdultId: olderAdultId, getTimeline: GetTimeline(timeline: timeline), timeZone: timeZone)
    }
}
