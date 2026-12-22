package com.example.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * BluePad Binary RFCOMM Protocol v1.
 * Shared wire specification for the future C#/.NET "BluePad Receiver" Windows companion app.
 *
 * Frame layout (Little-Endian):
 *   [0..1]  MAGIC    : 0x42, 0x50 ('B', 'P')
 *   [2]     VERSION  : 0x01
 *   [3]     TYPE     : PacketType byte
 *   [4]     SEQ      : Rolling sequence number (0..255)
 *   [5]     LENGTH   : Payload length in bytes (0..64)
 *   [6..5+N] PAYLOAD : Type-specific binary payload
 *   [6+N]   CRC8     : CRC-8/MAXIM (poly 0x31 reflected 0x8C, init 0x00) over bytes [2..5+N]
 */
object BluePadProtocol {
    const val PROTOCOL_VERSION: Byte = 0x01
    const val MAGIC_0: Byte = 0x42 // 'B'
    const val MAGIC_1: Byte = 0x50 // 'P'
    const val HEADER_SIZE = 6
    const val FOOTER_SIZE = 1
    const val MAX_PAYLOAD_SIZE = 64

    val SERVICE_UUID: UUID = UUID.fromString("b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001")
    const val SERVICE_UUID_STRING: String = "b10e9ad0-5f3a-4c7e-9a88-00b10e9ad001"
    const val SERVICE_NAME: String = "BluePadController"

    // Packet type IDs
    const val TYPE_HELLO_HANDSHAKE: Byte = 0x01
    const val TYPE_GAMEPAD_STATE: Byte = 0x02
    const val TYPE_TOUCHPAD_EVENT: Byte = 0x03
    const val TYPE_MOUSE_EVENT: Byte = 0x04
    const val TYPE_KEYBOARD_EVENT: Byte = 0x05
    const val TYPE_HEARTBEAT_PING: Byte = 0x06
    const val TYPE_HEARTBEAT_PONG: Byte = 0x07
    const val TYPE_RELEASE_ALL: Byte = 0x08
    const val TYPE_STATUS_ACK: Byte = 0x09

    // Standard Xbox-compatible virtual gamepad button bitmask (uint16 LE)
    const val BTN_A_CROSS: Int = 1 shl 0
    const val BTN_B_CIRCLE: Int = 1 shl 1
    const val BTN_X_SQUARE: Int = 1 shl 2
    const val BTN_Y_TRIANGLE: Int = 1 shl 3
    const val BTN_L1_LB: Int = 1 shl 4
    const val BTN_R1_RB: Int = 1 shl 5
    const val BTN_SELECT_BACK: Int = 1 shl 6
    const val BTN_START_MENU: Int = 1 shl 7
    const val BTN_L3: Int = 1 shl 8
    const val BTN_R3: Int = 1 shl 9
    const val BTN_GUIDE_BLUEPAD: Int = 1 shl 10
    const val BTN_DPAD_UP: Int = 1 shl 11
    const val BTN_DPAD_DOWN: Int = 1 shl 12
    const val BTN_DPAD_LEFT: Int = 1 shl 13
    const val BTN_DPAD_RIGHT: Int = 1 shl 14
    const val BTN_TOUCHPAD_CLICK: Int = 1 shl 15

    // Client capability flags in HELLO_HANDSHAKE
    const val CAP_GAMEPAD: Int = 1 shl 0
    const val CAP_ANALOG_TRIGGERS: Int = 1 shl 1
    const val CAP_TOUCHPAD: Int = 1 shl 2
    const val CAP_MOUSE: Int = 1 shl 3
    const val CAP_KEYBOARD: Int = 1 shl 4

    // Touchpad gesture codes
    const val TOUCH_MOVE: Byte = 0x01
    const val TOUCH_SINGLE_TAP: Byte = 0x02
    const val TOUCH_DOUBLE_TAP: Byte = 0x03
    const val TOUCH_LONG_PRESS: Byte = 0x04
    const val TOUCH_TWO_FINGER_TAP: Byte = 0x05
    const val TOUCH_SWIPE_UP: Byte = 0x06
    const val TOUCH_SWIPE_DOWN: Byte = 0x07
    const val TOUCH_SWIPE_LEFT: Byte = 0x08
    const val TOUCH_SWIPE_RIGHT: Byte = 0x09

    // Mouse button bitmask
    const val MOUSE_LEFT: Int = 1 shl 0
    const val MOUSE_RIGHT: Int = 1 shl 1
    const val MOUSE_MIDDLE: Int = 1 shl 2
    const val MOUSE_DOUBLE_CLICK_PULSE: Int = 1 shl 3

    // Keyboard action codes
    const val KEY_ACTION_DOWN: Byte = 0x01
    const val KEY_ACTION_UP: Byte = 0x02
    const val KEY_ACTION_RELEASE_ALL: Byte = 0x03

