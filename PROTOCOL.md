# BluePad Bluetooth RFCOMM Binary Protocol (v1)

Shared wire specification between the **BluePad** Android controller app and the future **BluePad Receiver** C#/.NET Windows companion application.

## 1. Transport Details

- **Transport**: Bluetooth Classic RFCOMM (SPP-compatible custom service record)
- **Service Name**: `BluePadController`
- **Service UUID**: `b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001`
- **Endianness**: Little-Endian for all multi-byte integers
- **Protocol Version**: `0x01`

## 2. Frame Format

| Offset | Size (bytes) | Field | Description |
|---:|---:|---|---|
| `0` | 2 | `MAGIC` | Fixed bytes `0x42`, `0x50` (`'B'`, `'P'`) |
| `2` | 1 | `VERSION` | `0x01` |
| `3` | 1 | `TYPE` | Packet type enum (`0x01`–`0x09`) |
| `4` | 1 | `SEQ` | Rolling sequence number (`0`–`255`) |
| `5` | 1 | `LENGTH` | Payload length in bytes (`0`–`64`) |
| `6` | `N` | `PAYLOAD` | Type-specific little-endian bytes |
| `6 + N` | 1 | `CRC8` | CRC-8/MAXIM over bytes `[2 .. 5 + N]` |

### CRC-8/MAXIM (Reflected poly `0x8C`, init `0x00`)

```csharp
public static byte ComputeCrc8(ReadOnlySpan<byte> data)
{
    byte crc = 0x00;
    foreach (byte b in data)
    {
        crc ^= b;
        for (int i = 0; i < 8; i++)
            crc = (crc & 0x01) != 0 ? (byte)((crc >> 1) ^ 0x8C) : (byte)(crc >> 1);
    }
    return crc;
}
```

## 3. Packet Types

### `0x01` — `HELLO_HANDSHAKE`
Sent by Android immediately after RFCOMM connect. Windows Receiver should reply with `HELLO_HANDSHAKE` (or `STATUS_ACK`).

| Offset | Size | Type | Field |
|---:|---:|---|---|
| 0 | 1 | `uint8` | Protocol version (`0x01`) |
| 1 | 4 | `uint32` | Capabilities bitmask (`1`=Gamepad, `2`=AnalogTriggers, `4`=Touchpad, `8`=Mouse, `16`=Keyboard) |
| 5 | `0..32` | `utf8` | Device model name |

### `0x02` — `GAMEPAD_STATE` (12 bytes)
Sent at the user-configured rate (`30`, `60`, `90`, or `120` Hz) whenever input changes.

| Offset | Size | Type | Field |
|---:|---:|---|---|
| 0 | 2 | `uint16` | Xbox-compatible button bitmask (see table below) |
| 2 | 2 | `int16` | Left Stick X (`-32767..32767`) |
| 4 | 2 | `int16` | Left Stick Y (`-32767..32767`) |
| 6 | 2 | `int16` | Right Stick X (`-32767..32767`) |
| 8 | 2 | `int16` | Right Stick Y (`-32767..32767`) |
| 10 | 1 | `uint8` | Left Trigger `L2` (`0..255`) |
| 11 | 1 | `uint8` | Right Trigger `R2` (`0..255`) |

**Button Bitmask (`uint16`):**

| Bit | Constant | Default Xbox Mapping |
|---:|---|---|
| 0 | `BTN_A_CROSS` | A |
| 1 | `BTN_B_CIRCLE` | B |
| 2 | `BTN_X_SQUARE` | X |
| 3 | `BTN_Y_TRIANGLE` | Y |
| 4 | `BTN_L1_LB` | LB |
| 5 | `BTN_R1_RB` | RB |
| 6 | `BTN_SELECT_BACK` | Back / View |
| 7 | `BTN_START_MENU` | Start / Menu |
| 8 | `BTN_L3` | Left Stick Click |
| 9 | `BTN_R3` | Right Stick Click |
| 10 | `BTN_GUIDE_BLUEPAD` | Guide |
| 11 | `BTN_DPAD_UP` | D-Pad Up |
| 12 | `BTN_DPAD_DOWN` | D-Pad Down |
| 13 | `BTN_DPAD_LEFT` | D-Pad Left |
| 14 | `BTN_DPAD_RIGHT` | D-Pad Right |
| 15 | `BTN_TOUCHPAD_CLICK` | Touchpad Click |

