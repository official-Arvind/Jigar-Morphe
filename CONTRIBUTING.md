# Contributing to Jigar Morphe

Thank you for your interest in contributing to **Jigar Morphe**! Whether you are fixing a broken fingerprint, updating an app target, improving the shared menu extension, or adding support for a new Android app, this guide explains how the repository works and what every pull request is expected to meet.

> If you are using an AI coding agent to write, review, or refactor code for this repository, provide this file to your agent before starting.

---

## Before You Start

1. **Search first.** Check [open issues](https://github.com/official-Arvind/Jigar-Morphe/issues) and [pull requests](https://github.com/official-Arvind/Jigar-Morphe/pulls) so you don't duplicate work in progress.
2. **Discuss new apps or major features.** Open a [feature request](https://github.com/official-Arvind/Jigar-Morphe/issues/new/choose) before writing a large patch set for a new app. Bug fixes, version bumps, and targeted improvements do not need an issue first.
3. **Know what is in scope.**
   - **In scope:** Client-side ad/tracker removal, decluttering, UI/theme upgrades (AMOLED, Material You), privacy controls, accessibility/usability tweaks, and local utility overlays.
   - **Out of scope:** Server-enforced paywalls or cloud-side authentication bypasses, pirated/patched APK binaries, or proprietary/stolen code without a compatible license.

---

## Development Setup

### Prerequisites

- **JDK 21** (CI runs Temurin Java 21)
- **Android SDK** (`ANDROID_HOME` set, or `sdk.dir` in `local.properties`)
- **Python 3** (for `tools/audit.py` and README generation)
- **GitHub Personal Access Token** with `read:packages` scope exported as `GITHUB_ACTOR` and `GITHUB_TOKEN` (Morphe's patcher artifacts are hosted on GitHub Packages)
- **[Morphe Desktop CLI](https://github.com/MorpheApp/morphe-desktop)** (for headless `--validate` and dry-run APK patching)

### Clone & Build

```bash
git clone https://github.com/official-Arvind/Jigar-Morphe.git
cd Jigar-Morphe
./gradlew :patches:buildAndroid
```

The compiled patch bundle is written to `patches/build/libs/patches-*.mpp`.

---

## Repository Structure

```text
Jigar-Morphe/
├── patches/src/main/kotlin/app/
│   ├── jigar/patches/universal/       # Shared & universal patches (menu, ads, clone, GmsCore)
│   └── <slug>/patches/
│       ├── shared/Constants.kt        # COMPATIBILITY_* target package & versions
│       └── <feature>/*Patch.kt        # App-specific bytecode & resource patches
├── extensions/extension/src/main/java/app/
│   ├── jigar/extension/               # Shared extension classes, MenuInfo.java, JigarLog.java
│   └── linkedin/extension/            # HostPages.java & LinkedIn/shared menu engine
├── assets/icons/<package>.png|svg     # 256x256 PNG or SVG app icon
├── docs/apps/<slug>.md                # Per-app documentation & auto-generated patch table
├── apps.json                          # Master app catalog (drives README & docs generation)
├── tools/audit.py                     # Automated repository & bundle integrity checks
└── .github/scripts/                   # Release notes & README/docs generators
```

---

## Patch Authoring Guidelines

### 1. Disabled Patches Must Do Nothing

When a patch's toggle or option is turned off in the Jigar Morphe menu, the patched app must behave identically to stock—no UI changes, no background threads, no network requests, and minimal overhead in hot hooks.

### 2. Fingerprints & Bytecode Targeting

- **Never hardcode obfuscated names** (`a`, `b`, `c.d()`) in fingerprints when a structural or string anchor exists.
- Prefer `Fingerprint` with `string()`, `literal()`, `methodCall()`, `fieldAccess()`, and `opcode()` filters over manual `classDefForEach` scans.
- Every fingerprint (except `matchAll()`) must match **uniquely**. Verify with Morphe Desktop CLI `--validate`.
- Keep smali injections minimal and clean. Prefer helper methods in `extensions/extension/` over large inline smali blocks.

### 3. Version Targeting

- Keep at most the **2 newest supported versions** per app in `Constants.kt` (`tools/audit.py` enforces a strict maximum of 2 versions per app so older unmaintained targets do not rot).
- Never advertise a version as supported unless you have actually patched and verified it.

### 4. Root-Mount Compatibility

Many users install patched apps via Morphe's **Root Mount** mode, where Android serves the stock `AndroidManifest.xml` to `PackageManager`.

- Do not rely solely on new manifest activities or permissions for core UI; use the built-in Dialog-mode fallback and `MenuInfo.flags(context)` (which reads binary `AndroidManifest.xml` flags from `sourceDir` when root-mounted).

### 5. Metadata, Categories & Descriptions

- **Descriptions:** Keep every patch `description` concise and **under 150 characters** (`tools/audit.py` fails on longer descriptions because Morphe Manager displays the full text inline).
- **Categories:** Apps with **8 or more patches** must assign a `category` to every patch, and no category may contain only a single patch. Apps with fewer than 8 patches (and universal patches) must not set categories so Manager displays a clean flat list.
- **Own-ads guard:** If an app has its own ad-removal patch under `patches/ads/`, add its package name to `APPS_WITH_OWN_AD_REMOVAL` in `RemoveAdsAndTrackersPatch.kt`.

---

## Extension Code Style (Java)

- **minSdk safety:** Target the lowest Android API level supported by host apps. Use `Collections.sort(...)` rather than newer `List.sort(...)` APIs where compatibility matters, and avoid hidden/newer Android SDK calls without `Build.VERSION.SDK_INT` guards.
- **Diagnostic logging discipline:**
  - Use `JigarLog.note(...)` **strictly for failures, exceptions, and unexpected error states**.
  - Use `JigarLog.debug(context, ...)` for routine events and success paths. `tools/audit.py` automatically fails the build if `JigarLog.note()` logs routine success messages.
- **Exception handling:** Never swallow exceptions silently in non-trivial logic. Wrap patch-invoked extension entry points in `try / catch (Throwable t)` and record failures with `JigarLog.note(...)` so a hook failure never crashes the host app.
- **Row layout alignment:** Any injected "Jigar Morphe" settings row placed among a host app's own views must copy the neighbor's `LayoutParams` and margins (`tools/audit.py` checks this).
- **Menu status registration:** Every `app.jigar.menu.<flag>` written by a patch must have a corresponding status row in `extensions/extension/src/main/java/app/jigar/extension/MenuInfo.java` (and vice versa).

---

## Adding a New App Checklist

Every new app added to the bundle must include all of the following before CI will pass:

- [ ] `patches/src/main/kotlin/app/<slug>/patches/shared/Constants.kt` with `COMPATIBILITY_*` (`packageName`, `apkFileType`, `appIconColor`, and 1–2 `targets`)
- [ ] Feature patch(es) wiring `addMenuFlag("app.jigar.menu.<flag>")`
- [ ] Status row(s) registered in `extensions/extension/src/main/java/app/jigar/extension/MenuInfo.java` (and settings page in `HostPages.java` if applicable)
- [ ] App launcher icon at `assets/icons/<package>.png` (256×256 PNG) or `assets/icons/<package>.svg`
- [ ] Entry in `apps.json` (`name`, `slug`, `category`, `file`, `menu`, `highlights`, `blurb`)
- [ ] App name added to `description` inside `patches/build.gradle.kts`
- [ ] App documentation page at `docs/apps/<slug>.md` with `<!-- HEADER_START -->...<!-- HEADER_END -->` and `<!-- PATCHES_START -->...<!-- PATCHES_END -->` markers

---

## Auditing & Testing

Before opening a pull request, run **all three** verification layers:

### 1. Repository Audit (Mandatory)

```bash
python3 tools/audit.py
```

This must output `audit: clean` with exit code `0`. CI runs this exact gate on every push and blocks releases if any finding appears.

### 2. Headless Patch Validation (Morphe Desktop CLI)

Verify patch discovery and apply your patch cleanly against the target APK:

```bash
# List patches for your target package
java -jar morphe-desktop-all.jar list-patches \
  --patches=patches/build/libs/patches-*.mpp \
  -f <package.name> -p -v

# Dry-run patch with validation
java -Xmx2g -jar morphe-desktop-all.jar patch \
  --patches=patches/build/libs/patches-*.mpp \
  -e "<Patch Name>" --exclusive --unsigned \
  -o patched.apk base.apk
```

### 3. Live On-Device Verification

- Install and test on a real Android device (clearly state whether you tested Standard install, Root Mount, or both).
- Confirm the app launches cleanly, every patched feature works as expected, toggling settings off restores stock behavior, and `logcat` shows no hook crashes.
- In your PR description, be honest and explicit about what was unit-tested, CLI-patched, and live-verified on-device.

---

## Commit Convention & Automated Releases

Jigar Morphe uses **[Conventional Commits](https://www.conventionalcommits.org/)** with `semantic-release` (`.releaserc`) to automatically calculate versions, update `CHANGELOG.md`, regenerate `README.md` / `docs/apps/*.md`, and publish `.mpp` releases with GitHub build provenance attestations.

| Commit Type | Example | Triggers Release? |
|---|---|---|
| `feat(<app>):` | `feat(chess): add opening book and PGN export` | Yes — **minor** (`1.x.0`) |
| `fix(<app>):` | `fix(voidcaller): hook AppPreferences lifetime tier` | Yes — **patch** (`1.0.x`) |
| `perf(<app>):` | `perf(photos): reduce dedup scan memory overhead` | Yes — **patch** (`1.0.x`) |
| `bump(<app>):` | `bump(linkedin): support 4.1.1283` | Yes — **patch** (`1.0.x`) |
| `docs:` | `docs: update README and contributing guide` | No |
| `refactor:` | `refactor(menu): simplify row layout helper` | No |
| `chore:` | `chore: update issue templates` | No |

- Keep commit subjects concise, lowercase, and imperative.
- **Do not** manually edit auto-generated release files (`CHANGELOG.md`, `patches-bundle.json`, `patches-list.json`, or `gradle.properties` version) in feature/fix PRs—CI updates them on release.

---

## Pull Request Process

1. Fork the repository and create a clean branch from `main` (e.g., `fix/voidcaller-play-check` or `feat/new-app-slug`).
2. Keep each PR focused on a single app, bug fix, or logical improvement.
3. Ensure `python3 tools/audit.py` prints `audit: clean` and `./gradlew :patches:buildAndroid` succeeds without errors.
4. Fill out the Pull Request template completely, including target app version(s) and exact test results.

---

## Code Origin & Licensing

- **Original work & attribution:** Only submit code that you wrote yourself or have the right to contribute under GPL-3.0. If you port or adapt code from another GPL-3.0 project, preserve its original copyright headers and add a proper entry to [`NOTICE`](NOTICE).
- **AI-assisted contributions:** Output from coding assistants or generators is treated as your own work—you are responsible for understanding, auditing, and testing every line you submit.
- **License agreement:** By submitting a pull request or contribution to Jigar Morphe, you agree that your contribution is licensed under the **[GNU General Public License v3.0](LICENSE)** with the Additional Terms in **[`NOTICE`](NOTICE)** (including Section 7(b) attribution preservation, Section 7(c) anti-misrepresentation, and Section 7(e) trademark restrictions).
