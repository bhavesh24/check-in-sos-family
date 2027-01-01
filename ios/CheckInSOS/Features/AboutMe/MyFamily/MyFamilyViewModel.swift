import Domain
import Foundation
import Observation

/// Who is told if the user may need help. Reloads on every appearance.
@MainActor @Observable
final class MyFamilyViewModel {
    private(set) var family: [FamilyMember] = []
    private(set) var isLoaded = false
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var isRemoving = false
    private(set) var errorMessage: String? {
        didSet { if errorMessage != nil { errorCount += 1 } }
    }
    /// Goes up with every failure, so the same message twice still scrolls into view.
    private(set) var errorCount = 0
    /// "Try again" reloads the list, so it isn't offered when removing someone failed.
    private(set) var canRetry = false
    /// Shows the "Remove …?" question.
    var isConfirmingRemove = false
    private var memberToRemove: FamilyMember?

    let emptyText = "You haven't added any family yet."
    let removeMessage = "They won't see your scores or be told if you need help."
    var removeTitle: String { "Remove \(memberToRemove?.name ?? "")?" }
    var isEmpty: Bool { isLoaded && family.isEmpty }

    private let getFamily: GetFamily
    private let removeFamilyMember: RemoveFamilyMember
    private let timeZone: TimeZone
    private let onInvite: () -> Void

    init(getFamily: GetFamily, removeFamilyMember: RemoveFamilyMember, timeZone: TimeZone, onInvite: @escaping () -> Void) {
        self.getFamily = getFamily
        self.removeFamilyMember = removeFamilyMember
        self.timeZone = timeZone
        self.onInvite = onInvite
    }

    func load() async {
        isLoading = !isLoaded || canRetry
        errorMessage = nil
        canRetry = false
        defer { isLoading = false }
        do {
            family = try await getFamily()
            isLoaded = true
        } catch {
            errorMessage = DisplayText.error(error)
            canRetry = true
        }
    }

    /// "Since 1 Jan 2026".
    func sinceText(for member: FamilyMember) -> String { "Since \(DisplayText.day(member.since, timeZone: timeZone))" }

    func askToRemove(_ member: FamilyMember) {
        guard !isRemoving else { return }
        memberToRemove = member
        isConfirmingRemove = true
    }

    func confirmRemove() async {
        guard let member = memberToRemove, !isRemoving else { return }
        isConfirmingRemove = false
        isRemoving = true
        errorMessage = nil
        canRetry = false
        defer { isRemoving = false }
        do {
            try await removeFamilyMember(linkId: member.id)
            family.removeAll { $0.id == member.id }
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }

    func invite() {
        if !isRemoving { onInvite() }
    }
}
