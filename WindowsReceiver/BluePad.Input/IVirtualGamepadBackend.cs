using BluePad.Protocol;

namespace BluePad.Input;

/// <summary>
/// Modular abstraction for virtual gamepad output on Windows.
/// Default implementation is NoDriverSafeBackend (no kernel driver required).
/// </summary>
public interface IVirtualGamepadBackend : IDisposable
{
    string DisplayName { get; }
    bool RequiresExternalDriver { get; }
    bool IsDriverReady { get; }
    string StatusDescription { get; }

    event EventHandler<GamepadStatePayload>? StateUpdated;

    bool TryInitialize(out string statusMessage);
    void ApplyState(GamepadStatePayload state);
    void ReleaseAll();
}
