using System.Runtime.InteropServices;
using BluePad.Protocol;

namespace BluePad.Input;

/// <summary>
/// Real Win32 SendInput mouse and keyboard injector.
/// Tracks all held mouse buttons and virtual keys so ReleaseAll() prevents stuck inputs.
/// </summary>
public sealed class Win32InputInjector : IDisposable
{
    private readonly object _stateLock = new();
    private readonly HashSet<ushort> _heldKeys = new();
    private byte _heldMouseMask;

    public bool InjectionEnabled { get; set; } = true;

    public event EventHandler<string>? InputActivity;

    public void ApplyMouseEvent(MouseEventPayload ev)
    {
        var inputs = new List<INPUT>(8);
        bool doubleClick = false;
        byte nextMask = ev.ButtonMask;

        lock (_stateLock)
        {
            if (ev.DeltaX != 0 || ev.DeltaY != 0)
            {
                inputs.Add(CreateMouseMove(ev.DeltaX, ev.DeltaY));
            }
            if (ev.ScrollY != 0)
            {
                inputs.Add(CreateMouseWheel(ev.ScrollY * 120, horizontal: false));
            }
            if (ev.ScrollX != 0)
            {
                inputs.Add(CreateMouseWheel(ev.ScrollX * 120, horizontal: true));
            }

            if ((ev.ButtonMask & BluePadProtocol.MouseDoubleClickPulse) != 0 &&
                (_heldMouseMask & BluePadProtocol.MouseDoubleClickPulse) == 0)
            {
                doubleClick = true;
            }

            AppendMouseButtonTransition(inputs, BluePadProtocol.MouseLeft, MouseEventFLeftDown, MouseEventFLeftUp, _heldMouseMask, nextMask);
            AppendMouseButtonTransition(inputs, BluePadProtocol.MouseRight, MouseEventFRightDown, MouseEventFRightUp, _heldMouseMask, nextMask);
            AppendMouseButtonTransition(inputs, BluePadProtocol.MouseMiddle, MouseEventFMiddleDown, MouseEventFMiddleUp, _heldMouseMask, nextMask);
            _heldMouseMask = nextMask;
        }

        if (doubleClick)
        {
            inputs.Add(CreateMouseFlag(MouseEventFLeftDown));
            inputs.Add(CreateMouseFlag(MouseEventFLeftUp));
            inputs.Add(CreateMouseFlag(MouseEventFLeftDown));
            inputs.Add(CreateMouseFlag(MouseEventFLeftUp));
        }

        if (inputs.Count > 0)
        {
            DispatchInputs(inputs);
            InputActivity?.Invoke(this, $"Mouse dX={ev.DeltaX} dY={ev.DeltaY} sY={ev.ScrollY} btn=0x{ev.ButtonMask:X2}");
        }
    }

    public void ApplyKeyboardEvent(KeyboardEventPayload ev)
    {
        if (ev.Action == BluePadProtocol.KeyActionReleaseAll)
        {
            ReleaseAll();
            return;
        }

        if (!HidKeyMapper.TryGetVirtualKey(ev.HidUsageCode, out ushort vk))
        {
            return;
        }

        var inputs = new List<INPUT>(6);
        bool isDown = ev.Action == BluePadProtocol.KeyActionDown;

        lock (_stateLock)
        {
            if (isDown)
            {
                ApplyModifierDown(inputs, ev.Modifiers, BluePadProtocol.ModCtrl, HidKeyMapper.VkLControl);
                ApplyModifierDown(inputs, ev.Modifiers, BluePadProtocol.ModShift, HidKeyMapper.VkLShift);
                ApplyModifierDown(inputs, ev.Modifiers, BluePadProtocol.ModAlt, HidKeyMapper.VkLMenu);
                ApplyModifierDown(inputs, ev.Modifiers, BluePadProtocol.ModMeta, HidKeyMapper.VkLWin);

                inputs.Add(CreateKeyInput(vk, keyUp: false));
                _heldKeys.Add(vk);
            }
            else
            {
                inputs.Add(CreateKeyInput(vk, keyUp: true));
                _heldKeys.Remove(vk);

                ApplyModifierUpIfNeeded(inputs, ev.Modifiers, BluePadProtocol.ModCtrl, HidKeyMapper.VkLControl);
                ApplyModifierUpIfNeeded(inputs, ev.Modifiers, BluePadProtocol.ModShift, HidKeyMapper.VkLShift);
                ApplyModifierUpIfNeeded(inputs, ev.Modifiers, BluePadProtocol.ModAlt, HidKeyMapper.VkLMenu);
                ApplyModifierUpIfNeeded(inputs, ev.Modifiers, BluePadProtocol.ModMeta, HidKeyMapper.VkLWin);
            }
        }

        if (inputs.Count > 0)
        {
            DispatchInputs(inputs);
            string dir = isDown ? "DOWN" : "UP";
            InputActivity?.Invoke(this, $"Key {dir} {HidKeyMapper.DescribeHid(ev.HidUsageCode)} (mods=0x{ev.Modifiers:X2})");
        }
    }

