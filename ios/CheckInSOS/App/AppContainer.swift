import Data
import Domain
import Foundation

/// Composition root (excluded from coverage): the only presentation file that imports Data.
/// Wires repositories → use cases → ViewModels by constructor injection.
@MainActor
final class AppContainer {
    static let uiTestingArgument = "-ui-testing"
    /// With `-ui-testing`: each kind of request fails once, then works.
    static let offlineFirstTryArgument = "-offline-first-try"

    let time: any TimeProvider
    let timeZone: TimeZone

    private let lovedOnes: any LovedOneRepository
    private let checkIns: any CheckInRepository

    init(source: MockDataSource, time: any TimeProvider, timeZone: TimeZone) {
        self.time = time
        self.timeZone = timeZone
        lovedOnes = LovedOneRepositoryImpl(source: source)
        checkIns = CheckInRepositoryImpl(source: source)
    }

    /// `-ui-testing`: fresh mock data, the fixed clock and UTC times so tests are deterministic.
    static func make(arguments: [String]) -> AppContainer {
        if arguments.contains(uiTestingArgument) {
            let now = MockFixtures.fixedNow
            return AppContainer(source: MockDataSource(now: now, offlineFirstTry: arguments.contains(offlineFirstTryArgument)),
                                time: FixedTimeProvider(now), timeZone: TimeZone(identifier: "UTC")!)
        }
        return AppContainer(source: MockDataSource(now: Date()), time: SystemTimeProvider(), timeZone: .current)
    }

    // MARK: ViewModels

    func makeHome(onSelect: @escaping (AppFlow) -> Void) -> HomeViewModel {
        HomeViewModel(onSelect: onSelect)
    }

    func makeAssessment(onSubmitted: @escaping (CheckInResult) -> Void) -> AssessmentViewModel {
        AssessmentViewModel(submitCheckIn: SubmitCheckIn(checkIns: checkIns), onSubmitted: onSubmitted)
    }

    func makeScore(score: Int, familyNotified: Bool, onDone: @escaping () -> Void) -> ScoreViewModel {
        ScoreViewModel(score: score, familyNotified: familyNotified, onDone: onDone)
    }

    func makeLovedOnes(onSelect: @escaping (String) -> Void) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(lovedOnes: lovedOnes), time: time, timeZone: timeZone,
                           onSelect: onSelect)
    }

    func makeStatus(personId: String, onTimeline: @escaping (String) -> Void,
                    onUnlinked: @escaping () -> Void) -> StatusViewModel {
        StatusViewModel(personId: personId, getStatus: GetLovedOneStatus(lovedOnes: lovedOnes),
                        time: time, timeZone: timeZone, onTimeline: onTimeline, onUnlinked: onUnlinked)
    }

    func makeTimeline(personId: String, onUnlinked: @escaping () -> Void) -> TimelineViewModel {
        TimelineViewModel(personId: personId, getTimeline: GetTimeline(lovedOnes: lovedOnes),
                          time: time, timeZone: timeZone, onUnlinked: onUnlinked)
    }
}
