import Domain
import Foundation

/// Seed values shared with Android and docs/screens.md ("Mock data" + "Fixed values for tests").
public enum MockFixtures {
    /// Fixed clock for tests and `-ui-testing`: 2026-01-15T09:00:00Z.
    public static let fixedNow = Date(timeIntervalSince1970: 1_768_467_600)

    struct Person {
        let id: String
        let name: String
        /// One check-in a day, oldest first, the last one today.
        let scores: [Int]
        /// How long before "now" today's check-in was.
        let checkInMinutesBefore: Int
        /// When each missed check-in alert was sent.
        var missedMinutesBefore: [Int] = []
    }

    /// The family who are told about the user: link id, name and how many days ago they were added.
    static let family = [(id: "l-1", name: "Priya Shah", daysAgo: 14)]

    /// New invite codes, in the order they are given out.
    static let inviteCodes = ["7KQ2M-X9D4R", "3FHT8-W6PZN"]

    /// Someone who can be added with this code.
    static let joan = (id: "p-4", name: "Joan Price", code: "ABCDE-12345")

    /// The people the user follows, in the order shown.
    static let lovedOnes = [
        Person(id: "p-1", name: "Margaret Wilson", scores: [72, 70, 74, 68, 73, 78, 76], checkInMinutesBefore: 60),
        Person(id: "p-2", name: "Arthur Patel", scores: [74, 71, 66, 60, 52, 45, 38], checkInMinutesBefore: 180),
        Person(id: "p-3", name: "Edith Clarke", scores: [], checkInMinutesBefore: 0, missedMinutesBefore: [360]),
    ]
}
