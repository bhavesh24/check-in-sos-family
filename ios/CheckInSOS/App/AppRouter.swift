import Observation
import SwiftUI

/// Every pushed screen. Home is the NavigationStack root.
enum Route: Hashable {
    // About me
    case checkIn
    case score(score: Int, familyNotified: Bool)
    case family
    case invite
    // Loved ones
    case lovedOnes
    case addLovedOne
    case status(personId: String)
    case timeline(personId: String)
}

extension Route {
    /// The flow this screen belongs to; the screen takes its colours.
    var flow: AppFlow {
        switch self {
        case .checkIn, .score, .family, .invite: .aboutMe
        case .lovedOnes, .addLovedOne, .status, .timeline: .lovedOnes
        }
    }
}

/// Owns the navigation path. ViewModels never see it: they report outcomes through closures that
/// `RootView` maps onto these methods.
@MainActor @Observable
final class AppRouter {
    var path: [Route] = []

    func push(_ route: Route) { path.append(route) }
    /// Puts `route` in place of `screen`, so Back skips it. Does nothing if the user has already left `screen`:
    /// its answer came too late to move them.
    func replace(_ screen: Route, with route: Route) {
        if path.last == screen { path[path.count - 1] = route }
    }
    func popToRoot() { path.removeAll() }
    /// From `screen` back to the Loved ones list, if both are still open.
    func popToLovedOnes(from screen: Route) {
        if path.contains(screen), let index = path.lastIndex(of: .lovedOnes) { path.removeSubrange((index + 1)...) }
    }

    static func route(for card: HomeCard) -> Route {
        switch card {
        case .checkIn: .checkIn
        case .family: .family
        case .lovedOnes: .lovedOnes
        }
    }
}

struct RootView: View {
    let container: AppContainer
    @State private var router = AppRouter()

    var body: some View {
        NavigationStack(path: $router.path) {
            HomeView(viewModel: container.makeHome { [router] in router.push(AppRouter.route(for: $0)) })
                .navigationDestination(for: Route.self, destination: destination)
        }
        .tint(FlowTheme.forFlow(.aboutMe).primary)
    }

    private func destination(_ route: Route) -> some View {
        screen(route).flowTheme(route.flow)
    }

    @ViewBuilder
    private func screen(_ route: Route) -> some View {
        let router = router
        switch route {
        case .checkIn:
            CheckInView(viewModel: container.makeCheckIn(
                onSubmitted: { router.replace(.checkIn, with: .score(score: $0.score, familyNotified: $0.familyNotified)) }))
        case let .score(score, familyNotified):
            ScoreView(viewModel: container.makeScore(score: score, familyNotified: familyNotified,
                                                     onAddFamily: { router.push(.family) },
                                                     onDone: router.popToRoot))
        case .family:
            MyFamilyView(viewModel: container.makeMyFamily { router.push(.invite) })
        case .invite:
            InviteView(viewModel: container.makeInvite())

        case .lovedOnes:
            LovedOnesView(viewModel: container.makeLovedOnes(
                onAdd: { router.push(.addLovedOne) },
                onSelect: { router.push(.status(personId: $0)) }))
        case .addLovedOne:
            AddLovedOneView(viewModel: container.makeAddLovedOne(
                onFollowed: { router.replace(.addLovedOne, with: .status(personId: $0)) }))
        case let .status(id):
            StatusView(viewModel: container.makeStatus(
                personId: id,
                onTimeline: { router.push(.timeline(personId: $0)) },
                onUnlinked: { router.popToLovedOnes(from: route) }))
        case let .timeline(id):
            TimelineView(viewModel: container.makeTimeline(personId: id, onUnlinked: { router.popToLovedOnes(from: route) }))
        }
    }
}
