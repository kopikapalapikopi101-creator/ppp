using System.Diagnostics;
using System.IO;
using BluePad.Input;
using BluePad.Protocol;
using InTheHand.Net;
using InTheHand.Net.Sockets;

namespace BluePad.Bluetooth;

public enum ReceiverServerState
{
    Stopped,
    Listening,
    Connected,
    Error
}

public sealed record ReceiverStatusSnapshot(
    ReceiverServerState State,
    string StatusText,
    string? ConnectedDeviceName,
    string? ConnectedDeviceAddress,
    string ActiveModeLabel,
    int? RttMs,
    long RxPackets,
    long TxPackets,
    string? LastError);

/// <summary>
/// Real Bluetooth Classic RFCOMM server listening on BluePad Protocol v1 service UUID.
/// Echoes HEARTBEAT_PING frames with HEARTBEAT_PONG, routes gamepad/mouse/keyboard frames
/// to the configured backends, and safely releases all inputs on disconnect or stop.
/// </summary>
public sealed class RfcommServer : IDisposable
{
    private readonly IVirtualGamepadBackend _gamepadBackend;
    private readonly Win32InputInjector _inputInjector;
    private readonly object _lifecycleLock = new();
    private readonly object _writeLock = new();
    private readonly Stopwatch _uptimeClock = Stopwatch.StartNew();

    private BluetoothListener? _listener;
    private BluetoothClient? _activeClient;
    private Stream? _activeStream;
    private CancellationTokenSource? _cts;
    private Task? _acceptTask;
    private int _seqCounter;

    private ReceiverServerState _state = ReceiverServerState.Stopped;
    private string _statusText = "Stopped";
    private string? _connectedName;
    private string? _connectedAddress;
    private string _activeModeLabel = "Idle";
    private int? _rttMs;
    private long _rxPackets;
    private long _txPackets;
    private string? _lastError;

    public event EventHandler<ReceiverStatusSnapshot>? StatusChanged;
    public event EventHandler<string>? LogMessage;

    public RfcommServer(IVirtualGamepadBackend gamepadBackend, Win32InputInjector inputInjector)
    {
        _gamepadBackend = gamepadBackend;
        _inputInjector = inputInjector;
    }

    public ReceiverStatusSnapshot CurrentSnapshot => new(
        _state,
        _statusText,
        _connectedName,
        _connectedAddress,
        _activeModeLabel,
        _rttMs,
        Interlocked.Read(ref _rxPackets),
        Interlocked.Read(ref _txPackets),
        _lastError);

    public bool Start()
    {
        lock (_lifecycleLock)
        {
            if (_state is ReceiverServerState.Listening or ReceiverServerState.Connected)
            {
                return true;
            }

            try
            {
                _cts = new CancellationTokenSource();
                _listener = new BluetoothListener(BluePadProtocol.ServiceUuid)
                {
                    ServiceName = BluePadProtocol.ServiceName
                };
                _listener.Start();

                _lastError = null;
                _connectedName = null;
                _connectedAddress = null;
                _activeModeLabel = "Waiting";
                _rttMs = null;
                UpdateState(ReceiverServerState.Listening, $"Listening on RFCOMM ({BluePadProtocol.ServiceUuidString})");
                EmitLog($"Started RFCOMM listener '{BluePadProtocol.ServiceName}' ({BluePadProtocol.ServiceUuidString}).");

                CancellationToken token = _cts.Token;
                _acceptTask = Task.Run(() => AcceptLoopAsync(token), token);
                return true;
            }
            catch (Exception ex)
            {
                _lastError = ex.Message;
                CleanupListener();
                UpdateState(ReceiverServerState.Error, $"Failed to start Bluetooth listener: {ex.Message}");
                EmitLog($"Start error: {ex.Message}");
                return false;
            }
        }
    }

    public void Stop()
    {
        Task? toWait;
        lock (_lifecycleLock)
        {
            if (_state == ReceiverServerState.Stopped) return;
            _cts?.Cancel();
            ReleaseAllInputs();
            CloseActiveClient();
            CleanupListener();
            toWait = _acceptTask;
            _acceptTask = null;
        }

        if (toWait != null)
        {
            try { toWait.Wait(TimeSpan.FromSeconds(1.5)); } catch { /* cancelled */ }
        }

        _connectedName = null;
        _connectedAddress = null;
        _activeModeLabel = "Idle";
        _rttMs = null;
        UpdateState(ReceiverServerState.Stopped, "Stopped");
        EmitLog("RFCOMM receiver stopped cleanly.");
    }

