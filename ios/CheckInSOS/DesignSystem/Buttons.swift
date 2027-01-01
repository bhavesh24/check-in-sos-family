import SwiftUI

/// Full-width filled button in the flow's colour, at least 56 pt high.
struct PrimaryButtonStyle: ButtonStyle {
    @Environment(\.flowTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .multilineTextAlignment(.center)
            .padding(.horizontal, Theme.spacing)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: Theme.primaryButtonHeight)
            .foregroundStyle(isEnabled ? theme.onPrimary : Theme.disabledText)
            .background(isEnabled ? theme.primary : Theme.disabledBackground,
                        in: RoundedRectangle(cornerRadius: Theme.cornerRadius))
            .opacity(configuration.isPressed ? 0.85 : 1)
            .contentShape(RoundedRectangle(cornerRadius: Theme.cornerRadius))
            .sensoryFeedback(.impact(weight: .light), trigger: configuration.isPressed) { _, pressed in pressed }
    }
}

/// Full-width outlined button for the secondary choice.
struct SecondaryButtonStyle: ButtonStyle {
    @Environment(\.flowTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .multilineTextAlignment(.center)
            .padding(.horizontal, Theme.spacing)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: Theme.primaryButtonHeight)
            .foregroundStyle(isEnabled ? theme.primary : Theme.disabledText)
            .background(isEnabled ? theme.surfaceTint : Theme.disabledBackground,
                        in: RoundedRectangle(cornerRadius: Theme.cornerRadius))
            .overlay(RoundedRectangle(cornerRadius: Theme.cornerRadius)
                .stroke(isEnabled ? theme.primary : Theme.disabledText, lineWidth: 2))
            .opacity(configuration.isPressed ? 0.85 : 1)
            .contentShape(RoundedRectangle(cornerRadius: Theme.cornerRadius))
            .sensoryFeedback(.impact(weight: .light), trigger: configuration.isPressed) { _, pressed in pressed }
    }
}

extension ButtonStyle where Self == PrimaryButtonStyle {
    static var primary: PrimaryButtonStyle { PrimaryButtonStyle() }
}

extension ButtonStyle where Self == SecondaryButtonStyle {
    static var secondary: SecondaryButtonStyle { SecondaryButtonStyle() }
}