### `0x03` — `TOUCHPAD_EVENT` (7 bytes)
| Offset | Size | Type | Field |
|---:|---:|---|---|
| 0 | 1 | `uint8` | Gesture (`1`=MOVE, `2`=SINGLE_TAP, `3`=DOUBLE_TAP, `4`=LONG_PRESS, `5`=TWO_FINGER_TAP, `6..9`=SWIPE U/D/L/R) |
| 1 | 2 | `int16` | `X / dX` |
| 3 | 2 | `int16` | `Y / dY` |
| 5 | 1 | `uint8` | Finger count |
| 6 | 1 | `uint8` | Flags |

### `0x04` — `MOUSE_EVENT` (7 bytes)
| Offset | Size | Type | Field |
|---:|---:|---|---|
| 0 | 2 | `int16` | `deltaX` |
| 2 | 2 | `int16` | `deltaY` |
| 4 | 1 | `int8` | `scrollY` |
| 5 | 1 | `int8` | `scrollX` |
| 6 | 1 | `uint8` | Button mask (`1`=Left, `2`=Right, `4`=Middle, `8`=DoubleClickPulse) |

### `0x05` — `KEYBOARD_EVENT` (6 bytes)
| Offset | Size | Type | Field |
|---:|---:|---|---|
| 0 | 1 | `uint8` | Action (`1`=DOWN, `2`=UP, `3`=RELEASE_ALL) |
| 1 | 1 | `uint8` | Modifiers (`1`=Ctrl, `2`=Shift, `4`=Alt, `8`=Meta/Win) |
| 2 | 2 | `uint16` | USB HID Usage ID (Page `0x07`) |
| 4 | 2 | `uint16` | Reserved (`0`) |

### `0x06` / `0x07` — `HEARTBEAT_PING` / `HEARTBEAT_PONG` (4 bytes)
- `uint32` monotonic millisecond timestamp.
- Receiver MUST echo the exact 4-byte timestamp back in `HEARTBEAT_PONG` so Android displays real round-trip latency (ms).

### `0x08` — `RELEASE_ALL` (0 bytes)
- Safety command sent on disconnect, mode switch, app pause, or manual clear.
- Receiver MUST immediately release all virtual gamepad buttons, center both sticks, zero L2/R2, release mouse buttons, and release held keyboard keys.

### `0x09` — `STATUS_ACK` (2 bytes)
- `uint8 statusCode`, `uint8 reserved`.

## 4. Streaming Resynchronization Rule

On a CRC-8 mismatch, streaming decoders **MUST** advance `readPos` by **`1` byte** (not `2`) so that an adjacent `0x42` (`'B'`) magic byte starting a valid subsequent frame is never skipped.

## 5. Canonical Spec & Golden Test Vectors

See [`SharedProtocol/protocol_spec.json`](./SharedProtocol/protocol_spec.json) for machine-readable constants shared between the Android client (`BluePadProtocol.kt`) and the C#/.NET 8 Windows Receiver (`BluePadProtocol.cs`).

| Vector | Seq | Hex Frame |
|---|---:|---|
| `RELEASE_ALL` | 7 | `425001080700C4` |
| `GAMEPAD_STATE` | 42 | `425001022A0C210800C0FF7FD2041FEF80FF2F` |
| `MOUSE_EVENT` | 1 | `425001040107F1FF1600FF0001F1` |
| `KEYBOARD_EVENT` | 2 | `42500105020601010600000033` |
| `HEARTBEAT_PING` | 9 | `425001060904785634126D` |

## 6. Compatibility Notice

The Android client sends Xbox-compatible button mappings and standard USB HID codes. The companion C#/.NET 8 **BluePad Receiver** (`WindowsReceiver/`) performs real Bluetooth Classic RFCOMM listening and real Win32 `SendInput` mouse/keyboard injection with zero extra drivers, and uses a modular `IVirtualGamepadBackend` defaulting to safe **No-Driver mode** (live input preview, no retired ViGEmBus dependency bundled). Users who explicitly want kernel-mode virtual Xbox 360/XInput gamepads in Windows games can optionally install a compatible third-party driver separately; see [`Documentation/WINDOWS_RECEIVER_GUIDE.md`](./Documentation/WINDOWS_RECEIVER_GUIDE.md).

