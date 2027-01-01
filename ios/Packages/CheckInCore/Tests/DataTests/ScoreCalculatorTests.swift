import Domain
import Testing
@testable import Data

@Suite struct ScoreCalculatorTests {
    @Test func reproducesPrototypeExamples() {
        #expect(ScoreCalculator.score(CheckInAnswers(physical: .good, mood: .pleasant)) == 76)
        #expect(ScoreCalculator.score(CheckInAnswers(physical: .ill, mood: .anxious)) == 38)
    }

    @Test func scoresStayWithinZeroToHundred() {
        for p in PhysicalWellbeing.allCases {
            for m in Mood.allCases {
                #expect((0...100).contains(ScoreCalculator.score(CheckInAnswers(physical: p, mood: m))))
            }
        }
        #expect(ScoreCalculator.score(CheckInAnswers(physical: .fine, mood: .happy)) == 100)
        #expect(ScoreCalculator.score(CheckInAnswers(physical: .verySick, mood: .depressed)) == 10)
    }
}
