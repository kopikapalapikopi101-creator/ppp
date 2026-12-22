package com.example

import com.example.model.AppSettings
import com.example.model.ControllerProfile
import com.example.model.InputMath
import com.example.model.LogicalButton
import com.example.model.ResponseCurve
import com.example.protocol.BluePadProtocol
import com.example.viewmodel.ControllerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class BluePadProtocolTest {

    private fun ByteArray.toHexUpper(): String =
        joinToString("") { "%02X".format(it.toInt() and 0xFF) }

    @Test
    fun goldenVectorsMatchSharedProtocolSpecExactBytes() {
        assertEquals(
            "425001080700C4",
            BluePadProtocol.encodeReleaseAll(seq = 7).toHexUpper()
        )
        assertEquals(
            "425001022A0C210800C0FF7FD2041FEF80FF2F",
            BluePadProtocol.encodeGamepadState(
                seq = 42,
                buttonsMask = BluePadProtocol.BTN_A_CROSS or BluePadProtocol.BTN_R1_RB or BluePadProtocol.BTN_DPAD_UP,
                leftX = -16384,
                leftY = 32767,
                rightX = 1234,
                rightY = -4321,
                l2 = 128,
                r2 = 255
            ).toHexUpper()
        )
        assertEquals(
            "425001040107F1FF1600FF0001F1",
            BluePadProtocol.encodeMouseEvent(
                seq = 1,
                deltaX = -15,
                deltaY = 22,
                scrollY = -1,
                scrollX = 0,
                buttonMask = BluePadProtocol.MOUSE_LEFT
            ).toHexUpper()
        )
        assertEquals(
            "42500105020601010600000033",
            BluePadProtocol.encodeKeyboardEvent(
                seq = 2,
                action = BluePadProtocol.KEY_ACTION_DOWN,
                modifiers = BluePadProtocol.MOD_CTRL,
                hidUsageCode = BluePadProtocol.Hid.C
            ).toHexUpper()
        )
        assertEquals(
            "425001060904785634126D",
            BluePadProtocol.encodeHeartbeatPing(
                seq = 9,
                monotonicMs = 0x12345678L
            ).toHexUpper()
        )
    }

    @Test
    fun gamepadStateRoundTripsAcrossPartialChunks() {
        val encoded = BluePadProtocol.encodeGamepadState(
            seq = 42,
            buttonsMask = BluePadProtocol.BTN_A_CROSS or BluePadProtocol.BTN_R1_RB or BluePadProtocol.BTN_DPAD_UP,
            leftX = -16384,
            leftY = 32767,
            rightX = 1234,
            rightY = -4321,
            l2 = 128,
            r2 = 255
        )
        assertEquals(19, encoded.size) // 6 header + 12 payload + 1 crc

        val decoder = BluePadProtocol.FrameDecoder()
        val decoded = mutableListOf<BluePadProtocol.DecodedFrame>()

        // Inject leading noise + split frame into tiny chunks
        decoder.feed(byteArrayOf(0x00, 0x11, 0x42, 0x99.toByte())) { decoded.add(it) }
        for (i in encoded.indices step 3) {
            val end = minOf(i + 3, encoded.size)
            decoder.feed(encoded.copyOfRange(i, end)) { decoded.add(it) }
        }

        assertEquals(1, decoded.size)
        val frame = decoded.first()
        assertEquals(BluePadProtocol.TYPE_GAMEPAD_STATE, frame.type)
        assertEquals(42, frame.seq)

        val buf = ByteBuffer.wrap(frame.payload).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(
            BluePadProtocol.BTN_A_CROSS or BluePadProtocol.BTN_R1_RB or BluePadProtocol.BTN_DPAD_UP,
            buf.short.toInt() and 0xFFFF
        )
        assertEquals((-16384).toShort(), buf.short)
        assertEquals(32767.toShort(), buf.short)
        assertEquals(1234.toShort(), buf.short)
        assertEquals((-4321).toShort(), buf.short)
        assertEquals(128, buf.get().toInt() and 0xFF)
        assertEquals(255, buf.get().toInt() and 0xFF)
    }

    @Test
    fun corruptedCrcFrameIsRejectedAndAdjacentMagicRecovers() {
        val corrupted = BluePadProtocol.encodeReleaseAll(seq = 7)
        corrupted[corrupted.lastIndex] = (corrupted.last().toInt() xor 0xFF).toByte()

        val valid = BluePadProtocol.encodeReleaseAll(seq = 8)
        // Put a single 0x42 byte immediately before a valid frame to prove +1 resync never skips it
        val stream = byteArrayOf(0x42) + valid

        val decoder = BluePadProtocol.FrameDecoder()
        val decoded = mutableListOf<BluePadProtocol.DecodedFrame>()
        decoder.feed(corrupted) { decoded.add(it) }
        assertTrue(decoded.isEmpty())

        decoder.feed(stream) { decoded.add(it) }
        assertEquals(1, decoded.size)
        assertEquals(8, decoded.first().seq)
        assertEquals(BluePadProtocol.TYPE_RELEASE_ALL, decoded.first().type)
    }

    @Test
    fun buttonMaskHelperSupportsDefaultAndRemappedBindings() {
        val defaultPressed = setOf(LogicalButton.CROSS, LogicalButton.DPAD_LEFT, LogicalButton.R1)
        val defaultMask = ControllerViewModel.computeGamepadButtonMask(defaultPressed, LogicalButton.defaultMap)
        assertEquals(
            BluePadProtocol.BTN_A_CROSS or BluePadProtocol.BTN_DPAD_LEFT or BluePadProtocol.BTN_R1_RB,
            defaultMask
        )

        val remapped = LogicalButton.defaultMap + (LogicalButton.CROSS to BluePadProtocol.BTN_Y_TRIANGLE)
        val remappedMask = ControllerViewModel.computeGamepadButtonMask(setOf(LogicalButton.CROSS), remapped)
        assertEquals(BluePadProtocol.BTN_Y_TRIANGLE, remappedMask)
    }

    @Test
    fun stickDeadZoneCurveAndInversionBehaveCorrectly() {
        // Inside dead zone returns exact zero
        val dzOut = InputMath.processStick(0.05f, -0.04f, deadZone = 0.1f, sensitivity = 1f, curve = ResponseCurve.LINEAR, invertX = false, invertY = false)
        assertEquals(0f, dzOut.first, 0.0001f)
        assertEquals(0f, dzOut.second, 0.0001f)

        // Inversion flips axes cleanly
        val inv = InputMath.processStick(0.8f, -0.6f, deadZone = 0f, sensitivity = 1f, curve = ResponseCurve.LINEAR, invertX = true, invertY = true)
        assertEquals(-0.8f, inv.first, 0.001f)
        assertEquals(0.6f, inv.second, 0.001f)

        // Precision curve gives lower output than Aggressive at mid deflection
        val precision = InputMath.applyCurve(0.5f, ResponseCurve.PRECISION)
        val aggressive = InputMath.applyCurve(0.5f, ResponseCurve.AGGRESSIVE)
        assertTrue(precision < aggressive)

        // Clamping past unit circle stays valid for int16 quantization
        assertEquals(32767.toShort(), InputMath.axisToInt16(1.5f))
        assertEquals((-32767).toShort(), InputMath.axisToInt16(-1.5f))
    }

    @Test
    fun triggerDeadZoneScalingAndQuantization() {
        assertEquals(0f, InputMath.processTrigger(0.04f, deadZone = 0.05f, sensitivity = 1f), 0.0001f)
        assertEquals(1f, InputMath.processTrigger(0.9f, deadZone = 0.0f, sensitivity = 1.5f), 0.0001f)
        assertEquals(255, InputMath.triggerToUint8(1f))
        assertEquals(0, InputMath.triggerToUint8(0f))
        assertEquals(128, InputMath.triggerToUint8(0.5f))
    }

    @Test
    fun fullscreenAndSpacingSettingsPreserveDefaults() {
        val defaults = AppSettings()
        assertFalse(defaults.gamepadFullscreen)
        assertTrue(defaults.buttonSpacing >= 1.2f)

        val toggled = defaults.copy(gamepadFullscreen = true, buttonSpacing = 1.45f)
        assertTrue(toggled.gamepadFullscreen)
        assertEquals(1.45f, toggled.buttonSpacing, 0.001f)
        assertEquals(defaults.lastDeviceAddress, toggled.lastDeviceAddress)

        val presets = ControllerProfile.builtInPresets
        assertTrue(presets.all { it.buttonSpacing >= 1.2f })
    }

    @Test
    fun mouseAndKeyboardFramesDecodeCorrectly() {
        val decoder = BluePadProtocol.FrameDecoder()
        val frames = mutableListOf<BluePadProtocol.DecodedFrame>()
        decoder.feed(BluePadProtocol.encodeMouseEvent(1, -15, 22, -1, 0, BluePadProtocol.MOUSE_LEFT)) { frames.add(it) }
        decoder.feed(BluePadProtocol.encodeKeyboardEvent(2, BluePadProtocol.KEY_ACTION_DOWN, BluePadProtocol.MOD_CTRL, BluePadProtocol.Hid.C)) { frames.add(it) }

        assertEquals(2, frames.size)
        assertEquals(BluePadProtocol.TYPE_MOUSE_EVENT, frames[0].type)
        assertEquals(BluePadProtocol.TYPE_KEYBOARD_EVENT, frames[1].type)
    }
}
