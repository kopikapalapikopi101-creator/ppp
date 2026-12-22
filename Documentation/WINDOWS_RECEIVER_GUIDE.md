# BluePad Windows Receiver Guide (.NET 8 WPF & Automated Installer)

This guide explains how to automatically generate downloadable Windows binaries (`BluePadReceiver-Setup.exe`, `BluePadReceiver.exe`, and `BluePadReceiver-Portable.zip`), install and pair **BluePad Receiver**, and configure optional virtual Xbox gamepad drivers.

> **Build Environment Disclosure:** This Google AI Studio build container runs Linux without the .NET 8 Windows SDK, Inno Setup, or Wine, so `.exe` binaries cannot be compiled directly inside this container. Instead, the repository includes a complete **`windows-latest` GitHub Actions** pipeline (`.github/workflows/build-windows-receiver.yml`) that compiles, tests, and packages all downloadable Windows deliverables automatically.

---

## 1. Generate & Download the Actual Windows Installer (Recommended)

1. Push this repository to **GitHub** (you can use the **GitHub** button in AI Studio).
2. Open your repository on GitHub and go to the **Actions** tab.
3. Select **Build Windows Receiver** on the left sidebar.
4. Click **Run workflow** (enter a version like `1.0.0`) and click the green **Run workflow** button.
5. Wait ~2–4 minutes for the `windows-latest` job to:
   - Restore dependencies and run `BluePad.Protocol.Tests` (golden hex vectors, `+1` CRC resync, HID mapping, `DriverDetector`).
   - Publish self-contained single-file **`BluePadReceiver.exe`** (`win-x64`, no .NET installation needed).
   - Package **`BluePadReceiver-Portable.zip`**.
   - Compile per-user Inno Setup installer **`BluePadReceiver-Setup.exe`**.
   - Generate **`SHA256SUMS.txt`** and verify every output file.
6. Scroll to **Artifacts** at the bottom of the finished workflow run and download `BluePadReceiver-win-x64-1.0.0`.

### Automatic GitHub Releases (Direct Download Links)

Push a version tag to create a public/private GitHub Release with direct downloads for `BluePadReceiver-Setup.exe`, `BluePadReceiver.exe`, `BluePadReceiver-Portable.zip`, and `SHA256SUMS.txt`:

```bash
git tag v1.0.0
git push origin v1.0.0
```

---

## 2. Installing on Windows 10 / 11 (64-bit)

- **Installer (`BluePadReceiver-Setup.exe`):** Double-click and follow the wizard. Installs per-user into `%LocalAppData%\Programs\BluePadReceiver` (**no administrator prompt required**), creates a Start Menu entry, optional Desktop shortcut, and a clean uninstaller.
- **Standalone (`BluePadReceiver.exe`) or Portable (`BluePadReceiver-Portable.zip`):** Extract and run directly—no .NET runtime installation required.

---

## 3. Pairing & Connecting Android

1. Open **Windows Settings → Bluetooth & devices** and pair your Android phone.
2. Launch **BluePad Receiver** and click **Start Receiver**.
   - Confirm the status badge turns **`LISTENING`** (`b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001`).
3. Open **BluePad** on Android, tap the **Bluetooth header**, grant permission, and select your paired PC.
4. Once status turns **`CONNECTED`**:
   - **Dashboard tab:** Connected device info, active mode, live RTT latency, packet counters, Start with Windows, Hide to Tray, Win32 SendInput toggle.
   - **Input Tester tab:** Dual analog stick indicators, L2/R2 analog gauges, all **16 button LEDs**, and latest Win32 mouse/keyboard event.
   - **Driver tab:** Live Windows detection for *LuminalVGBus* and legacy *ViGEmBus*, honest backend mode notice, and official source link.
   - **Help & Logs tab:** Quick pairing steps, copyable UUID, troubleshooting tips, and live diagnostics log with Copy/Clear.

---

## 4. Virtual Gamepad Driver Notice

Legacy **ViGEmBus** is archived/retired and is **NOT** bundled or installed by BluePad Receiver.

- **Default: Safe No-Driver Mode** — Mouse Mode (`SendInput`), Keyboard Mode (`SendInput`), Bluetooth Classic RFCOMM, and the live 16-button Gamepad Input Tester work immediately with zero kernel drivers.
- **Optional Virtual Xbox/XInput Driver** — Games that require XInput gamepads need a kernel-mode virtual bus driver installed separately with **your explicit approval** (recommended maintained successor: **[LuminalVGBus](https://github.com/NortheBridge/LuminalVGBus)**, BSD-3-Clause).
- Use the **Driver** tab inside BluePad Receiver to scan whether *LuminalVGBus* or legacy *ViGEmBus* is already installed and open the official repository link.

---

## 5. Local Windows Build Commands (Optional)

If you prefer building locally on a Windows 10/11 PC with the **.NET 8 SDK** and **Inno Setup 6**:

```powershell
dotnet test WindowsReceiver/BluePad.Protocol.Tests/BluePad.Protocol.Tests.csproj -c Release
dotnet publish WindowsReceiver/BluePad.Receiver.Wpf/BluePad.Receiver.Wpf.csproj `
  -c Release -r win-x64 --self-contained true `
  -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true `
  -p:EnableCompressionInSingleFile=true -o dist/publish
& "C:\Program Files (x86)\Inno Setup 6\ISCC.exe" /DAppVersion=1.0.0 WindowsReceiver\installer\BluePadReceiver.iss
```
