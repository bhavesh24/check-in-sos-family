import Domain
import Foundation

/// Step counts for the multi-step flows (docs/screens.md).
enum FlowSteps {
    static let checkIn = 2
}

/// Copy shared by several screens (docs/screens.md).
enum DisplayText {
    static let genericError = "Something went wrong. Please try again."
    static let offlineError = "Can't connect. Check your internet and try again."

    /// What `error.message` says about a failed request.
    static func error(_ error: any Error) -> String {
        error as? DomainError == .offline ? offlineError : genericError
    }

    /// What `redeem.error` says when a code is refused, or nil if something else went wrong.
    static func codeError(_ error: any Error) -> String? {
        switch error as? DomainError {
        case .inviteNotFound: "That code doesn't work. Ask for a new one."
        case .ownInvite: "That's your own code. Give it to a family member."
        case .tooManyTries: "Too many tries. Please wait 15 minutes."
        default: nil
        }
    }

    /// "Score 76" / "No score yet" — list row subtitles.
    static func score(_ score: Int?) -> String {
        score.map { "Score \($0)" } ?? "No score yet"
    }

    /// "Last check-in Today, 08:00" / "No check-in yet".
    static func lastCheckIn(_ date: Date?, now: Date, timeZone: TimeZone) -> String {
        date.map { "Last check-in \(checkIn($0, now: now, timeZone: timeZone))" } ?? "No check-in yet"
    }

    /// "Today, 08:00", "Yesterday, 08:00", otherwise "13 Jan, 08:00".
    static func checkIn(_ date: Date, now: Date, timeZone: TimeZone) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = timeZone
        let time = formatter("HH:mm", timeZone).string(from: date)
        if calendar.isDate(date, inSameDayAs: now) { return "Today, \(time)" }
        if let yesterday = calendar.date(byAdding: .day, value: -1, to: now),
           calendar.isDate(date, inSameDayAs: yesterday) { return "Yesterday, \(time)" }
        return formatter("d MMM, HH:mm", timeZone).string(from: date)
    }

    /// "1 Jan 2026".
    static func day(_ date: Date, timeZone: TimeZone) -> String {
        formatter("d MMM yyyy", timeZone).string(from: date)
    }

    private static func formatter(_ format: String, _ timeZone: TimeZone) -> DateFormatter {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_GB_POSIX")
        formatter.timeZone = timeZone
        formatter.dateFormat = format
        return formatter
    }

    /// "Margaret Wilson" → "MW"; a single name gives one letter.
    static func initials(_ name: String) -> String {
        let parts = name.split(separator: " ")
        return [parts.first, parts.count > 1 ? parts.last : nil]
            .compactMap { $0?.first.map(String.init) }
            .joined()
            .uppercased()
    }
}
