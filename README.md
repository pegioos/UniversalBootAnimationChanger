# UniversalBootAnimationChanger

Change the Android boot animation on a rooted phone, without touching the system partition.
Create an animation from an MP4, import a boot animation `.zip`, choose how long it lasts,
and switch between animations from the app.

Made by **pegioos**. Telegram: https://t.me/Pixel8protech

Based on [BootStudio](https://github.com/gauthier1024/BootStudio) by gauthier1024 (GPL-3.0).

---

## Features

- **Main menu:** root status (working or not, with the root manager and version), the active
  animation, a **Run at boot** switch, Test and Soft reboot buttons, and the library.
- **Create from MP4:** turns a video into a boot animation using FFmpeg. Set width, height, and FPS.
- **Preview:** plays a library animation from its frames.
- **Paths:** scans the device for boot animation files, including dark variants
  (`bootanimation-dark.zip`). Pick the paths to replace. Selections are saved as you make them.
- **Import zip:** adds an existing `bootanimation.zip` to the library after checking it.
- **Length:** each animation has its own length. Set it after importing or creating, or with the
  Length button in the library.
- **Settings:** theme (System, White, or Black AMOLED) and credits.

## Changelog

### 1.1.6
**Fixed**
- Create from MP4 works. The app loads the zlib library that Android provides and gives it to FFmpeg, so no extra files are needed.
- Paths keep your selection. Each change is saved right away, so leaving the screen or closing the app no longer resets it.
- Scan results are kept between sessions.
- Animation length is saved per animation and is no longer lost.
- Test and Soft reboot no longer change `service.sh`.
- Buttons that need a path are disabled until one is chosen, and a card explains why.
- The installed version is shown at the bottom of the Main menu.

**New**
- Paths are selected automatically when root is granted and nothing is selected yet.
- Tabs slide and fade when you switch between them.
- Settings screen (gear icon) with the theme choice and credits.
- "Run at boot" switch for `service.sh`.
- New app icon.
- GPL-3.0 license with a `NOTICE` file.

### 1.0.0
- First release: boot animation changer based on BootStudio, with Magisk, KernelSU, and APatch support.

## Requirements

- An Android phone with **root**: Magisk 26 to 31.1, KernelSU, KSU Next, SukiSU, APatch, or
  another manager that grants `su` to apps.
- Android 8.0 (API 26) or newer.
- Your phone needs a zlib library, which almost all Android versions provide. The app uses it
  automatically.

## Install

1. Download the APK from the [Releases](https://github.com/pegioos/UniversalBootAnimationChanger/releases) page
   and install it. Allow installs from unknown sources if your phone asks.
2. Open the app and grant root when asked.
3. Go to **Paths**. Scan, then tick the paths you want. The app also selects them automatically
   the first time root is granted.
4. Add an animation: **Create from MP4** or **Import zip**.
5. In the library, tap **Switch** on an animation.
6. Tap **Soft reboot** to see it now, or turn on **Run at boot** to keep it for every boot.

## How it works

The app never writes to `/system` or any other partition. Everything lives in a Magisk-style module:

```
/data/adb/modules/universal_bootanim_changer/
├── module.prop
├── service.sh          # written only when "Run at boot" is on, otherwise does nothing
├── bootanimation.zip   # the active animation
└── original/           # one-time copies of the factory files
```

When you switch animations, the app bind-mounts the active zip over each selected path, so the
factory file on the partition stays untouched. "Restore system animation" unmounts everything.

**Test** and **Soft reboot** never change `service.sh`. They run a one-time script from the app's
own storage, then restart the Android framework. The app closes during the restart.

**Run at boot** writes `service.sh` with the active animation's length. The file stays on or off
until you change the switch.

## Build from source

1. Install **JDK 17** and **Android Studio** (or the Android SDK command-line tools).
2. Install **Android SDK Platform 35** (plain API 35).
3. From the project folder:
   ```bash
   ./gradlew assembleDebug
   ```
   The APK is in `app/build/outputs/apk/debug/`.

The FFmpeg binary is in `app/src/main/assets/ffmpeg-bin`. It is a patched build; see
[NOTICE](NOTICE) for how it was built and changed.

## Project layout

```
app/src/main/java/com/universalbootanimationchanger/
├── MainActivity.kt      # navigation, tabs, settings overlay
├── Settings.kt          # saved preferences
├── boot/                # module, service.sh, library, mounts
├── media/               # FFmpeg conversion, zip writing, frame preview
├── root/                # su shell and root status
└── ui/                  # screens and shared components
```

## Troubleshooting

- **"Root not working":** open your root manager, check that this app is allowed, then tap the
  refresh icon on the Main menu.
- **Switch, Test, or Soft reboot is disabled:** no path is selected. Open **Paths** and pick at least one.
- **Create from MP4 fails:** copy the error text from the screen. It names the step that failed.
- **Animation doesn't appear after a reboot:** check that **Run at boot** is on. Some ROMs apply
  boot animations differently, so results can vary.

## License

UniversalBootAnimationChanger is free software: you can redistribute it and/or modify it under the
terms of the **GNU General Public License version 3**, or (at your option) any later version.
See [LICENSE](LICENSE). Third-party components and their licenses are listed in [NOTICE](NOTICE).

## Credits

- **pegioos**: author of UniversalBootAnimationChanger.
- **gauthier1024**: author of [BootStudio](https://github.com/gauthier1024/BootStudio), the project this is based on.
