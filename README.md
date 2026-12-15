# GREEMEOW! — Sxk9hu Runtime

**Current product version: 1.0.0**

GREEMEOW! is developed as two deliverables:
- **Android APK** — Android 10+ terminal interface.
- **Windows EXE** — Windows desktop terminal frontend.

Both products identify their runtime as **Sxk9hu**.

## Build and publish downloadable files

1. Open the repository's **Actions** tab.
2. Select **GREEMEOW Build and Publish Release**.
3. Click **Run workflow**.
4. Enter the version matching the app, currently `1.0.0`.
5. Click **Run workflow** and wait for all three jobs (Android, Windows, Publish) to turn green.
6. Open the repository's **Releases** page. Download the APK and EXE directly; they are attached as release assets, not hidden only in Actions artifacts.

Release page: https://github.com/KenzRewa/greemeow-/releases

The workflow builds both platforms first and publishes a release only if both builds and file checks succeed. If a build fails, no new release is published.

## Version policy
- Initial version: `1.0.0`.
- Bug fixes: patch increment (`1.0.1`, `1.0.2`, ...).
- New backward-compatible features: minor increment when appropriate (`1.1.0`).
- Breaking changes: major increment (`2.0.0`).
- Failed builds do not advance the version.
- Keep Android `versionName`, Windows app metadata, release tag and this document synchronized.

## Android status and limitations
- Minimum Android: 10 (API 29).
- First-run Sxk9hu account registration and subsequent sign-in.
- Password input is masked and stored as a salted PBKDF2-HMAC-SHA256 hash.
- Local shell runs as the Android app UID inside Android's sandbox.
- `sudo <command>` checks the app account password, then attempts `su -c`; actual root access requires a rooted device and working root manager.
- SSH command panel uses JSch with strict host-key checking; trusted host keys must be provisioned. It is not yet an interactive PTY terminal.
- Shizuku permission detection/request exists, but privileged Shizuku UserService execution is not implemented.
- Alpine, Debian and Ubuntu are currently catalog previews, not installed Linux distributions. Full proot/rootfs installation, lifecycle and package manager are future work.

## Windows status and limitations
- Standalone Tkinter desktop app packaged with PyInstaller.
- Runs local Windows CMD commands; prefix a command with `ps:` to run PowerShell.
- First-run account registration and sign-in; password hash stored in the current Windows user's AppData folder.
- `sudo <command>` verifies the app password and requests Windows UAC elevation.
- This is a terminal frontend, not a Linux distribution or replacement Windows kernel.

## Quality status
A successful CI build verifies compilation and packaging only. It does not prove every feature works on real hardware. Device testing, Windows testing, security review and feature acceptance remain necessary before claiming production readiness or zero bugs.
