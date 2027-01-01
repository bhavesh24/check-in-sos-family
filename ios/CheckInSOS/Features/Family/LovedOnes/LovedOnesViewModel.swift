import Domain
import Foundation
import Observation

@MainActor @Observable
final class LovedOnesViewModel {
    private(set) var lovedOnes: [LovedOne] = []
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var errorMessage: String?

    private let getLovedOnes: GetLovedOnes
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onSelect: (String) -> Void

    init(getLovedOnes: GetLovedOnes, time: any TimeProvider, timeZone: TimeZone, onSelect: @escaping (String) -> Void) {
        self.getLovedOnes = getLovedOnes
        self.time = time
        self.timeZone = timeZone
        self.onSelect = onSelect
    }

    func load() async {
        isLoading = lovedOnes.isEmpty || errorMessage != nil
        errorMessage = nil
        defer { isLoading = false }
        do {
            lovedOnes = try await getLovedOnes()
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }

    /// "Last check-in Today, 08:00" / "No check-in yet".
    func subtitle(for person: LovedOne) -> String {
        DisplayText.lastCheckIn(person.lastCheckIn?.date, now: time.now(), timeZone: timeZone)
    }

    func select(_ person: LovedOne) { onSelect(person.id) }
}
