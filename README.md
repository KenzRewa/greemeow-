# GREEMEOW! — Sxk9hu Runtime

Android terminal application foundation. Minimum Android: 10 (API 29).

## Current application features
- First-run account creation with username and password.
- Sign-in gate on subsequent launches.
- Password entry is masked. The app stores a salted PBKDF2-HMAC-SHA256 password hash, not the original password.
- Terminal command `apk --info` prints GREEMEOW app/runtime information.
- Local Android shell runs as the app UID inside Android's normal sandbox.
- `sudo <command>` asks for the Sxk9hu account password every time, then attempts `su -c`. It works only on devices that already have a supported root manager and root access. The Sxk9hu password is an app authorization check, not an Android root password.
- SSH remote command panel for Windows/Linux hosts using OpenSSH.
- Shizuku service detection and permission request screen.
- Linux distro catalog for Alpine, Debian and Ubuntu.

## Known limitations — not yet a full Linux terminal
- The Linux screen is currently a catalog/preview. proot binaries, rootfs download/extraction, distro lifecycle and package manager bootstrap are not implemented.
- Shizuku UserService command execution is not implemented yet.
- SSH host-key checking is strict; provision a trusted host key before connecting. The panel executes a remote command, not an interactive PTY terminal.
- Windows OpenSSH must be configured with `cmd.exe` as its default shell to run CMD commands; otherwise the configured default shell is used.
- Android shell commands do not have root privileges by default.

## Build APK
Open GitHub Actions → GREEMEOW Android APK → latest successful run → Artifacts → GREEMEOW-debug-APK. Extract the artifact ZIP to get `app-debug.apk`. Do not install an artifact unless the workflow completed successfully.

## Windows remote CMD
Enable Windows OpenSSH Server, start the `sshd` service, allow TCP 22 only on a trusted LAN, and set the OpenSSH default shell to `cmd.exe` if CMD is desired. Prefer SSH keys and never expose port 22 directly to the public internet.

## Shizuku
Install and start Shizuku separately, then open GREEMEOW → Shizuku → Check / Request permission.

This project is under active development. A successful APK build confirms compilation, not full device compatibility or a zero-bug guarantee.
