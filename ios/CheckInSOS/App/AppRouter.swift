import Domain
import Observation
import SwiftUI

/// Every pushed screen. Home is the NavigationStack root.
enum Route: Hashable {
    // Older adult
    case assessment
    case score(score: Int, familyNotified: Bool)
    // Family
    case lovedOnes
    case status(olderAdultId: String)
    case timeline(olderAdultId: String)
}

extension Route {
    /// The Home card this screen's flow started from; the screen is themed in its colour.
    var role: Role {
        switch self {
        case .assessment, .score: .olderAdult
        case .lovedOnes, .status, .timeline: .family
        }
    }
}

/// Owns the navigation path. ViewModels never see it: they report outcomes through closures that
/// `RootView` maps onto these methods.
@MainActor @Observable
final class AppRouter {
    var path: [Route] = []

    func push(_ route: Route) { path.append(route) }
    func popToRoot() { path.removeAll() }

    static func route(for role: Role) -> Route {
        switch role {
        case .olderAdult: .assessment
        case .family: .lovedOnes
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
        .tint(RoleTheme.forRole(.olderAdult).primary)
    }

    private func destination(_ route: Route) -> some View {
        screen(route).roleTheme(route.role)
    }

    @ViewBuilder
    private func screen(_ route: Route) -> some View {
        let router = router
        switch route {
        case .assessment:
            AssessmentView(viewModel: container.makeAssessment(
                onSubmitted: { router.push(.score(score: $0.score, familyNotified: $0.familyNotified)) }))
        case let .score(score, familyNotified):
            ScoreView(viewModel: container.makeScore(score: score, familyNotified: familyNotified,
                                                     onDone: router.popToRoot))

        case .lovedOnes:
            LovedOnesView(viewModel: container.makeLovedOnes { router.push(.status(olderAdultId: $0)) })
        case let .status(id):
            StatusView(viewModel: container.makeStatus(
                olderAdultId: id,
                onTimeline: { router.push(.timeline(olderAdultId: $0)) }))
        case let .timeline(id):
            TimelineView(viewModel: container.makeTimeline(olderAdultId: id))
        }
    }
}
