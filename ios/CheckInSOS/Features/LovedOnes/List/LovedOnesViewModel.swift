import Domain
import Foundation
import Observation

@MainActor @Observable
final class LovedOnesViewModel {
    private(set) var lovedOnes: [LovedOne] = []
    private(set) var isLoaded = false
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var errorMessage: String? {
        didSet { if errorMessage != nil { errorCount += 1 } }
    }
    /// Goes up with every failure, so the same message twice still scrolls into view.
    private(set) var errorCount = 0

    let emptyText = "You aren't following anyone yet. Ask your loved one for a code."
    var isEmpty: Bool { isLoaded && lovedOnes.isEmpty }

    private let getLovedOnes: GetLovedOnes
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onAdd: () -> Void
    private let onSelect: (String) -> Void

    init(getLovedOnes: GetLovedOnes, time: any TimeProvider, timeZone: TimeZone, onAdd: @escaping () -> Void,
         onSelect: @escaping (String) -> Void) {
        self.getLovedOnes = getLovedOnes
        self.time = time
        self.timeZone = timeZone
        self.onAdd = onAdd
        self.onSelect = onSelect
    }

    func load() async {
        isLoading = !isLoaded || errorMessage != nil
        errorMessage = nil
        defer { isLoading = false }
        do {
            lovedOnes = try await getLovedOnes()
            isLoaded = true
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }

    /// "Last check-in Today, 08:00" / "No check-in yet".
    func subtitle(for person: LovedOne) -> String {
        DisplayText.lastCheckIn(person.lastCheckIn?.date, now: time.now(), timeZone: timeZone)
    }

    func add() { onAdd() }

    func select(_ person: LovedOne) { onSelect(person.id) }
}
