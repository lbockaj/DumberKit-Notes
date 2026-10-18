# Changelog

## [0.1.0] - unreleased
Based on Fossify Notes 1.7.0.

### Added
- Start screen with a list of all notes: title and the beginning of the text (a checklist: done / all and the items
  still to do), a lock on locked notes, top bar with jump to letter (Ab, `*`), search through titles and text and
  menu, a "+ New note" row first, the first note selected at start, holding OK shows the note's actions, Back jumps to
  the first note
- Quick new notes: "+ New note" → text note or checklist, opens ready for typing, named after its first line (or first
  item) until renamed by hand; a new note left empty is deleted
- Notes open for reading (the arrows scroll the text), OK starts typing at the end, ↓ at the end or Menu → Done stops
- Checklists for the keys: OK checks an item, holding OK renames, moves or deletes it, a "+ Add items" row adds items
  one after another
- Search inside a note that works while reading (scrolls to the match, OK in the field goes to the next one)
- Settings and dialogs for the keys, *Allow touch input* (off by default), own About page with the keypad shortcuts
- Launcher icon in the DumberKit style (a notepad), amber by default

### Changed
- Touch is ignored inside the app unless allowed in the settings
- The Menu key lists the open note's actions, no buttons in the top bar; compact top bars without back arrows
- No tabs or swiping between notes, no floating button in checklists
- Opens straight on the notes (no splash screen); the start-up options (note picker, keyboard, cursor position) are
  gone, a note always opens from the list for reading

### Removed
- The home screen widget (not much use on keypad phones)
- Fossify's About, FAQ, donation and contributor screens and translations with less than ~10 % of the texts
