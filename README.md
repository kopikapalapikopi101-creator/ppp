# BluePad – Wireless PC Controller

A complete **BluePad** wireless PC game controller system:

1. **Android Controller App** (root `app/`) — Native Kotlin & Jetpack Compose DualSense-inspired wireless controller, mouse trackpad, and gaming keyboard communicating over **Bluetooth Classic RFCOMM** using compact binary frames.
2. **Windows Receiver Companion** (`WindowsReceiver/`) — C#/.NET 8 **WPF** desktop application with a 4-tab dark obsidian/electric blue interface (`Dashboard`, `Input Tester`, `Driver`, `Help & Logs`), custom BluePad icon, real RFCOMM listening (`b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001`), real Win32 `SendInput` mouse/keyboard injection, live 16-button Input Tester, Windows virtual gamepad driver detection (*LuminalVGBus* & legacy *ViGEmBus*), system tray support, and optional Start with Windows.
3. **Automated Windows x64 Installer Pipeline** (`.github/workflows/build-windows-receiver.yml` & `WindowsReceiver/installer/BluePadReceiver.iss`) — Builds and packages self-contained **`BluePadReceiver-Setup.exe`** (per-user install, no admin prompt), **`BluePadReceiver.exe`**, **`BluePadReceiver-Portable.zip`**, and **`SHA256SUMS.txt`** on `windows-latest` runners via manual dispatch or `v*` Release tags.
4. **Shared Protocol Spec & Guides** (`SharedProtocol/protocol_spec.json`, [`PROTOCOL.md`](./PROTOCOL.md), [`Documentation/WINDOWS_RECEIVER_GUIDE.md`](./Documentation/WINDOWS_RECEIVER_GUIDE.md)).

> **Build Environment Note:** This Linux build environment compiles and unit-tests the Android app (`compile_applet` / Gradle) but does not include the .NET 8 Windows SDK or Inno Setup. Push to GitHub and run the **Build Windows Receiver** workflow (or tag `v1.0.0`) to download the compiled `BluePadReceiver-Setup.exe`, `BluePadReceiver.exe`, and `BluePadReceiver-Portable.zip`.

## Android App Highlights

- **DualSense-Inspired Landscape UI** with pearl-white panels, obsidian center chassis, neon electric blue analog rings, and selectable accent themes.
- **Improved Action Button Spacing** with widened default `△`/`□`/`○`/`✕` spacing and a saved Settings spacing slider.
- **True Fullscreen Gamepad Mode** with a top-left **FULL** toggle and accessible **BACK** button that hides system bars, header, and bottom dock without disconnecting Bluetooth.
- **Hardened Multi-Touch & Bluetooth Reliability** with per-pointer tracking, `try/finally` cancellation safety, prioritized non-blocking background TX queues, heartbeat timeout detection, and `+1` CRC frame resynchronization.

## Windows Receiver Highlights

- **Tabbed WPF UI:** `Dashboard`, `Input Tester` (16-button LED matrix + dual sticks + L2/R2 gauges), `Driver` (real registry/device-interface detection for *LuminalVGBus* and legacy *ViGEmBus* + Safe No-Driver default + official link), and `Help & Logs` (pairing steps, UUID copy, diagnostics log).
- **Per-User Installer (`BluePadReceiver-Setup.exe`):** Zero UAC elevation needed (`%LocalAppData%\Programs\BluePadReceiver`), Start Menu & optional Desktop shortcuts, clean uninstall.
- **Zero Retired Driver Dependencies:** Legacy ViGEmBus is archived and never bundled; mouse & keyboard work immediately via Win32 `SendInput`.

## Quick Verification Commands

### Android

```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest --tests com.example.BluePadProtocolTest
```

### Windows Receiver (automated via GitHub Actions, or locally on Windows 10/11)

See [`Documentation/WINDOWS_RECEIVER_GUIDE.md`](./Documentation/WINDOWS_RECEIVER_GUIDE.md).
