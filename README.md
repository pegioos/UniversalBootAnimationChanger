# UniversalBootAnimationChanger

Fork of BootStudio. Changes boot animations with systemless bind mounts, controls how long the
animation lasts, and supports dark variants.

## What's new in 1.1.1

- Paths are saved as soon as you tick them, and scan results are kept, so nothing resets when you leave the app.
- When root is granted and no path is selected, the app scans and selects the boot animation paths automatically.
- Tabs slide and fade when you switch between them.
- Settings (gear icon) has the theme choice and credits, with links to Telegram and GitHub.

## What's new in 1.1.0

- New app icon (boot spinner with play symbol, with a monochrome layer for themed icons on Android 13+).
- The FFmpeg binary is included as `app/src/main/assets/ffmpeg-bin` (AArch64, static FFmpeg build).
  If you replace it, the app copies the new one on the next conversion. No need to clear app data.
- **Switch** on each library animation makes it the active one.
- **Length** per animation: set it after importing or creating an MP4, or from the timer icon in the Library.
  **Save** stores it, **Test** and **Soft reboot** use it right away.
- **Run at boot** switch (service.sh): when on, the active animation and its length are written to
  `service.sh` and applied at every boot. It stays on or off until you change it. When off, `service.sh`
  does nothing at boot.
- **Test** and **Soft reboot** never change `service.sh`. They run a one-time script from the app cache.

## Features

- **Main menu:** root status (working / not working, manager and version), applied animation,
  **Test** (restart without timer), **Soft reboot** (asks for seconds), library with Apply.
- **Create from MP4:** frames via FFmpeg, desc.txt, STORED zip (same pipeline as BootStudio).
- **Preview:** plays a library animation from its frames.
- **Paths:** scan for bootanimation zips, including `bootanimation-dark.zip`. Select which to mount.
- **Import zip:** copies a boot animation `.zip` into the library after checking desc.txt.
- **Themes:** Material You 3 with dynamic color on Android 12+, plus **White** and **Black** (AMOLED) modes.

## Requirements

- Root through Magisk 26 to 31.1, KernelSU, KSU Next, SukiSU, APatch, or another manager that
  grants `su` to the app. Grant the app root the first time it asks.
- Android 8.0+ (API 26). Tested layout targets Android 15 (API 35).
- Build: JDK 17, Android Studio (Ladybug or newer). In SDK Manager install "Android SDK Platform 35" (plain API 35, not 35.1).

## Build

1. Open the folder in Android Studio, or run `./gradlew assembleDebug` with JDK 17.
2. (Optional, for MP4 conversion) Build FFmpeg for arm64-v8a the same way as BootStudio's
   `LocalFfmpegBuild.sh`, then copy the binary to `app/src/main/assets/ffmpeg-bin`.
   Shared libraries (`lib*.so`) go in the same folder.

## FFmpeg notes

- The binary links `libz.so.1`, which Android doesn't provide under that name. The app creates a
  `libz.so.1` link to the system zlib (`/system/lib64/libz.so`) in its files folder. If your device
  lacks it, copy a `libz.so.1` next to `ffmpeg-bin` in `app/src/main/assets/`.
- Audio is ignored during conversion (`-an`).

## Module layout

The app creates a module at `/data/adb/modules/universal_bootanim_changer`:

```
module.prop
service.sh          <- written only when "Run at boot" is on; otherwise a no-op
bootanimation.zip   <- active animation (labeled system_file)
original/           <- one-time backups of factory files
disable             <- present while restored
```

See [docs/ANALYSIS.md](docs/ANALYSIS.md) for the code review of BootStudio and the fixes applied here.

## Credits

Made by pegioos. Telegram: https://t.me/Pixel8protech
GitHub: https://github.com/pegioos/UniversalBootAnimationChanger

Based on BootStudio by gauthier1024: https://github.com/gauthier1024/BootStudio

## License

UniversalBootAnimationChanger is free software licensed under the GNU General Public License,
version 3 or later (see [LICENSE](LICENSE)). It is a fork of BootStudio (GPL-3.0). Third-party
components and their licenses are listed in [NOTICE](NOTICE).
