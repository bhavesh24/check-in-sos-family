/// Which scores are good. The server works out the scores; the apps only use this to choose colours and copy.
public enum ScoreThreshold {
    /// Scores at or above this are good. Lower ones alert the family.
    public static let good = 70

    public static func isGood(_ score: Int) -> Bool { score >= good }
}