    private async Task AcceptLoopAsync(CancellationToken token)
    {
        while (!token.IsCancellationRequested)
        {
            BluetoothListener? listener;
            lock (_lifecycleLock)
            {
                listener = _listener;
            }
            if (listener == null) break;

            BluetoothClient? client = null;
            try
            {
                client = await Task.Run(listener.AcceptBluetoothClient, token);
                if (token.IsCancellationRequested)
                {
                    client.Dispose();
                    break;
                }

                await HandleClientSessionAsync(client, token);
            }
            catch (OperationCanceledException)
            {
                client?.Dispose();
                break;
            }
            catch (ObjectDisposedException)
            {
                client?.Dispose();
                break;
            }
            catch (Exception ex)
            {
                client?.Dispose();
                if (!token.IsCancellationRequested)
                {
                    _lastError = ex.Message;
                    EmitLog($"Accept error: {ex.Message}");
                    await Task.Delay(750, token).ConfigureAwait(false);
                }
            }
            finally
            {
                ReleaseAllInputs();
                CloseActiveClient();
                _connectedName = null;
                _connectedAddress = null;
                _rttMs = null;
                _activeModeLabel = token.IsCancellationRequested ? "Idle" : "Waiting";
                if (!token.IsCancellationRequested)
                {
                    UpdateState(ReceiverServerState.Listening, "Client disconnected — listening for reconnection");
                }
            }
        }
    }

    private async Task HandleClientSessionAsync(BluetoothClient client, CancellationToken token)
    {
        Stream stream = client.GetStream();
        lock (_lifecycleLock)
        {
            _activeClient = client;
            _activeStream = stream;
        }

        _connectedName = string.IsNullOrWhiteSpace(client.RemoteMachineName) ? "Android Controller" : client.RemoteMachineName;
        _connectedAddress = client.RemoteEndPoint?.Address?.ToString();
        _activeModeLabel = "Connected";
        _lastError = null;
        UpdateState(ReceiverServerState.Connected, $"Connected to {_connectedName}");
        EmitLog($"Accepted RFCOMM connection from {_connectedName} ({_connectedAddress}).");

        // Send server handshake reply immediately
        SendFrame(BluePadProtocol.EncodeHelloHandshake(NextSeq(), Environment.MachineName));

        var decoder = new BluePadProtocol.FrameDecoder();
        byte[] buffer = new byte[512];
        long lastPingSentMs = 0;

        while (!token.IsCancellationRequested && client.Connected)
        {
            // Periodically ping to compute PC-side RTT display too
            long nowMs = _uptimeClock.ElapsedMilliseconds;
            if (nowMs - lastPingSentMs >= 2000)
            {
                lastPingSentMs = nowMs;
                SendFrame(BluePadProtocol.EncodeHeartbeatPing(NextSeq(), unchecked((uint)nowMs)));
            }

            int bytesRead = await stream.ReadAsync(buffer.AsMemory(0, buffer.Length), token).ConfigureAwait(false);
            if (bytesRead <= 0)
            {
                EmitLog("Remote client closed RFCOMM stream.");
                break;
            }

            decoder.Feed(buffer.AsSpan(0, bytesRead), frame =>
            {
                Interlocked.Increment(ref _rxPackets);
                HandleDecodedFrame(frame);
            });
        }
    }

