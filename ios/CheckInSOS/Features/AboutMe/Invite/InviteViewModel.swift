import Domain
import Foundation
import Observation

/// A code for one family member. The first is made when the screen opens, and coming back keeps it.
@MainActor @Observable
final class InviteViewModel {
    private var invite: Invite?
    private var isMaking = false
    private(set) var errorMessage: String? {
        didSet { if errorMessage != nil { errorCount += 1 } }
    }
    /// Goes up with every failure, so the same message twice still scrolls into view.
    private(set) var errorCount = 0

    var code: String? { invite?.code }
    /// Only while there is no code to show yet.
    var isLoading: Bool { isMaking && invite == nil }
    /// "Share code" and "Make another code".
    var canUseButtons: Bool { invite != nil && !isMaking }
    /// "Try again" is for the first code. After that, "Make another code" does the same.
    var canRetry: Bool { errorMessage != nil && invite == nil }

    /// "Works once, until 22 Jan, 09:00".
    var expiresText: String {
        guard let invite else { return "" }
        return "Works once, until \(DisplayText.checkIn(invite.expiresAt, now: time.now(), timeZone: timeZone))"
    }
    var shareText: String { "Follow me on Check-in Family with this code: \(code ?? "")" }

    private let createInvite: CreateInvite
    private let time: any TimeProvider
    private let timeZone: TimeZone

    init(createInvite: CreateInvite, time: any TimeProvider, timeZone: TimeZone) {
        self.createInvite = createInvite
        self.time = time
        self.timeZone = timeZone
    }

    func load() async {
        if invite == nil { await makeAnother() }
    }

    func makeAnother() async {
        guard !isMaking else { return }
        isMaking = true
        errorMessage = nil
        defer { isMaking = false }
        do {
            invite = try await createInvite()
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }
}
