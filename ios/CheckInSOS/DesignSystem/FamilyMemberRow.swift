import SwiftUI

/// A grouped-list row for a family member: avatar, name and how long they have been added, then "Remove".
/// At accessibility text sizes the button moves under the text.
struct FamilyMemberRow: View {
    let id: String
    let name: String
    let since: String
    let canRemove: Bool
    let onRemove: () -> Void
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        AdaptiveStack(vertical: dynamicTypeSize.isAccessibilitySize) {
            HStack(spacing: 12) {
                InitialsAvatar(name: name)
                VStack(alignment: .leading, spacing: 2) {
                    Text(name).font(.headline).foregroundStyle(Theme.text)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(since).font(.subheadline).foregroundStyle(Theme.secondaryText)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier("family.row.\(id)")
            Button(action: onRemove) {
                Text("Remove")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(canRemove ? Theme.statusCritical : Theme.disabledText)
                    .padding(.horizontal, 8)
                    .frame(minWidth: Theme.minTouchTarget, minHeight: Theme.minTouchTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(!canRemove)
            .accessibilityLabel("Remove \(name)")
            .accessibilityIdentifier("family.remove.\(id)")
        }
        .padding(.horizontal, Theme.spacing)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, minHeight: Theme.primaryButtonHeight, alignment: .leading)
    }
}
