import SwiftUI

extension Color {
    /// Blue from the design (buttons and links).
    static let brand = Color(red: 0x3B / 255, green: 0x4B / 255, blue: 0xD8 / 255)
    /// Light blue from the design (cards and the editor).
    static let cardBlue = Color(red: 0xD3 / 255, green: 0xE3 / 255, blue: 0xFD / 255)
    static let errorRed = Color(red: 0xB9 / 255, green: 0x1C / 255, blue: 0x1C / 255)
}

/// One note in the grid: title (or "Untitled"), a 3-line preview and "Edited Dec 9". Tapping opens it.
/// When the content is longer than 3 lines, "View more" expands the card to the full text.
struct NoteCard: View {
    let note: Note
    let onOpen: () -> Void

    @State private var expanded = false
    // Heights of the preview as shown and of the full text, to tell whether 3 lines cut it off.
    @State private var shownHeight: CGFloat = 0
    @State private var fullHeight: CGFloat = 0
    private var isCutOff: Bool { fullHeight > shownHeight + 1 }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(note.title.trimmingCharacters(in: .whitespaces).isEmpty ? "Untitled" : note.title)
                .font(.headline)
                .foregroundStyle(Color(red: 0x11 / 255, green: 0x18 / 255, blue: 0x27 / 255))

            if !note.content.isEmpty {
                Text(note.content)
                    .lineLimit(expanded ? nil : 3) // ends the 3rd line with "…"
                    .foregroundStyle(Color(red: 0x37 / 255, green: 0x41 / 255, blue: 0x51 / 255))
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { shownHeight = $0 }
                    // An invisible copy at its full height, to measure how tall the whole text is.
                    .background(alignment: .top) {
                        Text(note.content)
                            .fixedSize(horizontal: false, vertical: true)
                            .hidden()
                            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { fullHeight = $0 }
                    }
                    .padding(.top, 6)

                // A Button of its own, so it expands the card instead of opening the editor.
                if isCutOff || expanded {
                    Button { expanded.toggle() } label: {
                        Text(expanded ? "View less" : "View more")
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(Color.brand)
                            // A bigger tap area than the small text, so a tap doesn't miss and open the note.
                            .padding(.vertical, 8)
                            .padding(.trailing, 24)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }

            Text(editedLabel(note.updatedAt))
                .font(.footnote)
                .foregroundStyle(.gray)
                .padding(.top, 12)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.cardBlue, in: RoundedRectangle(cornerRadius: 16))
        .contentShape(RoundedRectangle(cornerRadius: 16))
        .onTapGesture(perform: onOpen)
    }
}

/// "Edited Dec 9" from the API's ISO date (e.g. 2026-12-09T23:18:39.123Z), in the phone's time zone.
func editedLabel(_ updatedAt: String) -> String {
    let parser = ISO8601DateFormatter()
    parser.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    guard let date = parser.date(from: updatedAt) else { return "" }
    return "Edited \(date.formatted(.dateTime.month(.abbreviated).day()))"
}
