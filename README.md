<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset=".github/readme/banner-dark.svg">
  <img src=".github/readme/banner-light.svg" alt="Jigar Morphe" width="760">
</picture>

<br/>

Morphe patch bundle for Android apps: ad and tracker removal, UI cleanup, hidden feature unlocks, and a consistent in-app settings menu.

<!-- BADGES_START -->
[![apps](https://img.shields.io/badge/apps-18-2563eb?style=for-the-badge&labelColor=0d1117)](#apps) [![patches](https://img.shields.io/badge/patches-100-14b8a6?style=for-the-badge&labelColor=0d1117)](#apps)
<!-- BADGES_END -->
[![Latest release](https://img.shields.io/github/v/release/official-Arvind/Jigar-Morphe?sort=semver&style=for-the-badge&label=release&labelColor=0d1117&color=22d3ee)](https://github.com/official-Arvind/Jigar-Morphe/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/official-Arvind/Jigar-Morphe/total?style=for-the-badge&labelColor=0d1117&color=0ea5e9)](https://github.com/official-Arvind/Jigar-Morphe/releases)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0%20%2B%20NOTICE-22c55e?style=for-the-badge&labelColor=0d1117)](#license)

<br/>

<a href="https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe" title="Add Jigar Morphe to Morphe Manager">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48"/>
</a>

<sub>Non-root &amp; root mount · GitHub build provenance attached to every release</sub>

</div>

## Overview

This repository holds open-source bytecode and resource patches built for [Morphe](https://morphe.software). It does **not** host modified APKs.

Each patched app keeps its original behavior where possible and adds a **Jigar Morphe** settings entry so you can toggle features, inspect active patches, back up preferences, and export scrubbed diagnostic logs without touching config files.

## Install

### Morphe Manager

1. Install **[Morphe Manager](https://morphe.software)**.
2. Tap **[Add to Morphe](https://morphe.software/add-source?github=official-Arvind/Jigar-Morphe&name=Jigar%20Morphe)**, or add this repo manually under **Sources**:
   ```text
   https://github.com/official-Arvind/Jigar-Morphe
   ```
3. Pick an app below and download the exact version listed in the **Version** column from APKMirror. Match the **File** column (`APK` = single file, `APKM` = split bundle).
4. Select your patches and tap **Patch**. Both standard non-root installs and root mount installs are supported.
5. Disable **Auto-update** for that app in the Play Store so updates do not overwrite the patched build.

> [!NOTE]
> Use **one** patch source per app. Mixing multiple sources on the same package causes conflicting hooks, crashes, or install failures.

### Command line (`morphe-desktop`)

If you patch from a terminal or script, download the latest `.mpp` from [Releases](https://github.com/official-Arvind/Jigar-Morphe/releases/latest):

```bash
java -jar morphe-desktop.jar list-patches \
  --patches=patches-1.15.0.mpp -f com.google.android.googlequicksearchbox -p -v

java -Xmx2g -jar morphe-desktop.jar patch \
  --patches=patches-1.15.0.mpp \
  -o patched.apk base.apk
```

## Apps

<!-- APPS_START -->
> **[v1.15.0](https://github.com/official-Arvind/Jigar-Morphe/releases/tag/v1.15.0)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;**18** apps&nbsp;&nbsp;•&nbsp;&nbsp;**100** patches

### Featured

<table>
<tr>
<td align="center" width="170"><a href="docs/apps/linkedin.md"><img src="assets/icons/com.linkedin.android.svg" width="44" height="44" alt=""><br><b>LinkedIn</b></a><br><sub>25 patches</sub><br><sub>Copy text, downloads, ad-free feed, ghost chat</sub></td>
<td align="center" width="170"><a href="docs/apps/splitwise.md"><img src="assets/icons/com.Splitwise.SplitwiseMobile.png" width="44" height="44" alt=""><br><b>Splitwise</b></a><br><sub>6 patches</sub><br><sub>Pro features, no upsells, AMOLED black</sub></td>
<td align="center" width="170"><a href="docs/apps/truecaller.md"><img src="assets/icons/com.truecaller.png" width="44" height="44" alt=""><br><b>Truecaller</b></a><br><sub>6 patches</sub><br><sub>Premium features, no after-call screen</sub></td>
<td align="center" width="170"><a href="docs/apps/doc-scanner.md"><img src="assets/icons/com.cv.docscanner.png" width="44" height="44" alt=""><br><b>Doc Scanner</b></a><br><sub>5 patches</sub><br><sub>Full version, no clutter, clone</sub></td>
<td align="center" width="170"><a href="docs/apps/mx-player-pro.md"><img src="assets/icons/com.mxtech.videoplayer.pro.png" width="44" height="44" alt=""><br><b>MX Player Pro</b></a><br><sub>3 patches</sub><br><sub>Pro unlocked, every audio codec built in</sub></td>
</tr>
</table>

### All apps

<sub>💎&nbsp;premium&nbsp;&nbsp;🚫&nbsp;ads&nbsp;&nbsp;🛡️&nbsp;tracking&nbsp;&nbsp;🎨&nbsp;look&nbsp;&nbsp;⬇️&nbsp;downloads&nbsp;&nbsp;🧹&nbsp;clutter&nbsp;&nbsp;📵&nbsp;call screens&nbsp;&nbsp;👯&nbsp;clone&nbsp;&nbsp;🔑&nbsp;Google sign-in&nbsp;&nbsp;🎞️&nbsp;codecs&nbsp;&nbsp;💾&nbsp;backup&nbsp;&nbsp;♟️&nbsp;chess HUD&nbsp;&nbsp;⚡&nbsp;engine&nbsp;&nbsp;✨&nbsp;Pixel features&nbsp;&nbsp;📋&nbsp;clipboard&nbsp;&nbsp;📸&nbsp;screenshots&nbsp;&nbsp;🕵️&nbsp;privacy</sub>

| App | Highlights | Patches | Version | File | Jigar Morphe menu |
|---|---|:---:|---|---|---|
| <img src="assets/icons/idm.internet.download.manager.png" width="20" height="20" align="top" alt=""> [**1DM**](docs/apps/1dm.md) | 🚫 🎨 | 3 | `20.0` | **APKM** | Navigation drawer |
| <img src="assets/icons/com.dv.adm.png" width="20" height="20" align="top" alt=""> [**ADM**](docs/apps/adm.md) | 🚫 | 1 | `14.0.43` | **APKM** | Overflow menu |
| <img src="assets/icons/com.openai.chatgpt.png" width="20" height="20" align="top" alt=""> [**ChatGPT**](docs/apps/chatgpt.md) | 🚫 🕵️ 🧹 | 9 | `1.2026.342` | **APKM** | Settings |
| <img src="assets/icons/com.chess.png" width="20" height="20" align="top" alt=""> [**Chess**](docs/apps/chess.md) | ♟️ ⚡ 🎨 | 2 | `4.10.36-googleplay` | **APKM** | HUD gear · App shortcut |
| <img src="assets/icons/com.cricbuzz.android.png" width="20" height="20" align="top" alt=""> [**Cricbuzz**](docs/apps/cricbuzz.md) | 🚫 | 1 | `16.13.00` | **APK** | More tab |
| <img src="assets/icons/com.cv.docscanner.png" width="20" height="20" align="top" alt=""> [**Doc Scanner**](docs/apps/doc-scanner.md) | 💎 🧹 👯 🔑 | 5 | `6.9.16` | **APKM** | Side menu |
| <img src="assets/icons/com.google.android.inputmethod.latin.png" width="20" height="20" align="top" alt=""> [**Gboard**](docs/apps/gboard.md) | ✨ 🎨 📋 | 7 | `18.8.4.1022711984-release-arm64-v8a` | **APKM** | Jigar Morphe in the app list |
| <img src="assets/icons/com.google.android.googlequicksearchbox.png" width="20" height="20" align="top" alt=""> [**Gemini**](docs/apps/gemini.md) | ✨ 🌍 🎬 | 7 | `17.83.19.ve.arm64` | **APK** | Gemini Settings |
| <img src="assets/icons/com.google.android.apps.photos.png" width="20" height="20" align="top" alt=""> [**Google Photos**](docs/apps/google-photos.md) | 💾 🔑 👯 | 8 | `8.4.0.1038368332` | **APKM (Android 8+)** | Account menu |
| <img src="assets/icons/com.imo.android.imoimhd.png" width="20" height="20" align="top" alt=""> [**IMO HD**](docs/apps/imo-hd.md) | 🚫 📸 🔑 | 9 | `2026.10.1048` | **APKM** | Settings page |
| <img src="assets/icons/com.linkedin.android.svg" width="20" height="20" align="top" alt=""> [**LinkedIn**](docs/apps/linkedin.md) | 🚫 🛡️ 🎨 ⬇️ 🔑 | 25 | `4.1.1283` | **APK (Android 10+)** | Me panel |
| <img src="assets/icons/com.mxtech.videoplayer.pro.png" width="20" height="20" align="top" alt=""> [**MX Player Pro**](docs/apps/mx-player-pro.md) | 💎 🎞️ | 3 | `1.93.4` | **APK** | Settings |
| <img src="assets/icons/com.Splitwise.SplitwiseMobile.png" width="20" height="20" align="top" alt=""> [**Splitwise**](docs/apps/splitwise.md) | 💎 🚫 🛡️ 🎨 🔑 | 6 | `26.12.1` | **APK** | Account tab |
| <img src="assets/icons/net.dinglisch.android.taskerm.png" width="20" height="20" align="top" alt=""> [**Tasker**](docs/apps/tasker.md) | 💎 | 1 | `6.7.8` | **APK** | Overflow menu |
| <img src="assets/icons/io.gh.reisxd.tizentube.cobalt.png" width="20" height="20" align="top" alt=""> [**TizenTube Cobalt**](docs/apps/tizentube-cobalt.md) | 🎞️ | 1 | `2.0.3` | **APK** | Always on |
| <img src="assets/icons/com.metalsoft.trackchecker_mobile.png" width="20" height="20" align="top" alt=""> [**TrackChecker**](docs/apps/trackchecker.md) | 🚫 | 1 | `2.30.7` | **APK** | Overflow menu |
| <img src="assets/icons/com.truecaller.png" width="20" height="20" align="top" alt=""> [**Truecaller**](docs/apps/truecaller.md) | 💎 📵 🔑 | 6 | `26.46.7` | **APKM** | Profile menu · Settings |
| <img src="assets/icons/com.voidware.voidcaller.png" width="20" height="20" align="top" alt=""> [**Voidcaller**](docs/apps/voidcaller.md) | 💎 | 3 | `3.1.1.031226` | **APKM** | Settings · Premium |

### For any app

Off by default; tick them in Manager for any app.

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|---|---|---|
| **Change package name** | Adds a suffix (".jigar" by default) to the package name, so the app installs next to the original. Some apps need an extra patch to run. | • Package suffix |
| **Remove ads and trackers** | Removes ads, analytics and crash reporting, and the advertising ID. Does nothing on apps that have their own ad removal. | • Ads<br>• Analytics and crash reporting<br>• Advertising ID |

<!-- APPS_END -->

## Jigar Morphe menu

Open the menu from the location listed in the **Jigar Morphe menu** column above, or long-press the app icon on your home screen.

| Page | Purpose |
|---|---|
| *App settings* | Toggle patches, switch themes, and adjust per-app options |
| Patch status | Shows which patches were compiled into the current install |
| Backup & restore | Export and restore your settings |
| Diagnostics | Toggle diagnostic logging and copy a scrubbed report (personal data is stripped automatically) |
| General | Optional launcher shortcut in the app drawer |
| About | Installed version, update check, and license notices |

## Troubleshooting

**The Jigar Morphe menu is missing.**
Open the patched app once so shortcuts register. If your launcher hides app shortcuts, use the in-app entry from the [Apps](#apps) table or turn on **General → Show in the app drawer**.

**Google sign-in fails on a non-root install.**
Enable the app's **GmsCore support** patch and install [MicroG-RE](https://github.com/MorpheApp/microg-RE).

**The app reverted to stock.**
The Play Store updated it in the background. Turn off **Auto-update** for that package, then re-patch or re-mount. On root installs, use `zygisk-detach` or your root manager's detach module to hide the app from Play Store updates.

**A patch fails or stops working on a newer app version.**
Check the exact version string in the [Apps](#apps) table. Only listed versions are tested:

```bash
adb shell dumpsys package <package.name> | grep -E 'versionName|versionCode'
```

## Reporting issues & requests

- **Bug report:** Enable **Jigar Morphe → Diagnostics → Diagnostic logging**, reproduce the issue, tap **Copy report**, and attach it to a [bug report](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose) along with the app's exact `versionName` and `versionCode`.
- **Feature / app request:** Search [existing issues](https://github.com/official-Arvind/Jigar-Morphe/issues) first, then open a [feature request](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose) with the Play Store link.

> [!IMPORTANT]
> Features enforced purely on a developer's backend (paid server-side quotas, cloud rendering, remote entitlement checks) cannot be unlocked by client-side patches.

## Build

Requires **JDK 21**, the Android SDK, and a GitHub token with `read:packages`:

```bash
git clone https://github.com/official-Arvind/Jigar-Morphe.git
cd Jigar-Morphe
./gradlew spotlessCheck :patches:buildAndroid
```

Run `python3 tools/audit.py` before opening a PR to verify menu flags, log paths, icons, and docs stay in sync. See **[CONTRIBUTING.md](CONTRIBUTING.md)** for full details.

## Disclaimer

Provided as is, without warranty, for educational and personal use only.

- No APKs are hosted or distributed here.
- This project is free and non-commercial. Do not pay anyone for these patches or patched builds.
- Modifying apps may violate their terms of service; you assume all risk.
- Not affiliated with Google, Morphe, ReVanced, or any patched app developer. Trademarks belong to their respective owners.
- Rights holders may [open an issue](https://github.com/official-Arvind/Jigar-Morphe/issues) specifying the file for prompt review.

## License

Licensed under **[GPL-3.0](LICENSE)** with additional terms under Section 7 (see **[NOTICE](NOTICE)**):

- Derivative works and redistributions must remain open-source under GPL-3.0.
- Preserve all copyright headers, [`LICENSE`](LICENSE), and [`NOTICE`](NOTICE) (Section 7b).
- Do not pass this work off as your own or use the **Jigar Morphe** name or branding for forks or derivative bundles (Sections 7c &amp; 7e).

---

<p align="center">
  Maintained by <b>Arvind Ji</b> (<a href="https://github.com/official-Arvind">@official-Arvind</a>) ·
  <a href="https://github.com/official-Arvind/Jigar-Morphe/issues">Issues</a> ·
  <a href="CONTRIBUTING.md">Contributing</a> ·
  <a href="SECURITY.md">Security</a> ·
  <a href="CODE_OF_CONDUCT.md">Code of Conduct</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>
