# UI tests

[Maestro](https://docs.maestro.dev) flows in `.maestro/` drive the installed app like a reader would.

| Flow | Checks |
| --- | --- |
| `guide.yaml` | The guide opens on the first start only |
| `finish_current_book.yaml` | Add a current book, run a session, finish it, find it in Library |
| `to_read_shelf.yaml` | Add a future book, start it from the shelf, move it back, delete it |
| `library.yaml` | Add a finished book, search, restart the app, delete it |
| `book_form_validation.yaml` | An empty form asks for the title and author |
| `appearance.yaml` | The dark theme is kept after a restart |

## Run

**Every flow erases the app's data on the device.** Use an emulator, not a phone with your own books.

1. Install Java 17 or newer and [Maestro](https://docs.maestro.dev/getting-started/installing-maestro).
2. Start an emulator set to English.
3. Install the app: `./gradlew :app:installDebug`
4. Run all flows: `maestro test .maestro`, or one: `maestro test .maestro/library.yaml`

To run them without a device, open **Actions → Maestro → Run workflow** on GitHub and choose the
branch. The report is kept for 7 days.

## Write

- Flows find elements by their English text or content description. When you change one in
  `strings.xml`, update the flows that use it.
- A text is a regular expression that has to match the whole element text.
- Put shared steps in `.maestro/subflows/`. They don't run on their own.
- Check the syntax without a device: `maestro check-syntax .maestro/*.yaml .maestro/subflows/*.yaml`

Google sign-in, sync and scanning a barcode or cover are not covered. Check them by hand.
