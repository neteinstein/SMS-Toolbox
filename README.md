# SMS Toolbox

[![Build & Release](https://github.com/neteinstein/SMS-Toolbox/actions/workflows/release.yml/badge.svg?branch=main)](https://github.com/neteinstein/SMS-Toolbox/actions/workflows/release.yml)
[![PR Checks](https://github.com/neteinstein/SMS-Toolbox/actions/workflows/pr-checks.yml/badge.svg)](https://github.com/neteinstein/SMS-Toolbox/actions/workflows/pr-checks.yml)
[![Get it on Google Play](https://img.shields.io/badge/Google_Play-get_it-01875F?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.neteinstein.smsredirect)
[![Download APK](https://img.shields.io/badge/GitHub-download_APK-1A73E8?logo=github&logoColor=white)](https://github.com/neteinstein/SMS-Toolbox/releases/latest)
![Android 13+](https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white)

An SMS/MMS messaging app with a toolbox around it.

[![SMS Toolbox launch video: Backup, Restore, Redirect, Schedule](store-listing/video/sms-toolbox-launch-preview.gif)](store-listing/video/sms-toolbox-launch.mp4)

*Silent preview. The full 24-second launch video, with music, is [`store-listing/video/sms-toolbox-launch.mp4`](store-listing/video/sms-toolbox-launch.mp4) (download it to watch).*

## Features

Five tabs, in this order:

| Tab | What it does |
|---|---|
| **Messages** | Send and receive SMS, picture and group messages, as your default SMS app. |
| **Automate** | Act on incoming SMS by rule: forward the message, or run a phone action (ring at max volume, vibrate, change the sound mode). |
| **Schedule** | Send messages later. |
| **Backup** | Back up received and sent SMS to your own Gmail account over IMAP. |
| **Restore** | Restore those backups to a phone. |

On first launch the app asks to become your default SMS app. If you'd rather keep your current messaging app, the app won't ask for SMS permissions, but Automate, Schedule and Backup still work if you allow SMS for it in Android's app settings; Messages and Restore are then shown disabled, with a bar offering to make SMS Toolbox the default.

## Install

- **[Google Play](https://play.google.com/store/apps/details?id=com.neteinstein.smsredirect)** — the simplest way; Play keeps it updated.
- **APK from [GitHub releases](https://github.com/neteinstein/SMS-Toolbox/releases/latest)** — the same app with the same features. See **[INSTALL.md](INSTALL.md)** for a step-by-step guide.

Both are signed with the same key, so you can switch between them without losing data. Neither updates itself.

## Documentation

| Document | Contents |
|---|---|
| [INSTALL.md](INSTALL.md) | Installing the APK outside Google Play |
| [Development.md](Development.md) | Building, testing, on-device and emulator testing, Firebase setup, tech stack |
| [Architecture.md](Architecture.md) | System design |
| [PublishToStore.md](PublishToStore.md) | Publishing to Google Play |
| [PrivacyPolicy.md](PrivacyPolicy.md) | Privacy policy |
