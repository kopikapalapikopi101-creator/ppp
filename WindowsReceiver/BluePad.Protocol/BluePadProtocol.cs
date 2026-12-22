using System.Buffers.Binary;
using System.Text;

namespace BluePad.Protocol;

/// <summary>
/// BluePad Binary RFCOMM Protocol v1 codec.
/// Exact wire-format mirror of Android's BluePadProtocol.kt and SharedProtocol/protocol_spec.json.
/// </summary>
public static class BluePadProtocol
{
    public const byte ProtocolVersion = 0x01;
    public const byte Magic0 = 0x42; // 'B'
    public const byte Magic1 = 0x50; // 'P'
    public const int HeaderSize = 6;
    public const int FooterSize = 1;
    public const int MaxPayloadSize = 64;

    public static readonly Guid ServiceUuid = new("b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001");
    public const string ServiceUuidString = "b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001";
    public const string ServiceName = "BluePadController";

    // Packet types
    public const byte TypeHelloHandshake = 0x01;
    public const byte TypeGamepadState = 0x02;
    public const byte TypeTouchpadEvent = 0x03;
    public const byte TypeMouseEvent = 0x04;
    public const byte TypeKeyboardEvent = 0x05;
    public const byte TypeHeartbeatPing = 0x06;
    public const byte TypeHeartbeatPong = 0x07;
    public const byte TypeReleaseAll = 0x08;
    public const byte TypeStatusAck = 0x09;

    // Xbox-compatible button bitmask (uint16 LE)
    public const ushort BtnACross = 1 << 0;
    public const ushort BtnBCircle = 1 << 1;
    public const ushort BtnXSquare = 1 << 2;
    public const ushort BtnYTriangle = 1 << 3;
    public const ushort BtnL1Lb = 1 << 4;
    public const ushort BtnR1Rb = 1 << 5;
    public const ushort BtnSelectBack = 1 << 6;
    public const ushort BtnStartMenu = 1 << 7;
    public const ushort BtnL3 = 1 << 8;
    public const ushort BtnR3 = 1 << 9;
    public const ushort BtnGuideBluePad = 1 << 10;
    public const ushort BtnDPadUp = 1 << 11;
    public const ushort BtnDPadDown = 1 << 12;
    public const ushort BtnDPadLeft = 1 << 13;
    public const ushort BtnDPadRight = 1 << 14;
    public const ushort BtnTouchpadClick = 1 << 15;

    // Capabilities flags
    public const uint CapGamepad = 1u << 0;
    public const uint CapAnalogTriggers = 1u << 1;
    public const uint CapTouchpad = 1u << 2;
    public const uint CapMouse = 1u << 3;
    public const uint CapKeyboard = 1u << 4;

    // Touchpad gestures
    public const byte TouchMove = 0x01;
    public const byte TouchSingleTap = 0x02;
    public const byte TouchDoubleTap = 0x03;
    public const byte TouchLongPress = 0x04;
    public const byte TouchTwoFingerTap = 0x05;
    public const byte TouchSwipeUp = 0x06;
    public const byte TouchSwipeDown = 0x07;
    public const byte TouchSwipeLeft = 0x08;
    public const byte TouchSwipeRight = 0x09;

    // Mouse buttons
    public const byte MouseLeft = 1 << 0;
    public const byte MouseRight = 1 << 1;
    public const byte MouseMiddle = 1 << 2;
    public const byte MouseDoubleClickPulse = 1 << 3;

    // Keyboard actions
    public const byte KeyActionDown = 0x01;
    public const byte KeyActionUp = 0x02;
    public const byte KeyActionReleaseAll = 0x03;

    // Keyboard modifiers
    public const byte ModCtrl = 1 << 0;
    public const byte ModShift = 1 << 1;
    public const byte ModAlt = 1 << 2;
    public const byte ModMeta = 1 << 3;

    /// <summary>Computes CRC-8/MAXIM (reflected polynomial 0x8C, init 0x00).</summary>
    public static byte ComputeCrc8(ReadOnlySpan<byte> data)
    {
        byte crc = 0x00;
        foreach (byte b in data)
        {
            crc ^= b;
            for (int bit = 0; bit < 8; bit++)
            {
                crc = (crc & 0x01) != 0 ? (byte)((crc >> 1) ^ 0x8C) : (byte)(crc >> 1);
            }
        }
        return crc;
    }

    public static byte[] WrapFrame(byte type, byte seq, ReadOnlySpan<byte> payload)
    {
        if (payload.Length > MaxPayloadSize)
        {
            throw new ArgumentOutOfRangeException(nameof(payload), $"Payload exceeds {MaxPayloadSize} bytes.");
        }

        byte[] frame = new byte[HeaderSize + payload.Length + FooterSize];
        frame[0] = Magic0;
        frame[1] = Magic1;
        frame[2] = ProtocolVersion;
        frame[3] = type;
        frame[4] = seq;
        frame[5] = (byte)payload.Length;
        payload.CopyTo(frame.AsSpan(HeaderSize));
        frame[HeaderSize + payload.Length] = ComputeCrc8(frame.AsSpan(2, 4 + payload.Length));
        return frame;
    }