    private void HandleDecodedFrame(DecodedFrame frame)
    {
        switch (frame.Type)
        {
            case BluePadProtocol.TypeHelloHandshake:
                if (BluePadProtocol.TryDecodeHelloHandshake(frame.Payload, out HelloHandshakePayload hello))
                {
                    _connectedName = string.IsNullOrWhiteSpace(hello.DeviceName) ? _connectedName : hello.DeviceName;
                    EmitLog($"Handshake OK from '{_connectedName}' (Protocol v{hello.Version}, caps=0x{hello.Capabilities:X2}).");
                    SendFrame(BluePadProtocol.EncodeStatusAck(NextSeq(), 0));
                    RaiseStatus();
                }
                break;

            case BluePadProtocol.TypeGamepadState:
                if (BluePadProtocol.TryDecodeGamepadState(frame.Payload, out GamepadStatePayload gp))
                {
                    SetModeLabel("Gamepad");
                    _gamepadBackend.ApplyState(gp);
                }
                break;

            case BluePadProtocol.TypeTouchpadEvent:
                if (BluePadProtocol.TryDecodeTouchpadEvent(frame.Payload, out TouchpadEventPayload tp))
                {
                    SetModeLabel("Gamepad (Touchpad)");
                    if (tp.GestureCode == BluePadProtocol.TouchMove && (tp.XOrDx != 0 || tp.YOrDy != 0))
                    {
                        _inputInjector.ApplyMouseEvent(new MouseEventPayload(tp.XOrDx, tp.YOrDy, 0, 0, 0));
                    }
                }
                break;

            case BluePadProtocol.TypeMouseEvent:
                if (BluePadProtocol.TryDecodeMouseEvent(frame.Payload, out MouseEventPayload mouse))
                {
                    SetModeLabel("Mouse");
                    _inputInjector.ApplyMouseEvent(mouse);
                }
                break;

            case BluePadProtocol.TypeKeyboardEvent:
                if (BluePadProtocol.TryDecodeKeyboardEvent(frame.Payload, out KeyboardEventPayload key))
                {
                    SetModeLabel("Keyboard");
                    _inputInjector.ApplyKeyboardEvent(key);
                }
                break;

            case BluePadProtocol.TypeHeartbeatPing:
                if (BluePadProtocol.TryDecodeHeartbeatTimestamp(frame.Payload, out uint pingTs))
                {
                    SendFrame(BluePadProtocol.EncodeHeartbeatPong(NextSeq(), pingTs));
                }
                break;

            case BluePadProtocol.TypeHeartbeatPong:
                if (BluePadProtocol.TryDecodeHeartbeatTimestamp(frame.Payload, out uint echoedTs))
                {
                    uint now = unchecked((uint)_uptimeClock.ElapsedMilliseconds);
                    int rtt = (int)Math.Clamp(now - echoedTs, 0u, 9999u);
                    _rttMs = rtt;
                    RaiseStatus();
                }
                break;

            case BluePadProtocol.TypeReleaseAll:
                ReleaseAllInputs();
                EmitLog("Received RELEASE_ALL safety frame — all inputs cleared.");
                break;
        }
    }

    private void SendFrame(byte[] frame)
    {
        Stream? stream;
        lock (_lifecycleLock)
        {
            stream = _activeStream;
        }
        if (stream == null) return;

        try
        {
            lock (_writeLock)
            {
                stream.Write(frame, 0, frame.Length);
                stream.Flush();
            }
            Interlocked.Increment(ref _txPackets);
        }
        catch
        {
            // Stream closed; session loop will clean up and release inputs.
        }
    }

    private void SetModeLabel(string label)
    {
        if (_activeModeLabel != label)
        {
            _activeModeLabel = label;
            RaiseStatus();
        }
    }

    private void ReleaseAllInputs()
    {
        _gamepadBackend.ReleaseAll();
        _inputInjector.ReleaseAll();
    }

    private void CloseActiveClient()
    {
        lock (_lifecycleLock)
        {
            try { _activeStream?.Dispose(); } catch { }
            try { _activeClient?.Dispose(); } catch { }
            _activeStream = null;
            _activeClient = null;
        }
    }

    private void CleanupListener()
    {
        try { _listener?.Stop(); } catch { }
        _listener = null;
    }

    private byte NextSeq() => unchecked((byte)Interlocked.Increment(ref _seqCounter));

    private void UpdateState(ReceiverServerState state, string text)
    {
        _state = state;
        _statusText = text;
        RaiseStatus();
    }

    private void RaiseStatus() => StatusChanged?.Invoke(this, CurrentSnapshot);

    private void EmitLog(string message) =>
        LogMessage?.Invoke(this, $"[{DateTime.Now:HH:mm:ss}] {message}");

    public void Dispose()
    {
        Stop();
        _cts?.Dispose();
    }
}
