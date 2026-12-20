# Root Setup Guide (Optional)

Root Mode is **completely optional** and strictly opt-in for already-rooted devices. Standard Mode never requires Root.

## Least-Privilege Design
- ANAMOL AUTOMATION checks standard `su` binary locations without executing commands.
- Privileged verification (`su -c id`) runs **only** after you:
  1. Open **Root Dashboard** (`Modes & Integrations → Root Dashboard`).
  2. Toggle **Enable Root Mode** ON.
  3. Explicitly tap **Request Auth**.
- No silent background commands are executed.
- Tapping **Revoke** or disabling the toggle immediately clears the in-app session authorization state.

## Security & Policy Boundaries
- Root Mode never bypasses banking, password, lock, or DRM protected screens.
- All scans, authorization attempts, denials, and revocations are recorded in the in-app **Operation Log**.
- On non-rooted devices, the dashboard reports **Unsupported** honestly and Standard Mode remains fully available.