    public static byte[] EncodeHelloHandshake(
        byte seq,
        string deviceName,
        uint capabilities = CapGamepad | CapAnalogTriggers | CapTouchpad | CapMouse | CapKeyboard)
    {
        byte[] nameBytes = Encoding.UTF8.GetBytes(deviceName ?? "WindowsPC");
        if (nameBytes.Length > 32)
        {
            nameBytes = nameBytes[..32];
        }

        byte[] payload = new byte[5 + nameBytes.Length];
        payload[0] = ProtocolVersion;
        BinaryPrimitives.WriteUInt32LittleEndian(payload.AsSpan(1, 4), capabilities);
        nameBytes.CopyTo(payload.AsSpan(5));
        return WrapFrame(TypeHelloHandshake, seq, payload);
    }

    public static byte[] EncodeGamepadState(
        byte seq,
        ushort buttonsMask,
        short leftX,
        short leftY,
        short rightX,
        short rightY,
        byte l2,
        byte r2)
    {
        Span<byte> payload = stackalloc byte[12];
        BinaryPrimitives.WriteUInt16LittleEndian(payload[0..2], buttonsMask);
        BinaryPrimitives.WriteInt16LittleEndian(payload[2..4], leftX);
        BinaryPrimitives.WriteInt16LittleEndian(payload[4..6], leftY);
        BinaryPrimitives.WriteInt16LittleEndian(payload[6..8], rightX);
        BinaryPrimitives.WriteInt16LittleEndian(payload[8..10], rightY);
        payload[10] = l2;
        payload[11] = r2;
        return WrapFrame(TypeGamepadState, seq, payload);
    }

    public static byte[] EncodeMouseEvent(
        byte seq,
        short deltaX,
        short deltaY,
        sbyte scrollY,
        sbyte scrollX,
        byte buttonMask)
    {
        Span<byte> payload = stackalloc byte[7];
        BinaryPrimitives.WriteInt16LittleEndian(payload[0..2], deltaX);
        BinaryPrimitives.WriteInt16LittleEndian(payload[2..4], deltaY);
        payload[4] = unchecked((byte)scrollY);
        payload[5] = unchecked((byte)scrollX);
        payload[6] = buttonMask;
        return WrapFrame(TypeMouseEvent, seq, payload);
    }

    public static byte[] EncodeKeyboardEvent(
        byte seq,
        byte action,
        byte modifiers,
        ushort hidUsageCode)
    {
        Span<byte> payload = stackalloc byte[6];
        payload[0] = action;
        payload[1] = modifiers;
        BinaryPrimitives.WriteUInt16LittleEndian(payload[2..4], hidUsageCode);
        BinaryPrimitives.WriteUInt16LittleEndian(payload[4..6], 0);
        return WrapFrame(TypeKeyboardEvent, seq, payload);
    }

    public static byte[] EncodeHeartbeatPing(byte seq, uint monotonicMs)
    {
        Span<byte> payload = stackalloc byte[4];
        BinaryPrimitives.WriteUInt32LittleEndian(payload, monotonicMs);
        return WrapFrame(TypeHeartbeatPing, seq, payload);
    }

    public static byte[] EncodeHeartbeatPong(byte seq, uint echoedTimestampMs)
    {
        Span<byte> payload = stackalloc byte[4];
        BinaryPrimitives.WriteUInt32LittleEndian(payload, echoedTimestampMs);
        return WrapFrame(TypeHeartbeatPong, seq, payload);
    }

    public static byte[] EncodeReleaseAll(byte seq) => WrapFrame(TypeReleaseAll, seq, ReadOnlySpan<byte>.Empty);

    public static byte[] EncodeStatusAck(byte seq, byte statusCode)
    {
        Span<byte> payload = stackalloc byte[2];
        payload[0] = statusCode;
        payload[1] = 0;
        return WrapFrame(TypeStatusAck, seq, payload);
    }

    public static bool TryDecodeHelloHandshake(ReadOnlySpan<byte> payload, out HelloHandshakePayload result)
    {
        if (payload.Length < 5)
        {
            result = default!;
            return false;
        }
        byte ver = payload[0];
        uint caps = BinaryPrimitives.ReadUInt32LittleEndian(payload[1..5]);
        string name = payload.Length > 5 ? Encoding.UTF8.GetString(payload[5..]) : "Android";
        result = new HelloHandshakePayload(ver, caps, name);
        return true;
    }