    public void ReleaseAll()
    {
        var inputs = new List<INPUT>();
        lock (_stateLock)
        {
            foreach (ushort vk in _heldKeys)
            {
                inputs.Add(CreateKeyInput(vk, keyUp: true));
            }
            _heldKeys.Clear();

            if ((_heldMouseMask & BluePadProtocol.MouseLeft) != 0)
                inputs.Add(CreateMouseFlag(MouseEventFLeftUp));
            if ((_heldMouseMask & BluePadProtocol.MouseRight) != 0)
                inputs.Add(CreateMouseFlag(MouseEventFRightUp));
            if ((_heldMouseMask & BluePadProtocol.MouseMiddle) != 0)
                inputs.Add(CreateMouseFlag(MouseEventFMiddleUp));
            _heldMouseMask = 0;
        }

        if (inputs.Count > 0)
        {
            DispatchInputs(inputs);
            InputActivity?.Invoke(this, "Released all held mouse buttons and keys");
        }
    }

    public void Dispose() => ReleaseAll();

    private void ApplyModifierDown(List<INPUT> inputs, byte mods, byte bit, ushort vk)
    {
        if ((mods & bit) != 0 && _heldKeys.Add(vk))
        {
            inputs.Add(CreateKeyInput(vk, keyUp: false));
        }
    }

    private void ApplyModifierUpIfNeeded(List<INPUT> inputs, byte mods, byte bit, ushort vk)
    {
        if ((mods & bit) != 0 && _heldKeys.Remove(vk))
        {
            inputs.Add(CreateKeyInput(vk, keyUp: true));
        }
    }

    private static void AppendMouseButtonTransition(
        List<INPUT> inputs,
        byte flag,
        uint downEvent,
        uint upEvent,
        byte previousMask,
        byte nextMask)
    {
        bool wasDown = (previousMask & flag) != 0;
        bool isDown = (nextMask & flag) != 0;
        if (!wasDown && isDown) inputs.Add(CreateMouseFlag(downEvent));
        if (wasDown && !isDown) inputs.Add(CreateMouseFlag(upEvent));
    }

    private void DispatchInputs(List<INPUT> inputs)
    {
        if (!InjectionEnabled || inputs.Count == 0) return;
        INPUT[] arr = inputs.ToArray();
        _ = SendInput((uint)arr.Length, arr, Marshal.SizeOf<INPUT>());
    }

    private static INPUT CreateMouseMove(int dx, int dy) => new()
    {
        type = InputMouse,
        u = new INPUTUNION
        {
            mi = new MOUSEINPUT { dx = dx, dy = dy, dwFlags = MouseEventFMove }
        }
    };

    private static INPUT CreateMouseWheel(int delta, bool horizontal) => new()
    {
        type = InputMouse,
        u = new INPUTUNION
        {
            mi = new MOUSEINPUT
            {
                mouseData = unchecked((uint)delta),
                dwFlags = horizontal ? MouseEventFHWheel : MouseEventFWheel
            }
        }
    };

    private static INPUT CreateMouseFlag(uint flag) => new()
    {
        type = InputMouse,
        u = new INPUTUNION { mi = new MOUSEINPUT { dwFlags = flag } }
    };

    private static INPUT CreateKeyInput(ushort vk, bool keyUp)
    {
        uint flags = 0;
        if (HidKeyMapper.IsExtendedKey(vk)) flags |= KeyEventFExtendedKey;
        if (keyUp) flags |= KeyEventFKeyUp;

        return new INPUT
        {
            type = InputKeyboard,
            u = new INPUTUNION
            {
                ki = new KEYBDINPUT
                {
                    wVk = vk,
                    wScan = (ushort)MapVirtualKey(vk, 0),
                    dwFlags = flags
                }
            }
        };
    }

    private const uint InputMouse = 0;
    private const uint InputKeyboard = 1;

    private const uint MouseEventFMove = 0x0001;
    private const uint MouseEventFLeftDown = 0x0002;
    private const uint MouseEventFLeftUp = 0x0004;
    private const uint MouseEventFRightDown = 0x0008;
    private const uint MouseEventFRightUp = 0x0010;
    private const uint MouseEventFMiddleDown = 0x0020;
    private const uint MouseEventFMiddleUp = 0x0040;
    private const uint MouseEventFWheel = 0x0800;
    private const uint MouseEventFHWheel = 0x1000;

    private const uint KeyEventFExtendedKey = 0x0001;
    private const uint KeyEventFKeyUp = 0x0002;

    [DllImport("user32.dll", SetLastError = true)]
    private static extern uint SendInput(uint nInputs, INPUT[] pInputs, int cbSize);

    [DllImport("user32.dll")]
    private static extern uint MapVirtualKey(uint uCode, uint uMapType);

    [StructLayout(LayoutKind.Sequential)]
    private struct INPUT
    {
        public uint type;
        public INPUTUNION u;
    }

    [StructLayout(LayoutKind.Explicit)]
    private struct INPUTUNION
    {
        [FieldOffset(0)] public MOUSEINPUT mi;
        [FieldOffset(0)] public KEYBDINPUT ki;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct MOUSEINPUT
    {
        public int dx;
        public int dy;
        public uint mouseData;
        public uint dwFlags;
        public uint time;
        public nint dwExtraInfo;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct KEYBDINPUT
    {
        public ushort wVk;
        public ushort wScan;
        public uint dwFlags;
        public uint time;
        public nint dwExtraInfo;
    }
}
