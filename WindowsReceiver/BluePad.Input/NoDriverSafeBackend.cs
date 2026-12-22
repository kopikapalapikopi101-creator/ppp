using BluePad.Protocol;

namespace BluePad.Input;

/// <summary>
/// Default safe backend requiring zero kernel drivers or administrator rights.
/// Feeds real decoded Gamepad frames directly to the live Input Tester UI.
/// </summary>
public sealed class NoDriverSafeBackend : IVirtualGamepadBackend
{
    public string DisplayName => "Safe No-Driver Mode (Input Tester)";
    public bool RequiresExternalDriver => false;
    public bool IsDriverReady => true;
    public string StatusDescription =>
        "Active without kernel drivers. Mouse & Keyboard inject live via Win32 SendInput; Gamepad frames drive the live Input Tester.";

    public event EventHandler<GamepadStatePayload>? StateUpdated;

    public bool TryInitialize(out string statusMessage)
    {
        statusMessage = StatusDescription;
        return true;
    }

    public void ApplyState(GamepadStatePayload state)
    {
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
