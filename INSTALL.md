# Install SMS Toolbox from GitHub (APK)

SMS Toolbox comes in two versions, the [Google Play version](https://play.google.com/store/apps/details?id=com.neteinstein.smsredirect) and the APK on the GitHub releases page. They are the **same app**: same features, same package name (`com.neteinstein.smsredirect`), signed with the **same key**. Android treats them as one app, so either can be installed over the other without losing your settings.

| | Google Play | GitHub APK |
|---|---|---|
| Send and receive SMS and MMS | ✅ | ✅ |
| Automate (forward or act on incoming SMS) | ✅ | ✅ |
| Schedule messages | ✅ | ✅ |
| Back up SMS to your Gmail | ✅ | ✅ |
| Restore SMS from Gmail | ✅ | ✅ |
| Updates | Automatic, by Play | Install a newer APK from the releases page |

If you can use Google Play, it is simpler. Installing the APK takes about five minutes the first time.

> The pictures are illustrations of stock Android 14–16. Wording and menu locations differ a little between phone makers (Samsung, Xiaomi, OnePlus…), but the steps are the same.

## 1. Download the APK

On your phone, open the [latest release](https://github.com/neteinstein/SMS-Toolbox/releases/latest) and, under **Assets**, tap **`SMS-Toolbox_v….apk`**. Only download it from this page. If your browser warns that *"this type of file can harm your device"*, tap **Download anyway**.

<img src="docs/images/install-apk/01-download.png" alt="The GitHub release page with the SMS-Toolbox APK under Assets" width="300">

## 2. Turn on Developer options

1. Open **Settings → About phone**.
2. Tap **Build number** seven times. Enter your PIN if asked.
3. You see **"You are now a developer!"**

<img src="docs/images/install-apk/02-build-number.png" alt="About phone, with Build number highlighted and the message You are now a developer" width="300">

Then open **Settings → System → Developer options** and make sure **Use developer options** is on. Nothing else in there needs changing.

<img src="docs/images/install-apk/03-developer-options.png" alt="Developer options with Use developer options turned on" width="300">

> Some phones only allow installing apps from outside Google Play with Developer options on. On many phones this step is not needed; it does no harm, and you can turn Developer options off again once the app is installed.

## 3. Allow your browser to install apps

Open the downloaded file (from the download notification, or **Files → Downloads**). The first time, Android says your phone *"isn't allowed to install unknown apps from this source"*. Tap **Settings**, turn on **Allow from this source**, then go back.

<img src="docs/images/install-apk/04-unknown-source.png" alt="Install unknown apps, with Allow from this source turned on for Chrome" width="300">

## 4. Install, and accept the warnings

1. Android asks **"Do you want to install this app?"**: tap **Install**.

   <img src="docs/images/install-apk/05-install.png" alt="The Android installer asking Do you want to install this app" width="300">

2. **Google Play Protect** may stop the install because the app did not come from Play. Tap **More details**, then **Install anyway**. If it offers to scan the app, you can let it: the APK is built from the source in this repository by [`release.yml`](.github/workflows/release.yml).

   <img src="docs/images/install-apk/06-play-protect.png" alt="Play Protect's Unsafe app blocked dialog, with Install anyway highlighted" width="300">

## 5. Allow restricted settings (Android 13 and later)

Android blocks SMS permissions for apps installed outside an app store until you allow them once. The app shows a reminder the first time you open it.

1. Open **Settings → Apps → SMS Toolbox**.
2. Tap the **⋮** menu in the top-right corner, then **Allow restricted settings**, and confirm with your PIN or fingerprint.

<img src="docs/images/install-apk/07-restricted-settings.png" alt="App info for SMS Toolbox with the menu open on Allow restricted settings" width="300">

Now open SMS Toolbox. It asks to become your default SMS app, and asks for other permissions only when a feature needs them.

## 6. Updates

The GitHub version does not update itself. When a new release is out, download its APK from the [releases page](https://github.com/neteinstein/SMS-Toolbox/releases) and install it as in steps 1 and 4. Your settings and backups are kept.

## Moving between the Play and GitHub versions

Because both are signed with the same key under the same package name, installing one over the other is an ordinary update: nothing is lost. The only rule is Android's: you cannot install an **older** version over a newer one. Both channels get the same version number for the same release, so pick the APK that matches or is newer than what you have.

## Privacy

The app makes no update requests. See the [privacy policy](PrivacyPolicy.md).

## Regenerating the illustrations

The pictures are drawn in HTML in [`docs/scripts/install-guide/screens.html`](docs/scripts/install-guide/screens.html):

```bash
NODE_PATH=$(npm root -g) node docs/scripts/install-guide/render.js
```
