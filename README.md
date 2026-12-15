# GREEMEOW!
Android terminal foundation targeting Android 10+ (minSdk 29).

## Included
- Local Android shell (/system/bin/sh) running with normal app sandbox permissions.
- SSH remote command panel for a Windows/Linux laptop with OpenSSH Server; configure the remote default shell to CMD or PowerShell for Windows.
- Shizuku service detection and permission request.
- Linux distro catalog for Alpine, Debian, and Ubuntu.

## Important status
This is an MVP foundation, not a complete Termux replacement yet. The distro screen is a catalog placeholder: proot binaries, rootfs download/extraction, distro lifecycle and package bootstrap are not implemented in this first commit. Shizuku command execution via UserService is also not yet implemented. SSH host-key checking is strict; configure a trusted host key before using SSH.

Android shell commands run as the app UID and cannot bypass Android sandboxing or gain root. Shizuku does not itself grant root.

## Build APK
Push to main, then open GitHub Actions → GREEMEOW Android APK → latest run → Artifacts → GREEMEOW-debug-APK. Extract the artifact ZIP to get app-debug.apk. Workflow can also be started manually with Run workflow.

## Windows remote CMD
Enable Windows OpenSSH Server, start the sshd service, allow TCP 22 on a trusted LAN, and set the OpenSSH default shell to cmd.exe if CMD is desired (or PowerShell). Enter the laptop LAN IP and Windows account in the app. Prefer SSH keys and never expose port 22 directly to the public internet.

## Shizuku
Install and start Shizuku separately, then open GREEMEOW → Shizuku → Check / Request permission.
