using BluePad.Protocol;

namespace BluePad.Input;

/// <summary>
/// Explicit placeholder adapter for optional user-installed XInput virtual bus drivers
/// (such as community-maintained forks like LuminalVGBus).
/// Does NOT bundle, download, or depend on the retired/archived ViGEmBus driver.
/// </summary>
public sealed class OptionalDriverAdapter : IVirtualGamepadBackend
{
    public string DisplayName => "Optional XInput Virtual Bus Adapter (Not Installed)";
    public bool RequiresExternalDriver => true;
    public bool IsDriverReady => false;
    public string StatusDescription =>
        "Legacy ViGEmBus is retired and intentionally not bundled. Install a compatible third-party virtual XInput driver separately with your approval and wire it into OptionalDriverAdapter.";

    public event EventHandler<GamepadStatePayload>? StateUpdated;

    public bool TryInitialize(out string statusMessage)
    {
        statusMessage = StatusDescription;
        return false;
    }

    public void ApplyState(GamepadStatePayload state)
    {
        // Always keep UI tester synchronized even when no kernel driver is attached.
        StateUpdated?.Invoke(this, state);
    }

    public void ReleaseAll()
    {
        StateUpdated?.Invoke(this, GamepadStatePayload.Neutral);
    }

    public void Dispose()
    {
        ReleaseAll();
    }
}
