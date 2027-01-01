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
    /// With `-ui-testing`: timelines come 5 events at a time.
    static let smallPagesArgument = "-small-pages"

    let time: any TimeProvider
    let timeZone: TimeZone

    private let lovedOnes: any LovedOneRepository
    private let checkIns: any CheckInRepository
    private let family: any FamilyRepository
    /// The phone's region, such as "GB". Decides which urgent help numbers Score mentions.
    private let region: String?

    init(source: MockDataSource, time: any TimeProvider, timeZone: TimeZone, region: String?) {
        self.region = region
        self.time = time
        self.timeZone = timeZone
        lovedOnes = LovedOneRepositoryImpl(source: source)
        checkIns = CheckInRepositoryImpl(source: source)
        family = FamilyRepositoryImpl(source: source)
    }

    /// `-ui-testing`: fresh mock data, the fixed clock, UTC times and the UK region, so tests are deterministic.
    static func make(arguments: [String]) -> AppContainer {
        if arguments.contains(uiTestingArgument) {
            let now = MockFixtures.fixedNow
            let source = MockDataSource(now: now, offlineFirstTry: arguments.contains(offlineFirstTryArgument),
                                        timelinePageSize: arguments.contains(smallPagesArgument) ? 5 : 50)
            return AppContainer(source: source,
                                time: FixedTimeProvider(now), timeZone: TimeZone(identifier: "UTC")!, region: "GB")
        }
        return AppContainer(source: MockDataSource(now: Date()), time: SystemTimeProvider(), timeZone: .current,
                            region: Locale.current.region?.identifier)
    }

    // MARK: ViewModels

    func makeHome(onSelect: @escaping (HomeCard) -> Void) -> HomeViewModel {
        HomeViewModel(onSelect: onSelect)
    }

    func makeCheckIn(onSubmitted: @escaping (CheckInResult) -> Void) -> CheckInViewModel {
        CheckInViewModel(submitCheckIn: SubmitCheckIn(checkIns: checkIns), onSubmitted: onSubmitted)
    }

    func makeScore(score: Int, familyNotified: Bool, onAddFamily: @escaping () -> Void,
                   onDone: @escaping () -> Void) -> ScoreViewModel {
        ScoreViewModel(score: score, familyNotified: familyNotified, region: region, onAddFamily: onAddFamily, onDone: onDone)
    }

    func makeMyFamily(onInvite: @escaping () -> Void) -> MyFamilyViewModel {
        MyFamilyViewModel(getFamily: GetFamily(family: family), removeFamilyMember: RemoveFamilyMember(family: family),
                          timeZone: timeZone, onInvite: onInvite)
    }

    func makeInvite() -> InviteViewModel {
        InviteViewModel(createInvite: CreateInvite(family: family), time: time, timeZone: timeZone)
    }

    func makeLovedOnes(onAdd: @escaping () -> Void, onSelect: @escaping (String) -> Void) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(lovedOnes: lovedOnes), time: time, timeZone: timeZone,
                           onAdd: onAdd, onSelect: onSelect)
    }

    func makeAddLovedOne(onFollowed: @escaping (String) -> Void) -> AddLovedOneViewModel {
        AddLovedOneViewModel(follow: FollowLovedOne(lovedOnes: lovedOnes), onFollowed: onFollowed)
    }

    func makeStatus(personId: String, onTimeline: @escaping (String) -> Void,
                    onUnlinked: @escaping () -> Void) -> StatusViewModel {
        StatusViewModel(personId: personId, getStatus: GetLovedOneStatus(lovedOnes: lovedOnes),
                        setMissedAfter: SetMissedAfter(lovedOnes: lovedOnes), stopFollowing: StopFollowing(lovedOnes: lovedOnes),
                        time: time, timeZone: timeZone, onTimeline: onTimeline, onUnlinked: onUnlinked)
    }

    func makeTimeline(personId: String, onUnlinked: @escaping () -> Void) -> TimelineViewModel {
        TimelineViewModel(personId: personId, getTimeline: GetTimeline(lovedOnes: lovedOnes),
                          time: time, timeZone: timeZone, onUnlinked: onUnlinked)
    }
}
