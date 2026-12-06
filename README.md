# DumberKit: Notes
<img alt="Logo" src="graphics/icon.png" width="120" />

[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-ffdd00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=black)](https://ko-fi.com/lbockaj)

A notes app made for **keypad phones** – the Qin F21, Dumber Mini, Doov R77 Pro and other small Android phones with a
D-pad and a T9 keypad. Text notes and checklists work with the keys alone: the start screen lists all notes, a note
opens for reading and OK starts typing, holding OK shows the actions and the Menu key holds everything that used to be
a button in the top bar. There are no floating buttons, and the layout fits a 480×640 screen.

It's built on [Fossify Notes](https://github.com/FossifyOrg/Notes) and works like the other DumberKit apps
([Contacts](https://github.com/lbockaj/DumberKit-Contacts), [Phone](https://github.com/lbockaj/DumberKit-Phone)).
Touch is switched off inside the app, so nothing gets pressed by accident in your pocket.

<div align="center">
<img alt="Notes" src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="19%">
<img alt="New note" src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="19%">
<img alt="A text note" src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="19%">
<img alt="Note menu" src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="19%">
<img alt="Note actions" src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="19%">
</div>

## Using it with the keys

### Notes

The app opens on the list of all notes, sorted by title, with the first one selected. Each note shows the beginning of
its text (a checklist: how many items are done and the ones still to do), locked notes only a lock. The first row,
above the notes, is **+ New note**.

| Key | What it does |
| --- | --- |
| **↑ / ↓** | Move in the list; above the first note: *New note*, then the top bar (jump to letter, search, menu) |
| **OK** | Open the note; on *New note*: pick *Text note* or *Checklist* and start typing |
| **Hold OK** | Actions: rename, share, home screen shortcut, lock / unlock, export as a file, print, delete |
| **\*** or the **Ab** button | Jump to a letter (A–Z grid, the keys 2–9 jump like on the keypad) |
| **Menu** | New note, open a file, settings, about |
| **Back** | Jump to the first note; Back again leaves the app |

Search looks through the titles and the text of the notes (not of locked ones); **OK** in the search field moves to
the results.

A new note doesn't ask for a title: it's named after its first line (a checklist after its first item) when you leave
it, until you rename it yourself. A new note left empty is deleted.

### A text note

A note opens for reading: the phone's keyboard stays off and the arrows scroll the text. The top bar shows its title.

| Key | What it does |
| --- | --- |
| **↑ / ↓** | Scroll the text; while typing: move the cursor |
| **OK** | Start typing at the end of the text; while typing: a new line |
| **Hold Back** while typing | Stop typing, the note is saved (the top bar shows this while typing) |
| **↓** on the last line while typing | The bar at the bottom: save, bullets, numbering, date and time, undo and the note's actions (⋮); **← / →** move in it, the top bar names the button, **↑** goes back to the text |
| **Menu** | *Done* (while typing), search in the note, undo / redo, rename, share, lock, export, print, delete… |
| **Back** | Back to the notes – the note is saved automatically |

Typing works with the phone's own keyboard, e.g. [Traditional T9](https://github.com/sspanak/tt9); while typing, Back
deletes the last letter like the keyboard does. **Search** in the note highlights the matches and scrolls to them,
**OK** in its field jumps to the next one.

Bullets ("• ") and numbers ("1. ") are plain text at the start of a line: **OK** at the end of such a line starts the
next one with the next bullet or number, **OK** on a line with only a bullet or number ends the list. A note named after
its first line leaves the bullet or number out of the name.

### A checklist

| Key | What it does |
| --- | --- |
| **↑ / ↓** | Move through the items |
| **OK** | Check or uncheck the item; on *+ Add items*: add items |
| **Hold OK** | Rename the item, move it to the top or the bottom, delete it |
| **Menu** | Delete checked items, uncheck all, sort, rename, share, lock… |
| **Back** | Back to the notes |

In *Add items* **OK** adds the typed item and leaves the field open for the next one; **OK** on an empty field closes it.
Checked items move to a collapsed *checked items* row at the end (can be turned off in the settings).

<div align="center">
<img alt="A checklist" src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="19%">
<img alt="Item actions" src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="19%">
<img alt="Search" src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="19%">
<img alt="Jump to letter" src="fastlane/metadata/android/en-US/images/phoneScreenshots/9.png" width="19%">
<img alt="About" src="fastlane/metadata/android/en-US/images/phoneScreenshots/10.png" width="19%">
</div>

### Settings

Every option is a row you can reach with the arrows, the lists open as dialogs with the current choice selected.

- **Allow touch input** – off by default.
- The usual Fossify options: font size, text alignment, word count, clickable links, monospaced font, line wrap,
  incognito keyboard, autosave, password protection, automatic backups, exporting and importing notes.
- **Passwords** – locked notes and the password protection use a PIN typed on the keypad into one line (Delete removes
  the last digit, OK confirms), no number pad on the screen and no pattern.
- **Colors** – *System* (follows Android), light, dark and other themes; the app icon is yellow by default and any other
  color can be picked.
- **About** – the version and the keys of every screen.
- **Language** – on Android 13 and newer the app's own language can be picked; it comes in over 50 languages from
  Fossify's translations, the keypad texts are in English and Slovak.

## Install

1. Download `dumberkit-notes.apk` from the [latest release](../../releases/latest).
2. Open it on the phone and allow installing apps from that source when Android asks.
3. Start **Notes** with the yellow icon.

Requires Android 8.0 or newer.

## Build

```bash
./gradlew assembleFossRelease
```

The release build is signed with the key from `keystore.properties` (see `keystore.properties_sample`), the APK ends
up in `app/build/outputs/apk/foss/release/`.

## License

DumberKit: Notes is free software under the [GNU General Public License v3.0](LICENSE).

## Credits

The core of the app is [Fossify Notes](https://github.com/FossifyOrg/Notes) and its
[Commons](https://github.com/FossifyOrg/Commons) library (GPL-3.0) – the note database, checklists, locking, export,
backups, themes and translations come from there. DumberKit: Notes is a modified version, reworked in 2026
for keypad navigation and small screens. Thanks to the Fossify team and its translators.
