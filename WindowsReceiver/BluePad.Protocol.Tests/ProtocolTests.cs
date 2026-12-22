using BluePad.Input;
using BluePad.Protocol;
using Xunit;

namespace BluePad.Protocol.Tests;

public class ProtocolTests
{
    private static string ToHex(byte[] bytes) => Convert.ToHexString(bytes);

    [Fact]
    public void GoldenVectors_MatchSharedProtocolSpecExactBytes()
    {
        Assert.Equal("425001080700C4", ToHex(BluePadProtocol.EncodeReleaseAll(7)));

        ushort mask = BluePadProtocol.BtnACross | BluePadProtocol.BtnR1Rb | BluePadProtocol.BtnDPadUp;
        Assert.Equal(
            "425001022A0C210800C0FF7FD2041FEF80FF2F",
            ToHex(BluePadProtocol.EncodeGamepadState(42, mask, -16384, 32767, 1234, -4321, 128, 255)));

        Assert.Equal(
            "425001040107F1FF1600FF0001F1",
            ToHex(BluePadProtocol.EncodeMouseEvent(1, -15, 22, -1, 0, BluePadProtocol.MouseLeft)));

        Assert.Equal(
            "42500105020601010600000033",
            ToHex(BluePadProtocol.EncodeKeyboardEvent(2, BluePadProtocol.KeyActionDown, BluePadProtocol.ModCtrl, 0x06)));

        Assert.Equal(
            "425001060904785634126D",
            ToHex(BluePadProtocol.EncodeHeartbeatPing(9, 0x12345678u)));
    }

    [Fact]
    public void FrameDecoder_ResyncsByOneByteAfterCorruptedCrc()
    {
        byte[] valid = BluePadProtocol.EncodeReleaseAll(7);
        // Single leading 'B' (0x42) right before a valid frame must not be skipped
        byte[] stream = new byte[1 + valid.Length];
        stream[0] = 0x42;
        Array.Copy(valid, 0, stream, 1, valid.Length);

        var decoded = new List<DecodedFrame>();
        var decoder = new BluePadProtocol.FrameDecoder();
        decoder.Feed(stream, decoded.Add);

        Assert.Single(decoded);
        Assert.Equal(BluePadProtocol.TypeReleaseAll, decoded[0].Type);
        Assert.Equal(7, decoded[0].Seq);
    }

    [Fact]
    public void FrameDecoder_HandlesPartialChunkedReads()
    {
        byte[] frame = BluePadProtocol.EncodeGamepadState(
            99,
            BluePadProtocol.BtnYTriangle | BluePadProtocol.BtnL1Lb,
            1000, -2000, 3000, -4000, 64, 200);

        var decoded = new List<DecodedFrame>();
        var decoder = new BluePadProtocol.FrameDecoder();
        for (int i = 0; i < frame.Length; i += 2)
        {
            int len = Math.Min(2, frame.Length - i);
            decoder.Feed(frame.AsSpan(i, len), decoded.Add);
        }

        Assert.Single(decoded);
        Assert.True(BluePadProtocol.TryDecodeGamepadState(decoded[0].Payload, out GamepadStatePayload gp));
        Assert.Equal((ushort)(BluePadProtocol.BtnYTriangle | BluePadProtocol.BtnL1Lb), gp.ButtonsMask);
        Assert.Equal((short)1000, gp.LeftX);
        Assert.Equal((short)-2000, gp.LeftY);
        Assert.Equal((byte)64, gp.L2);
        Assert.Equal((byte)200, gp.R2);
    }

    [Fact]
    public void HidKeyMapper_MapsCoreGamingAndModifierKeys()
    {
        Assert.True(HidKeyMapper.TryGetVirtualKey(0x1A, out ushort vkW)); // W
        Assert.Equal((ushort)0x57, vkW);
        Assert.True(HidKeyMapper.TryGetVirtualKey(0x2C, out ushort vkSpace)); // Space
        Assert.Equal((ushort)0x20, vkSpace);
        Assert.True(HidKeyMapper.TryGetVirtualKey(0x52, out ushort vkUp)); // Arrow Up
        Assert.True(HidKeyMapper.IsExtendedKey(vkUp));
    }

    [Fact]
    public void DriverDetector_ReportsOfficialSourceAndScansSafely()
    {
        Assert.StartsWith("https://github.com/NortheBridge/LuminalVGBus", DriverDetectionReport.OfficialLuminalVgBusUrl);
        DriverDetectionReport report = DriverDetector.Scan();
        Assert.False(string.IsNullOrWhiteSpace(report.SummaryBadge));
        Assert.False(string.IsNullOrWhiteSpace(report.RecommendedAction));
    }
}
