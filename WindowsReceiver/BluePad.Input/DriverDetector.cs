using Microsoft.Win32;

namespace BluePad.Input;

public sealed record DriverDetectionReport(
    bool LuminalVgBusInstalled,
    string LuminalVgBusDetail,
    bool LegacyViGEmBusInstalled,
    string LegacyViGEmBusDetail,
    string SummaryBadge,
    string RecommendedAction,
    DateTimeOffset CheckedAt)
{
    public const string OfficialLuminalVgBusUrl = "https://github.com/NortheBridge/LuminalVGBus";
    public const string LuminalDeviceInterfaceGuid = "{3bf5f106-774c-41bd-b6b6-b7790698469c}";
}

/// <summary>
/// Performs read-only detection of optional Windows virtual Xbox gamepad kernel drivers.
/// Never installs, modifies, or silently loads kernel drivers.
/// </summary>
public static class DriverDetector
{
    private static readonly string[] UninstallRoots =
    {
        @"SOFTWARE\Microsoft\Windows\CurrentVersion\Uninstall",
        @"SOFTWARE\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall"
    };

    public static DriverDetectionReport Scan()
    {
        var (luminalInstalled, luminalDetail) = DetectLuminalVgBus();
        var (vigemInstalled, vigemDetail) = DetectLegacyViGEmBus();

        string badge;
        string recommendation;

        if (luminalInstalled)
        {
            badge = "DRIVER DETECTED";
            recommendation =
                "LuminalVGBus was detected on this PC. Note: this BluePad Receiver release runs in Safe No-Driver Mode " +
                "(Mouse/Keyboard live via Win32 SendInput + live Gamepad Input Tester) and does not silently bind kernel drivers. " +
                "To enable kernel-level Xbox 360 game output, wire a compatible adapter into IVirtualGamepadBackend.";
        }
        else if (vigemInstalled)
        {
            badge = "LEGACY DRIVER";
            recommendation =
                "Legacy ViGEmBus (archived/retired) was detected on this PC. BluePad Receiver does not depend on or bundle ViGEmBus. " +
                "Consider migrating to the maintained LuminalVGBus driver if you explicitly need Xbox 360 virtual controllers.";
        }
        else
        {
            badge = "SAFE NO-DRIVER";
            recommendation =
                "No virtual Xbox gamepad bus driver is installed. Mouse Mode and Keyboard Mode work immediately via Win32 SendInput, " +
                "and Gamepad Mode streams live into the Input Tester. Windows games requiring XInput need an optional kernel-mode driver " +
                "(such as LuminalVGBus) installed separately with your explicit approval.";
        }

        return new DriverDetectionReport(
            LuminalVgBusInstalled: luminalInstalled,
            LuminalVgBusDetail: luminalDetail,
            LegacyViGEmBusInstalled: vigemInstalled,
            LegacyViGEmBusDetail: vigemDetail,
            SummaryBadge: badge,
            RecommendedAction: recommendation,
            CheckedAt: DateTimeOffset.Now);
    }

    private static (bool Found, string Detail) DetectLuminalVgBus()
    {
        if (!OperatingSystem.IsWindows())
        {
            return (false, "Driver detection requires Windows 10/11.");
        }

        try
        {
            if (HasDeviceInterfaceSubkey(DriverDetectionReport.LuminalDeviceInterfaceGuid))
            {
                return (true, $"Active device interface registered ({DriverDetectionReport.LuminalDeviceInterfaceGuid}).");
            }

            if (RegistryKeyExists(@"SYSTEM\CurrentControlSet\Services\LuminalVGBus"))
            {
                return (true, "Service entry found (HKLM\\...\\Services\\LuminalVGBus).");
            }

            if (HasUninstallDisplayNameMatch("LuminalVGBus", out string? version))
            {
                return (true, version != null ? $"Installed package found (version {version})." : "Installed package entry found.");
            }

            if (DriverFileExists("LuminalVGBus.sys"))
            {
                return (true, "Driver binary found in System32\\drivers\\LuminalVGBus.sys.");
            }
        }
        catch (Exception ex)
        {
            return (false, $"Could not complete scan: {ex.Message}");
        }

        return (false, "Not detected on this PC.");
    }

    private static (bool Found, string Detail) DetectLegacyViGEmBus()
    {
        if (!OperatingSystem.IsWindows())
        {
            return (false, "Driver detection requires Windows 10/11.");
        }

        try
        {
            if (RegistryKeyExists(@"SYSTEM\CurrentControlSet\Enum\Root\ViGEmBus"))
            {
                return (true, "Root PnP device node found (Root\\ViGEmBus).");
            }

            if (RegistryKeyExists(@"SOFTWARE\Nefarius Software Solutions e.U.\ViGEm Bus Driver"))
            {
                return (true, "Legacy Nefarius ViGEm Bus Driver registry entry found.");
            }

            if (RegistryKeyExists(@"SYSTEM\CurrentControlSet\Services\ViGEmBus"))
            {
                return (true, "Legacy service entry found (HKLM\\...\\Services\\ViGEmBus).");
            }

            if (HasUninstallDisplayNameMatch("ViGEm", out string? version))
            {
                return (true, version != null ? $"Legacy package found (version {version})." : "Legacy package entry found.");
            }

            if (DriverFileExists("ViGEmBus.sys"))
            {
                return (true, "Legacy binary found in System32\\drivers\\ViGEmBus.sys.");
            }
        }
        catch (Exception ex)
        {
            return (false, $"Could not complete scan: {ex.Message}");
        }

        return (false, "Not detected (not required by BluePad Receiver).");
    }

    private static bool RegistryKeyExists(string subKeyPath)
    {
        if (!OperatingSystem.IsWindows()) return false;
        using RegistryKey? key = Registry.LocalMachine.OpenSubKey(subKeyPath, writable: false);
        return key != null;
    }

    private static bool HasDeviceInterfaceSubkey(string guid)
    {
        if (!OperatingSystem.IsWindows()) return false;
        string path = $@"SYSTEM\CurrentControlSet\Control\DeviceClasses\{guid}";
        using RegistryKey? key = Registry.LocalMachine.OpenSubKey(path, writable: false);
        return key != null && key.SubKeyCount > 0;
    }

    private static bool HasUninstallDisplayNameMatch(string token, out string? version)
    {
        version = null;
        if (!OperatingSystem.IsWindows()) return false;

        foreach (string root in UninstallRoots)
        {
            using RegistryKey? parent = Registry.LocalMachine.OpenSubKey(root, writable: false);
            if (parent == null) continue;

            foreach (string subName in parent.GetSubKeyNames())
            {
                using RegistryKey? item = parent.OpenSubKey(subName, writable: false);
                if (item == null) continue;

                string? displayName = item.GetValue("DisplayName") as string;
                if (!string.IsNullOrEmpty(displayName) &&
                    displayName.Contains(token, StringComparison.OrdinalIgnoreCase))
                {
                    version = item.GetValue("DisplayVersion") as string;
                    return true;
                }
            }
        }
        return false;
    }

    private static bool DriverFileExists(string fileName)
    {
        string sysDir = Environment.GetFolderPath(Environment.SpecialFolder.System);
        if (string.IsNullOrWhiteSpace(sysDir)) return false;
        return File.Exists(Path.Combine(sysDir, "drivers", fileName));
    }
}
