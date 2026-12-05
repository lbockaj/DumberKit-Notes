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
- Notes open for reading (the arrows scroll the text), OK starts typing at the end; holding Back (the top bar says so)
  or Menu → Done stops typing and saves
- A bar at the bottom while typing (↓ on the last line): save, bullets, numbering (lists go on with each new line), date
  and time, undo and the note's actions like holding OK in the list; the top bar names the selected button
- Checklists for the keys: OK checks an item, holding OK renames, moves or deletes it, a "+ Add items" row adds items
  one after another
- Search inside a note that works while reading (scrolls to the match, OK in the field goes to the next one)
- Settings and dialogs for the keys, *Allow touch input* (off by default), own About page with the keypad shortcuts
- Locking with a PIN typed on the keypad into one line (digits, Delete, OK), no number pad on the screen
- Launcher icon in the DumberKit style (a notepad), yellow by default

### Changed
- Touch is ignored inside the app unless allowed in the settings
- The Menu key lists the open note's actions, no buttons in the top bar; compact top bars without back arrows
- No tabs or swiping between notes, no floating button in checklists
- Compact rows like DumberKit Contacts and Messages: the note's title at the font size of the settings, one dimmed line
  of its text, a small dimmed icon telling text notes and checklists apart, all rows equally tall (also notes with
  only a title and locked ones), lower checklist rows, a smaller "+" row
- Opens straight on the notes (no splash screen, no app icon over the whole screen on Android 12+); the start-up
  options (note picker, keyboard, cursor position) are gone, a note always opens from the list for reading
- The first starts after installing or updating are as fast as the later ones (baseline profile)
- No "General note" made at the first start, and every note can be renamed and deleted, also the last one (the list
  is then empty, with only "+ New note"); an empty "General note" from before is removed

### Fixed
- A note locked and then edited lost its lock when the text was saved (Fossify)
- Deleting a note linked to a file together with its file deleted the file of the note shown next instead (Fossify)

### Removed
- The home screen widget (not much use on keypad phones)
- Pattern locks for new passwords (can't be drawn with keys), a note locked with a pattern before still opens with it
- Fossify's About, FAQ, donation and contributor screens, "What's new" and the "Open note" dialog (the list replaces
  it), translations with less than ~10 % of the texts
