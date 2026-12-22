namespace BluePad.Protocol;

public sealed record DecodedFrame(byte Version, byte Type, byte Seq, byte[] Payload);

public sealed record HelloHandshakePayload(byte Version, uint Capabilities, string DeviceName);

public sealed record GamepadStatePayload(
    ushort ButtonsMask,
    short LeftX,
    short LeftY,
    short RightX,
    short RightY,
    byte L2,
    byte R2)
{
    public static readonly GamepadStatePayload Neutral = new(0, 0, 0, 0, 0, 0, 0);

    public bool IsPressed(ushort flag) => (ButtonsMask & flag) != 0;
}

public sealed record TouchpadEventPayload(
    byte GestureCode,
    short XOrDx,
    short YOrDy,
    byte FingerCount,
    byte Flags);

public sealed record MouseEventPayload(
    short DeltaX,
    short DeltaY,
    sbyte ScrollY,
    sbyte ScrollX,
    byte ButtonMask);

public sealed record KeyboardEventPayload(
    byte Action,
    byte Modifiers,
    ushort HidUsageCode,
    ushort Reserved);

public sealed record StatusAckPayload(byte StatusCode, byte Reserved);
