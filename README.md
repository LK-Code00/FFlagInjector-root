# FFlag Injector — Root edition

The root fork of FFlag Injector for Android. English is the default app language; Portuguese can be selected with the **EN/PT** button in the header.

## Features

- Uses `/system/bin/su` for privileged commands.
- Three built-in optimization levels: **Low**, **Medium**, and **High**.
- Imported and user-saved JSON presets are available in a separate selector.
- Import JSON files, paste/edit JSON, and copy the current configuration.
- Read, apply, back up, restore, or clear `ClientAppSettings.json`.
- Detect installed Roblox packages and display operation logs.
- A compact root connection indicator, a scrollable JSON editor, and an independently scrollable activity log.
- Remembers the selected optimization level, saved preset, and JSON content across app restarts.

The built-in tiers do not force shadows, textures, resolution, or graphics quality. Roblox may ignore flags that are not on its current local-configuration allowlist, and network flags cannot improve the physical route to a server.

## Requirements

- Android 8.0 or newer.
- A working root manager and `/system/bin/su`.
- Roblox installed.

## Install

Download `FFlagInjector-Root.apk` from the latest GitHub Release and grant the requested root access.

## Build

This project uses Android SDK command-line tools (`aapt2`, `javac`, `d8`, `apksigner`) without Gradle. Update `ANDROID_JAR` in `build.sh` if needed, then run:

```bash
bash build.sh
```

The APK is written to `build/FFlagInjector.apk`.

## Other edition

The Shizuku edition is at https://github.com/LK-Code00/FFlagInjector.