    public static bool TryDecodeGamepadState(ReadOnlySpan<byte> payload, out GamepadStatePayload result)
    {
        if (payload.Length < 12)
        {
            result = default!;
            return false;
        }
        ushort mask = BinaryPrimitives.ReadUInt16LittleEndian(payload[0..2]);
        short lx = BinaryPrimitives.ReadInt16LittleEndian(payload[2..4]);
        short ly = BinaryPrimitives.ReadInt16LittleEndian(payload[4..6]);
        short rx = BinaryPrimitives.ReadInt16LittleEndian(payload[6..8]);
        short ry = BinaryPrimitives.ReadInt16LittleEndian(payload[8..10]);
        result = new GamepadStatePayload(mask, lx, ly, rx, ry, payload[10], payload[11]);
        return true;
    }

    public static bool TryDecodeTouchpadEvent(ReadOnlySpan<byte> payload, out TouchpadEventPayload result)
    {
        if (payload.Length < 7)
        {
            result = default!;
            return false;
        }
        result = new TouchpadEventPayload(
            payload[0],
            BinaryPrimitives.ReadInt16LittleEndian(payload[1..3]),
            BinaryPrimitives.ReadInt16LittleEndian(payload[3..5]),
            payload[5],
            payload[6]);
        return true;
    }

    public static bool TryDecodeMouseEvent(ReadOnlySpan<byte> payload, out MouseEventPayload result)
    {
        if (payload.Length < 7)
        {
            result = default!;
            return false;
        }
        result = new MouseEventPayload(
            BinaryPrimitives.ReadInt16LittleEndian(payload[0..2]),
            BinaryPrimitives.ReadInt16LittleEndian(payload[2..4]),
            unchecked((sbyte)payload[4]),
            unchecked((sbyte)payload[5]),
            payload[6]);
        return true;
    }

    public static bool TryDecodeKeyboardEvent(ReadOnlySpan<byte> payload, out KeyboardEventPayload result)
    {
        if (payload.Length < 6)
        {
            result = default!;
            return false;
        }
        result = new KeyboardEventPayload(
            payload[0],
            payload[1],
            BinaryPrimitives.ReadUInt16LittleEndian(payload[2..4]),
            BinaryPrimitives.ReadUInt16LittleEndian(payload[4..6]));
        return true;
    }

    public static bool TryDecodeHeartbeatTimestamp(ReadOnlySpan<byte> payload, out uint timestampMs)
    {
        if (payload.Length < 4)
        {
            timestampMs = 0;
            return false;
        }
        timestampMs = BinaryPrimitives.ReadUInt32LittleEndian(payload[0..4]);
        return true;
    }

    /// <summary>
    /// Stateful streaming RFCOMM frame decoder tolerating arbitrary chunk splits and noise.
    /// Advances by 1 byte on CRC mismatch so an adjacent valid 0x42 magic byte is never skipped.
    /// </summary>
    public sealed class FrameDecoder
    {
        private readonly byte[] _buffer = new byte[512];
        private int _writePos;

        public void Reset() => _writePos = 0;

        public void Feed(ReadOnlySpan<byte> bytes, Action<DecodedFrame> onFrame)
        {
            int srcPos = 0;
            while (srcPos < bytes.Length)
            {
                int space = _buffer.Length - _writePos;
                int toCopy = Math.Min(space, bytes.Length - srcPos);
                bytes.Slice(srcPos, toCopy).CopyTo(_buffer.AsSpan(_writePos));
                _writePos += toCopy;
                srcPos += toCopy;
                Drain(onFrame);
            }
        }

        private void Drain(Action<DecodedFrame> onFrame)
        {
            int readPos = 0;
            while (_writePos - readPos >= HeaderSize)
            {
                if (_buffer[readPos] != Magic0 || _buffer[readPos + 1] != Magic1)
                {
                    readPos++;
                    continue;
                }

                byte version = _buffer[readPos + 2];
                byte type = _buffer[readPos + 3];
                byte seq = _buffer[readPos + 4];
                int length = _buffer[readPos + 5];

                if (length > MaxPayloadSize)
                {
                    readPos += 2;
                    continue;
                }

                int totalSize = HeaderSize + length + FooterSize;
                if (_writePos - readPos < totalSize)
                {
                    break;
                }

                byte expectedCrc = ComputeCrc8(_buffer.AsSpan(readPos + 2, 4 + length));
                byte actualCrc = _buffer[readPos + HeaderSize + length];
                if (expectedCrc == actualCrc)
                {
                    byte[] payload = _buffer.AsSpan(readPos + HeaderSize, length).ToArray();
                    onFrame(new DecodedFrame(version, type, seq, payload));
                    readPos += totalSize;
                }
                else
                {
                    // Advance by 1 so a valid 'B' (0x42) right after a false header is never skipped.
                    readPos += 1;
                }
            }

            if (readPos > 0)
            {
                int remaining = _writePos - readPos;
                if (remaining > 0)
                {
                    Array.Copy(_buffer, readPos, _buffer, 0, remaining);
                }
                _writePos = remaining;
            }
        }
    }
}
