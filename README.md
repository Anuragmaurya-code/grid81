# Grid81

Track **one goal, eight focus areas and up to 64 tasks** from your Android home screen. Grid81 turns a 9×9 Mandalart board into a resizable widget. Select a task and tap **−** or **+** to update its count without opening the app.

[**Download Grid81 v1.2.0 for Android**](https://github.com/Anuragmaurya-code/grid81/releases/download/v1.2.0/Grid81-1.2.0.apk) · [Release notes](https://github.com/Anuragmaurya-code/grid81/releases/tag/v1.2.0) · [SHA-256](https://github.com/Anuragmaurya-code/grid81/releases/download/v1.2.0/SHA256SUMS) · [Build from source](#build-and-test)

Android 8.0+ · Works offline · No account or requested permissions · [MIT licence](LICENSE)

<p align="center">
  <img src="docs/screenshots/widget.jpg" width="36%" alt="Grid81 home screen widget showing a backend study plan at 51% overall progress with eight colour-coded focus areas">
  &nbsp;
  <img src="docs/screenshots/task.jpg" width="51%" alt="Task editor for Maps under Java, with a target of 10, progress bar and percentage enabled, and a choice of nine colours">
</p>

*Screenshots from the built-in backend engineering demo on a POCO X7 Pro. The widget shows the whole plan. The editor controls how each task appears.*

## Moving from v1.1.1

**Keep the old app installed until you have checked your new board.** The previous signing key is unavailable. Grid81 1.2 uses a new Android ID (`dev.nine.grid81`) and installs alongside the old app. It cannot read v1.1.1 storage. Use the old board as a reference and enter your tasks in the [CSV template](docs/Grid81-template.csv) or the new app. Add the **Grid81 1.2** widget separately.

## Import and export

Open **Files** on your personal board or the demo. Files apply to that board only.

- **Save JSON backup** preserves all 73 unique cells, targets, counts, colours and display toggles. Widget placement and transparency are device settings.
- **Export editable CSV** creates a UTF-8 spreadsheet file. Use the exported header and save as comma-separated UTF-8. Sorting rows is fine.
- **Import JSON or CSV** opens a preview. Expand **Show cell details** to check incoming changes. **Fill empty cells** skips named positions, matching by area and slot rather than task name. It never moves a conflicting task to a different cell.
- **Replace entire board** requires a second confirmation. It overwrites existing values and clears cells omitted from the file. Use this option to restore a backup exactly.
- **Restore pre-import board** lets you review and restore the last local snapshot. Each import replaces that recovery copy. Keep a JSON backup before major edits.

### CSV layout

Use `0,0` for the goal. Areas 1–8 run left to right, top to bottom, skipping the centre. Within each area, slot 0 names the area and slots 1–8 identify tasks in the same order. Keep current and target at 0 and 1 for goal and area rows. Example partial import:

```csv
area,slot,name,current,target,colour,bar,percent,counts
0,0,Backend,0,1,gold,1,1,0
1,0,Java,0,1,blue,1,1,0
1,1,Maps,3,10,blue,1,1,1
```

Use 0 or 1 for the three visibility toggles. Colours are mint, blue, peach, lime, gold, purple, sky, pink and orange. Use single-line names up to 40 characters and whole numbers up to 999999999. The target must be positive and at least the current count. Files are limited to 256 KiB. JSON backups and CSV exports are plain text, so choose a private location.

## Try the widget

1. Install the signed APK and open **Grid81 1.2**. Tap **Try demo** to explore a populated board. Demo edits are saved separately. Tap **My board** to switch back.
2. Long-press an empty spot on your home screen, choose **Widgets → Grid81 1.2** and drag the widget onto a page. Resize it to fill the available space.
3. Select a task such as **Arrays**. Use **−** or **+** below the grid to change the count, or tap **Edit** to set a new target.
4. In the app, tap **Widget** to adjust background transparency. All widget instances show the currently active board.

## Updates and notifications

Find signed APKs and version notes on the [Releases page](https://github.com/Anuragmaurya-code/grid81/releases). To receive release notifications, sign in to GitHub and select **Watch → Custom → Releases → Apply** at the top of this repository.

To verify v1.2.0, save the APK and `SHA256SUMS` in the same directory and run `sha256sum -c SHA256SUMS` there. See the migration note above if you use v1.1.1.

## Set up your own board

Start with the gold centre cell. Name the eight surrounding focus areas. Each area also appears at the centre of its own outer block, with room for eight tasks. The two copies stay in sync.

- **One-off task** — Set a target of 1 to use a checkbox.
- **Repeated task** — Set a larger target, such as 10 practice problems. Each completed problem adds 10 percentage points to that task.
- **Display** — Choose a colour and independently show or hide the progress bar, percentage and current count. Short labels work best on small screens.

**Your data stays on the device.** Clearing app storage or uninstalling removes both boards. Export a backup before uninstalling. There is no automatic cloud sync.

## How progress works

Grid81 averages the progress of named tasks within each area, then averages the areas with at least one named task. Empty cells have no effect. Each active area carries equal weight, even if one has more tasks than another.

For example, two tasks at 3/4 and 1/4 put their area at **50%**. If the only other active area is complete, the overall goal is **75%**.

## Build and test

Use JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Open the project in Android Studio or set `ANDROID_HOME` and run these commands from the repository root.

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `gradlew.bat`. The debug build uses a separate application ID and data store. No release key is required.

## How the app fits together

| Java class | Responsibility |
| --- | --- |
| [Model](app/src/main/java/dev/nine/board/Model.java) | Maps 81 positions to 73 unique entries and calculates progress. |
| [Board](app/src/main/java/dev/nine/board/Board.java) | Draws cells on a Canvas and saves board data in SharedPreferences. |
| [Home](app/src/main/java/dev/nine/board/Home.java) | Handles task editing, board selection and widget settings. |
| [Tile](app/src/main/java/dev/nine/board/Tile.java) | Renders the widget with RemoteViews, 81 tap targets and progress controls. |

## Contribute

[Open an issue](https://github.com/Anuragmaurya-code/grid81/issues) for clipped labels, resizing problems or missed updates after reboot. Include the device, Android version, launcher, steps to reproduce and expected behaviour. Hide personal goals in screenshots.

Planned improvements include accessibility and more layout options. Built with AI assistance. Project source is MIT licensed. The Gradle wrapper retains its upstream Apache 2.0 licence.
