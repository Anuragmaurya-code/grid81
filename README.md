# Grid81

A resizable Android home screen widget that puts one goal, eight focus areas and up to 64 actions on a single Mandalart board. The app appears as **Grid81** in your launcher.

![Example board showing a 10K running goal, its eight focus areas and individual progress bars](docs/board.svg)

**Android 8+** · Java · Offline · No requested permissions · MIT

## Try it
 
[Download the signed 1.1.1 preview APK](https://github.com/Anuragmaurya-code/grid81/raw/main/downloads/Grid81.apk) · [SHA-256](downloads/SHA256SUMS)

1. Install a build and open **Grid81**. Tap the gold centre to name your goal.
2. Name the eight surrounding areas. Each name also appears in the middle of its outer block.
3. Tap a task to set a target. Use 1 for a checkbox, or a larger number for a counter. Choose a colour and toggle the bar, percentage and counts separately.
4. On your launcher, open **Widgets → Grid81**, place the widget and expand it. Tap a cell, then use **− / +** below the grid. Tap **Edit** to change details.

**Try demo** switches the app and all widgets to an editable backend engineering example. Tap **My board** to return. Demo edits are stored separately. Select **Widget** to adjust background transparency. Overall progress appears above the grid.

The board is shared across widget instances. Data lives in app-private preferences. There is no cloud sync or export. Clearing storage or uninstalling erases the board. Use short labels for small screens. The diagram above uses sample data.

## Build and test

Use JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Open this directory in Android Studio or set ANDROID_HOME and run the following from the project root.

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use gradlew.bat. The debug build has its own application ID and data. No release key is required.

## How progress works

Each named task contributes its completed fraction. Each area averages its named tasks. The central goal averages areas containing at least one named task. For example, an area with 3/4 and 1/4 averages 50%. If the only other active area is complete, the board shows 75%. Blank tasks have no effect.

- **Model** maps 81 positions to 73 unique entries. The eight repeated area cells share their underlying state.
- **Board** draws the grid on a Canvas and stores edits in SharedPreferences.
- **Home** edits labels, targets and presentation.
- **Tile** renders a bitmap in RemoteViews with 81 tap targets and separate controls below the board.

## Contribute

This is an early preview. Reports on launcher resizing, label clipping and updates after reboot are especially useful. Include the device, Android version, launcher, reproduction steps and expected behaviour. Redact personal goals from screenshots.

Planned improvements include local export, accessibility and more layout options. Built with AI assistance. Project source is MIT licensed. The Gradle wrapper remains under its upstream Apache 2.0 licence.
