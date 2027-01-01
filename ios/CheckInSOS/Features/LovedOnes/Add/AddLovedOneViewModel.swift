import Domain
import Foundation
import Observation

/// Starts following whoever made the code. The code is kept after an error.
@MainActor @Observable
final class AddLovedOneViewModel {
    var code = ""
    private(set) var isSending = false
    /// What is wrong with the code.
    private(set) var codeError: String?
    private(set) var errorMessage: String?

    var canSubmit: Bool { !isSending && !code.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }

    private let follow: FollowLovedOne
    private let onFollowed: (String) -> Void

    init(follow: FollowLovedOne, onFollowed: @escaping (String) -> Void) {
        self.follow = follow
        self.onFollowed = onFollowed
    }

    func submit() async {
        guard canSubmit else { return }
        isSending = true
        codeError = nil
        errorMessage = nil
        defer { isSending = false }
        do {
            onFollowed(try await follow(code: code))
        } catch {
            codeError = DisplayText.codeError(error)
            if codeError == nil { errorMessage = DisplayText.error(error) }
        }
    }
}