    // Keyboard modifier bitmask
    const val MOD_CTRL: Int = 1 shl 0
    const val MOD_SHIFT: Int = 1 shl 1
    const val MOD_ALT: Int = 1 shl 2
    const val MOD_META: Int = 1 shl 3

    // Common USB HID Usage IDs (Keyboard/Keypad Page 0x07)
    object Hid {
        const val A = 0x04
        const val B = 0x05
        const val C = 0x06
        const val D = 0x07
        const val E = 0x08
        const val F = 0x09
        const val G = 0x0A
        const val H = 0x0B
        const val I = 0x0C
        const val J = 0x0D
        const val K = 0x0E
        const val L = 0x0F
        const val M = 0x10
        const val N = 0x11
        const val O = 0x12
        const val P = 0x13
        const val Q = 0x14
        const val R = 0x15
        const val S = 0x16
        const val T = 0x17
        const val U = 0x18
        const val V = 0x19
        const val W = 0x1A
        const val X = 0x1B
        const val Y = 0x1C
        const val Z = 0x1D
        const val NUM_1 = 0x1E
        const val NUM_2 = 0x1F
        const val NUM_3 = 0x20
        const val NUM_4 = 0x21
        const val NUM_5 = 0x22
        const val NUM_6 = 0x23
        const val NUM_7 = 0x24
        const val NUM_8 = 0x25
        const val NUM_9 = 0x26
        const val NUM_0 = 0x27
        const val ENTER = 0x28
        const val ESCAPE = 0x29
        const val BACKSPACE = 0x2A
        const val TAB = 0x2B
        const val SPACE = 0x2C
        const val F1 = 0x3A
        const val F2 = 0x3B
        const val F3 = 0x3C
        const val F4 = 0x3D
        const val F5 = 0x3E
        const val F6 = 0x3F
        const val F7 = 0x40
        const val F8 = 0x41
        const val F9 = 0x42
        const val F10 = 0x43
        const val F11 = 0x44
        const val F12 = 0x45
        const val DELETE = 0x4C
        const val RIGHT = 0x4F
        const val LEFT = 0x50
        const val DOWN = 0x51
        const val UP = 0x52
        const val LCTRL = 0xE0
        const val LSHIFT = 0xE1
        const val LALT = 0xE2
        const val LMETA = 0xE3
    }

