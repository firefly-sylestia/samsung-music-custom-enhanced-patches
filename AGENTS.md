# AGENTS.md — Agent Rules

These rules apply to the whole repository. Follow them before changing code, docs, or workflows.

## Git and GitHub rules

- This repository is the fork `firefly-sylestia/samsung-music-custom-enhanced-patches`. The upstream `happymanv-1/samsung-music-custom-patches` repository is reference only.
- Work directly on the fork's `main` branch. Do not open a pull request against upstream or fork `main` unless the user changes this rule.
- Never push to upstream. Push only to the fork.
- Ask the user before every push. Push only after the user confirms that no GitHub Actions workflow is running. Never push while any workflow is active.
- Keep the existing release workflow. A push to fork `main` runs the GitHub Actions release flow. Do not disable, bypass, or replace that flow unless the user explicitly asks.
- Do not use `dev` or another long-lived branch for normal work unless the user asks.

## Build and verification rules

- Build only on GitHub Actions. Do not run `./gradlew`, Gradle, or another local compile/build command.
- Static checks are allowed: reading code, searching, `git status`/`git diff`, and small non-build text or script checks.
- Do not install dependencies or change the lockfile just to run a local check.
- A successful build is not runtime acceptance. Report clearly when a change has not been tested on a device.
- UI, lifecycle, playback, lyrics, and touch changes need target-device acceptance on the exact Samsung Music version before they are treated as stable.
- Keep the APK, extracted proprietary resources, signing keys, and personal data out of Git.

## Patch safety rules

- Preserve Samsung Music's native behavior: click listeners, touch targets, layout hierarchy, playback and seek callbacks, media-session state, lyrics timing, and accessibility.
- Do not reparent native controls, replace native listeners, or change native layout parameters unless the task explicitly requires it and the change is reversible.
- Restore every changed background, foreground, outline, typeface, visibility, scroll setting, listener, and observer when the relevant scene detaches.
- Do not add unverified fingerprints, obfuscated class or method names, resource IDs, strings, or hook targets. Every value must be checked against the exact target APK and recorded in `docs/`.
- Keep hooks minimal and safe for APK verification. Capture method arguments at method entry before Samsung reuses parameter registers. Do not inject into teardown paths in a way that breaks the verifier.
- Fail safely when a target view, field, or callback is missing. Do not assume that an obfuscated name remains stable across Samsung Music versions.
- Plain Java extensions must stay compatible with the existing Android framework-only approach. Do not add a new dependency without a verified need.

## Repository map

| Path | Purpose |
|---|---|
| `patches/src/main/kotlin/app/template/patches/shared/Constants.kt` | Target app compatibility and supported version. |
| `patches/src/main/kotlin/app/template/patches/samsungmusic/Fingerprints.kt` | Morphe fingerprints for Samsung Music classes and methods. |
| `patches/src/main/kotlin/app/template/patches/samsungmusic/*Patch.kt` | Public and dependency patch definitions and smali hook injection. |
| `extensions/extension/` | Main runtime extension Java code (`extensions/extension.mpe`). |
| `extensions/samsungmusic/` | Samsung framework compatibility shim classes (`extensions/samsungmusic.mpe`). |
| `docs/REVERSE_ENGINEERING.md` | Verified APK, DEX, layout, and lifecycle findings. |
| `docs/LYRICS_DEX_FINDINGS.md` | Lyrics V3 and album-art callback findings. |
| `docs/non-one-ui-16.2.46-analysis.md` | Non-One UI compatibility analysis and fail-closed counts. |
| `docs/DESIGN_DIRECTION.md` | Visual rules for UI refinements. |
| `docs/ROADMAP.md` | Feature history, acceptance notes, and work boundaries. |
| `.github/workflows/release.yml` | GitHub build, release, PR verification, and back-merge workflow. |
| `.releaserc`, `package.json` | Semantic-release configuration and build tooling. |
| `patches-list.json`, `patches-bundle.json`, `PATCHES.md` | Release-generated patch catalogue and bundle metadata. Do not edit them by hand for a normal code change. |

## How the patch system works

1. `Constants.kt` declares the supported Samsung Music package and version.
2. `Fingerprints.kt` describes how to find obfuscated Samsung classes, methods, parameters, strings, and instruction patterns in the target APK.
3. Each `*Patch.kt` file defines a Morphe patch. It declares compatibility, dependencies, and the extension bundle. In `execute`, it injects `invoke-static` calls into fingerprint methods at a chosen instruction index.
4. The injected call enters a Java extension class in `extensions/extension/`. The extension uses the verified runtime objects, views, reflection, and Android framework APIs to apply reversible styling or behavior.
5. Morphe patches are selected independently in Morphe Manager. Some patches depend on hidden helper patches, such as the Happy Man settings entry.
6. GitHub Actions compiles the extension bundles and patch bundle, verifies the patch catalogue, and releases the `.mpp` bundle. CI compilation does not prove that a hook works at runtime.

## Supporting a new Samsung Music version

Treat each new app version as a new target, not as a small text replacement.

1. Obtain the exact APK and record its version name, version code, SDK values, and SHA-256 in `docs/REVERSE_ENGINEERING.md`.
2. Verify every fingerprint in `Fingerprints.kt` against the new DEX. Update only matching evidence: class descriptor, method name, return type, parameters, strings, and instruction filters.
3. Update `Constants.kt` to declare the verified version only after the fingerprints are confirmed.
4. Check extension code for hard-coded obfuscated class names, field names, resource IDs, view IDs, and resource strings. Update each one only with APK evidence and document it.
5. For `Non-One UI Compatibility`, re-count manifest, One UI member, and SQLite collation targets before changing any fail-closed checks or counts.
6. Check the hard-coded expected patch names, descriptions, defaults, and count in the release workflow. Update them only when the public patch catalogue actually changes, and keep the release workflow behavior intact.
7. Let GitHub Actions verify compilation. Then test the affected screens and lifecycle paths on a device with the exact Samsung Music version.

## UI refinement rules

- Read `docs/DESIGN_DIRECTION.md` before visual changes.
- Prefer changes inside the existing extension classes over new overlapping patches.
- Keep surfaces restrained, readable over bright and dark album art, and compatible with short and long titles.
- Do not cover native actions, seek controls, transport controls, artwork, or lyrics with custom views.
- Check scene entry, track changes, rotation or resize where supported, repeated open and close, and scene exit when changing runtime UI.
