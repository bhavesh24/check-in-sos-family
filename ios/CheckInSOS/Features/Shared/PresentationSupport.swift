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
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_GB_POSIX")
        formatter.timeZone = timeZone
        formatter.dateFormat = "HH:mm"
        let time = formatter.string(from: date)
        if calendar.isDate(date, inSameDayAs: now) { return "Today, \(time)" }
        if let yesterday = calendar.date(byAdding: .day, value: -1, to: now),
           calendar.isDate(date, inSameDayAs: yesterday) { return "Yesterday, \(time)" }
        formatter.dateFormat = "d MMM, HH:mm"
        return formatter.string(from: date)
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