    /** Computes CRC-8/MAXIM over [data[offset .. offset + length - 1]]. */
    fun crc8(data: ByteArray, offset: Int, length: Int): Byte {
        var crc = 0x00
        for (i in offset until (offset + length)) {
            crc = crc xor (data[i].toInt() and 0xFF)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x01) != 0) {
                    (crc ushr 1) xor 0x8C
                } else {
                    crc ushr 1
                }
            }
        }
        return (crc and 0xFF).toByte()
    }

    /** Wraps any payload inside a validated BluePad binary frame. */
    fun wrapFrame(type: Byte, seq: Int, payload: ByteArray): ByteArray {
        require(payload.size <= MAX_PAYLOAD_SIZE) { "Payload exceeds $MAX_PAYLOAD_SIZE bytes" }
        val frame = ByteArray(HEADER_SIZE + payload.size + FOOTER_SIZE)
        frame[0] = MAGIC_0
        frame[1] = MAGIC_1
        frame[2] = PROTOCOL_VERSION
        frame[3] = type
        frame[4] = (seq and 0xFF).toByte()
        frame[5] = payload.size.toByte()
        System.arraycopy(payload, 0, frame, HEADER_SIZE, payload.size)
        frame[HEADER_SIZE + payload.size] = crc8(frame, 2, 4 + payload.size)
        return frame
    }

    fun encodeHelloHandshake(
        seq: Int,
        deviceName: String,
        capabilities: Int = CAP_GAMEPAD or CAP_ANALOG_TRIGGERS or CAP_TOUCHPAD or CAP_MOUSE or CAP_KEYBOARD
    ): ByteArray {
        val nameBytes = deviceName.toByteArray(Charsets.UTF_8).let {
            if (it.size > 32) it.copyOf(32) else it
        }
        val buf = ByteBuffer.allocate(5 + nameBytes.size).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(PROTOCOL_VERSION)
        buf.putInt(capabilities)
        buf.put(nameBytes)
        return wrapFrame(TYPE_HELLO_HANDSHAKE, seq, buf.array())
    }

    fun encodeGamepadState(
        seq: Int,
        buttonsMask: Int,
        leftX: Short,
        leftY: Short,
        rightX: Short,
        rightY: Short,
        l2: Int,
        r2: Int
    ): ByteArray {
        val buf = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort((buttonsMask and 0xFFFF).toShort())
        buf.putShort(leftX)
        buf.putShort(leftY)
        buf.putShort(rightX)
        buf.putShort(rightY)
        buf.put(l2.coerceIn(0, 255).toByte())
        buf.put(r2.coerceIn(0, 255).toByte())
        return wrapFrame(TYPE_GAMEPAD_STATE, seq, buf.array())
    }

    fun encodeTouchpadEvent(
        seq: Int,
        gestureCode: Byte,
        xOrDx: Short,
        yOrDy: Short,
        fingerCount: Int,
        flags: Int = 0
    ): ByteArray {
        val buf = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(gestureCode)
        buf.putShort(xOrDx)
        buf.putShort(yOrDy)
        buf.put(fingerCount.coerceIn(0, 10).toByte())
        buf.put((flags and 0xFF).toByte())
        return wrapFrame(TYPE_TOUCHPAD_EVENT, seq, buf.array())
    }

    fun encodeMouseEvent(
        seq: Int,
        deltaX: Short,
        deltaY: Short,
        scrollY: Byte,
        scrollX: Byte,
        buttonMask: Int
    ): ByteArray {
        val buf = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(deltaX)
        buf.putShort(deltaY)
        buf.put(scrollY)
        buf.put(scrollX)
        buf.put((buttonMask and 0xFF).toByte())
        return wrapFrame(TYPE_MOUSE_EVENT, seq, buf.array())
    }

    fun encodeKeyboardEvent(
        seq: Int,
        action: Byte,
        modifiers: Int,
        hidUsageCode: Int
    ): ByteArray {
        val buf = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(action)
        buf.put((modifiers and 0xFF).toByte())
        buf.putShort((hidUsageCode and 0xFFFF).toShort())
        buf.putShort(0)
        return wrapFrame(TYPE_KEYBOARD_EVENT, seq, buf.array())
    }

    fun encodeHeartbeatPing(seq: Int, monotonicMs: Long): ByteArray {
        val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt((monotonicMs and 0xFFFFFFFFL).toInt())
        return wrapFrame(TYPE_HEARTBEAT_PING, seq, buf.array())
    }

    fun encodeHeartbeatPong(seq: Int, echoedTimestampMs: Int): ByteArray {
        val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(echoedTimestampMs)
        return wrapFrame(TYPE_HEARTBEAT_PONG, seq, buf.array())
    }

    fun encodeReleaseAll(seq: Int): ByteArray = wrapFrame(TYPE_RELEASE_ALL, seq, ByteArray(0))

    data class DecodedFrame(
        val version: Byte,
        val type: Byte,
        val seq: Int,
        val payload: ByteArray
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is DecodedFrame) return false
            return version == other.version &&
                type == other.type &&
                seq == other.seq &&
                payload.contentEquals(other.payload)
        }

        override fun hashCode(): Int {
            var result = version.toInt()
            result = 31 * result + type.toInt()
            result = 31 * result + seq
            result = 31 * result + payload.contentHashCode()
            return result
        }
    }

    /** Stateful streaming decoder that tolerates partial RFCOMM reads and resyncs on corruption. */
    class FrameDecoder {
        private val buffer = ByteArray(256)
        private var writePos = 0

        fun feed(bytes: ByteArray, count: Int = bytes.size, onFrame: (DecodedFrame) -> Unit) {
            var srcPos = 0
            while (srcPos < count) {
                val space = buffer.size - writePos
                val toCopy = minOf(space, count - srcPos)
                System.arraycopy(bytes, srcPos, buffer, writePos, toCopy)
                writePos += toCopy
                srcPos += toCopy
                drain(onFrame)
            }
        }

        private fun drain(onFrame: (DecodedFrame) -> Unit) {
            var readPos = 0
            while (writePos - readPos >= HEADER_SIZE) {
                if (buffer[readPos] != MAGIC_0 || buffer[readPos + 1] != MAGIC_1) {
                    readPos++
                    continue
                }
                val version = buffer[readPos + 2]
                val type = buffer[readPos + 3]
                val seq = buffer[readPos + 4].toInt() and 0xFF
                val length = buffer[readPos + 5].toInt() and 0xFF
                if (length > MAX_PAYLOAD_SIZE) {
                    readPos += 2
                    continue
                }
                val totalFrameSize = HEADER_SIZE + length + FOOTER_SIZE
                if (writePos - readPos < totalFrameSize) {
                    break
                }
                val expectedCrc = crc8(buffer, readPos + 2, 4 + length)
                val actualCrc = buffer[readPos + HEADER_SIZE + length]
                if (expectedCrc == actualCrc) {
                    val payload = buffer.copyOfRange(readPos + HEADER_SIZE, readPos + HEADER_SIZE + length)
                    onFrame(DecodedFrame(version, type, seq, payload))
                    readPos += totalFrameSize
                } else {
                    readPos += 1
                }
            }
            if (readPos > 0) {
                val remaining = writePos - readPos
                if (remaining > 0) {
                    System.arraycopy(buffer, readPos, buffer, 0, remaining)
                }
                writePos = remaining
            }
        }
    }
}
