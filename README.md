# GREEMEOW! — Sxk9hu Runtime

**Current product version: 1.0.0**

GREEMEOW! is being developed as two separate deliverables:

1. **Android APK** — Android 10+ terminal interface with local Android shell, SSH remote command panel, account gate, and Shizuku permission detection.
2. **Windows EXE** — standalone desktop terminal frontend with a local Windows CMD shell, PowerShell command mode, account gate, and Windows UAC elevation prompt.

Both products identify their runtime as **Sxk9hu**.

## Run one workflow for both apps

1. Open the repository's **Actions** tab.
2. Select **GREEMEOW Build All**.
3. Click **Run workflow**, keep branch `main`, then click the green **Run workflow** button.
4. Wait until both jobs are green.
5. Open that run and download both artifacts:
   - `GREEMEOW-Android-1.0.0` — ZIP containing the APK.
   - `GREEMEOW-Windows-1.0.0` — ZIP containing the EXE.

The two individual workflows remain available if only one platform needs to be built. They are manual-only as well, so commits do not start three duplicate builds.

## Version policy
- Initial public version: `1.0.0`.
- Bug fixes and small improvements: increment patch version (`1.0.1`, `1.0.2`, ...).
- New backward-compatible features: increment minor version when appropriate (`1.1.0`).
- Breaking changes: increment major version (`2.0.0`).
- A failed build does not count as a release and does not advance the version.
- Android `versionName`, Windows app metadata, artifact labels and this document must be updated together for a release.

## Android status and limitations
- Minimum Android: 10 (API 29).
- First-run Sxk9hu account registration and subsequent sign-in.
- Password input is masked and stored as a salted PBKDF2-HMAC-SHA256 hash.
- `apk --info` prints the app/runtime version and Android environment.
- Local shell runs as the Android app UID inside Android's sandbox.
- `sudo <command>` checks the Sxk9hu account password, then attempts `su -c`; actual root access requires a rooted device and a working root manager.
- SSH command panel uses JSch. Strict host-key checking is enabled; trusted host keys must be provisioned. It is not yet an interactive PTY terminal.
- Shizuku permission detection/request exists, but privileged Shizuku UserService execution is not implemented.
- Alpine, Debian and Ubuntu are currently a catalog preview, not installed Linux distributions. A full proot/rootfs lifecycle and package manager are future work.

## Windows status and limitations
- Standalone Tkinter desktop app packaged with PyInstaller.
- Runs local Windows CMD commands; prefix a command with `ps:` to run it through PowerShell.
- First-run account registration and sign-in; password hash stored under the current Windows user's AppData folder.
- `sudo <command>` verifies the app password and requests Windows UAC elevation. The Windows UAC prompt is the actual OS authorization step.
- This is a terminal frontend, not a replacement Windows kernel or Linux distribution.

## Development quality
A successful CI build verifies compilation/packaging only. Device testing, Windows testing, security review, and feature acceptance are still required before claiming production readiness or zero bugs.
