import SwiftUI
import UIKit

/// Put behind a list inside a `ScrollView`. When items are added above `firstID`, what is on screen stays exactly
/// where it is: the scroll position is kept as a distance from the end. SwiftUI can only do this from iOS 18.
struct StaysInPlace: UIViewRepresentable {
    let firstID: String?

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context _: Context) -> UIView {
        let view = UIView()
        view.isUserInteractionEnabled = false
        return view
    }

    /// Runs before the new items are laid out.
    func updateUIView(_ view: UIView, context: Context) {
        let coordinator = context.coordinator
        if let old = coordinator.firstID, old != firstID, let scrollView = view.enclosingScrollView {
            coordinator.keepPosition(of: scrollView)
        }
        coordinator.firstID = firstID
    }

    @MainActor
    final class Coordinator {
        var firstID: String?
        private var observation: NSKeyValueObservation?

        func keepPosition(of scrollView: UIScrollView) {
            let fromEnd = scrollView.contentSize.height - scrollView.contentOffset.y
            observation = scrollView.observe(\.contentSize) { [weak self] scrollView, _ in
                MainActor.assumeIsolated {
                    scrollView.contentOffset.y = scrollView.contentSize.height - fromEnd
                    self?.observation = nil
                }
            }
        }
    }
}

private extension UIView {
    var enclosingScrollView: UIScrollView? {
        sequence(first: self, next: \.superview).lazy.compactMap { $0 as? UIScrollView }.first
    }
}
