# FFlag Injector — Shizuku

Android FastFlag editor and injector for Roblox, using **Shizuku** instead of an app-owned root shell.

## Features

- Shizuku API compatibility, including Shizuku Next.
- Import JSON files or paste/edit JSON manually.
- Built-in and custom presets.
- Backup, restore, read and clear `ClientAppSettings.json`.
- Roblox package detection.
- FPS property toggle and application log.

## Requirements

- Android 8.0+.
- Shizuku or Shizuku Next started through Wireless debugging, ADB or root.
- Roblox installed.

The app itself does not call `/system/bin/su`; privileged shell commands are created through Shizuku.

## Installation

Download `FFlagInjector-Shizuku.apk` from the latest GitHub Release, install it, start Shizuku, then open the app and tap **Conectar Shizuku / detectar Roblox**. Grant the requested permission.

## Build

This project uses the Android SDK command-line tools (`aapt2`, `javac`, `d8`, and `apksigner`) without Gradle. Set `ANDROID_JAR` in `build.sh` if needed and run:

```bash
bash build.sh
```

The APK is generated at `build/FFlagInjector.apk`.

## Notes

Roblox may silently ignore FastFlags that are not on its current local-configuration allowlist. FastFlags do not change the actual network route or create hardware performance.
