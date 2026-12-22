using System.Collections.ObjectModel;
using System.ComponentModel;
using System.Diagnostics;
using System.Runtime.CompilerServices;
using System.Windows;
using BluePad.Bluetooth;
using BluePad.Input;
using BluePad.Protocol;

namespace BluePad.Receiver.Wpf;

public sealed class MainViewModel : INotifyPropertyChanged, IDisposable
{
    private readonly IVirtualGamepadBackend _gamepadBackend;
    private readonly Win32InputInjector _inputInjector;
    private readonly RfcommServer _server;

    private string _serverStatusText = "Stopped";
    private string _serverBadgeText = "OFFLINE";
    private string _connectedDeviceText = "No device connected";
    private string _activeModeText = "Idle";
    private string _rttText = "— ms";
    private string _packetsText = "RX 0  •  TX 0";
    private string _lastInputActivity = "Waiting for Bluetooth input...";
    private string _driverBackendName = "";
    private string _driverBackendDescription = "";
    private string _driverBadgeText = "SAFE NO-DRIVER";
    private string _luminalVgBusStatus = "Checking...";
    private bool _luminalVgBusInstalled;
    private string _legacyViGEmBusStatus = "Checking...";
    private bool _legacyViGEmBusInstalled;
    private string _driverRecommendationText = "";
    private string _driverLastCheckedText = "";
    private string _toastMessage = "";

    private bool _isServerRunning;
    private bool _injectionEnabled = true;
    private bool _startWithWindows;

    // Live gamepad tester state
    private double _leftStickCanvasX = 48;
    private double _leftStickCanvasY = 48;
    private double _rightStickCanvasX = 48;
    private double _rightStickCanvasY = 48;
    private double _l2Percent;
    private double _r2Percent;
    private string _l2Label = "0%";
    private string _r2Label = "0%";
    private string _activeButtonsSummary = "None";
    private string _stickCoordsSummary = "L(0.00, 0.00)  R(0.00, 0.00)";

    // All 16 button LED flags
    private bool _btnA, _btnB, _btnX, _btnY;
    private bool _btnL1, _btnR1, _btnSelect, _btnStart;
    private bool _btnL3, _btnR3, _btnGuide, _btnTouchpad;
    private bool _btnDPadUp, _btnDPadDown, _btnDPadLeft, _btnDPadRight;

    public event PropertyChangedEventHandler? PropertyChanged;

    public ObservableCollection<string> LogLines { get; } = new();

    public RelayCommand StartReceiverCommand { get; }
    public RelayCommand StopReceiverCommand { get; }
    public RelayCommand ReleaseAllCommand { get; }
    public RelayCommand ClearLogCommand { get; }
    public RelayCommand CopyLogCommand { get; }
    public RelayCommand CopyUuidCommand { get; }
    public RelayCommand RefreshDriversCommand { get; }
    public RelayCommand OpenLuminalUrlCommand { get; }

    public string ServiceUuidText => BluePadProtocol.ServiceUuidString;
    public string OfficialLuminalUrl => DriverDetectionReport.OfficialLuminalVgBusUrl;

    public MainViewModel()
    {
        _gamepadBackend = new NoDriverSafeBackend();
        _gamepadBackend.TryInitialize(out string statusMsg);
        _driverBackendName = _gamepadBackend.DisplayName;
        _driverBackendDescription = statusMsg;

        _inputInjector = new Win32InputInjector { InjectionEnabled = _injectionEnabled };
        _server = new RfcommServer(_gamepadBackend, _inputInjector);

        _startWithWindows = StartupHelper.IsEnabled();

        _gamepadBackend.StateUpdated += OnGamepadStateUpdated;
        _inputInjector.InputActivity += OnInputActivity;
        _server.StatusChanged += OnServerStatusChanged;
        _server.LogMessage += OnServerLogMessage;

        StartReceiverCommand = new RelayCommand(StartReceiver, () => !_isServerRunning);
        StopReceiverCommand = new RelayCommand(StopReceiver, () => _isServerRunning);
        ReleaseAllCommand = new RelayCommand(ReleaseAll);
        ClearLogCommand = new RelayCommand(() => LogLines.Clear());
        CopyLogCommand = new RelayCommand(CopyLogToClipboard);
        CopyUuidCommand = new RelayCommand(CopyUuidToClipboard);
        RefreshDriversCommand = new RelayCommand(RefreshDriverStatus);
        OpenLuminalUrlCommand = new RelayCommand(OpenOfficialLuminalPage);

        RefreshDriverStatus();
        AddLog($"BluePad Receiver ready — {_driverBackendName}");
        AddLog($"RFCOMM Service UUID: {BluePadProtocol.ServiceUuidString}");
    }

    public string ServerStatusText { get => _serverStatusText; private set => SetField(ref _serverStatusText, value); }
    public string ServerBadgeText { get => _serverBadgeText; private set => SetField(ref _serverBadgeText, value); }
    public string ConnectedDeviceText { get => _connectedDeviceText; private set => SetField(ref _connectedDeviceText, value); }
    public string ActiveModeText { get => _activeModeText; private set => SetField(ref _activeModeText, value); }
    public string RttText { get => _rttText; private set => SetField(ref _rttText, value); }
    public string PacketsText { get => _packetsText; private set => SetField(ref _packetsText, value); }
    public string LastInputActivity { get => _lastInputActivity; private set => SetField(ref _lastInputActivity, value); }
    public string DriverBackendName { get => _driverBackendName; private set => SetField(ref _driverBackendName, value); }
    public string DriverBackendDescription { get => _driverBackendDescription; private set => SetField(ref _driverBackendDescription, value); }
    public string DriverBadgeText { get => _driverBadgeText; private set => SetField(ref _driverBadgeText, value); }
    public string LuminalVgBusStatus { get => _luminalVgBusStatus; private set => SetField(ref _luminalVgBusStatus, value); }
    public bool LuminalVgBusInstalled { get => _luminalVgBusInstalled; private set => SetField(ref _luminalVgBusInstalled, value); }
    public string LegacyViGEmBusStatus { get => _legacyViGEmBusStatus; private set => SetField(ref _legacyViGEmBusStatus, value); }
    public bool LegacyViGEmBusInstalled { get => _legacyViGEmBusInstalled; private set => SetField(ref _legacyViGEmBusInstalled, value); }
    public string DriverRecommendationText { get => _driverRecommendationText; private set => SetField(ref _driverRecommendationText, value); }
    public string DriverLastCheckedText { get => _driverLastCheckedText; private set => SetField(ref _driverLastCheckedText, value); }
    public string ToastMessage { get => _toastMessage; private set => SetField(ref _toastMessage, value); }

    public double LeftStickCanvasX { get => _leftStickCanvasX; private set => SetField(ref _leftStickCanvasX, value); }
    public double LeftStickCanvasY { get => _leftStickCanvasY; private set => SetField(ref _leftStickCanvasY, value); }
    public double RightStickCanvasX { get => _rightStickCanvasX; private set => SetField(ref _rightStickCanvasX, value); }
    public double RightStickCanvasY { get => _rightStickCanvasY; private set => SetField(ref _rightStickCanvasY, value); }
    public double L2Percent { get => _l2Percent; private set => SetField(ref _l2Percent, value); }
    public double R2Percent { get => _r2Percent; private set => SetField(ref _r2Percent, value); }
    public string L2Label { get => _l2Label; private set => SetField(ref _l2Label, value); }
    public string R2Label { get => _r2Label; private set => SetField(ref _r2Label, value); }
    public string ActiveButtonsSummary { get => _activeButtonsSummary; private set => SetField(ref _activeButtonsSummary, value); }
    public string StickCoordsSummary { get => _stickCoordsSummary; private set => SetField(ref _stickCoordsSummary, value); }

    public bool BtnA { get => _btnA; private set => SetField(ref _btnA, value); }
    public bool BtnB { get => _btnB; private set => SetField(ref _btnB, value); }
    public bool BtnX { get => _btnX; private set => SetField(ref _btnX, value); }
    public bool BtnY { get => _btnY; private set => SetField(ref _btnY, value); }
    public bool BtnL1 { get => _btnL1; private set => SetField(ref _btnL1, value); }
    public bool BtnR1 { get => _btnR1; private set => SetField(ref _btnR1, value); }
    public bool BtnSelect { get => _btnSelect; private set => SetField(ref _btnSelect, value); }
    public bool BtnStart { get => _btnStart; private set => SetField(ref _btnStart, value); }
    public bool BtnL3 { get => _btnL3; private set => SetField(ref _btnL3, value); }
    public bool BtnR3 { get => _btnR3; private set => SetField(ref _btnR3, value); }
    public bool BtnGuide { get => _btnGuide; private set => SetField(ref _btnGuide, value); }
    public bool BtnTouchpad { get => _btnTouchpad; private set => SetField(ref _btnTouchpad, value); }
    public bool BtnDPadUp { get => _btnDPadUp; private set => SetField(ref _btnDPadUp, value); }
    public bool BtnDPadDown { get => _btnDPadDown; private set => SetField(ref _btnDPadDown, value); }
    public bool BtnDPadLeft { get => _btnDPadLeft; private set => SetField(ref _btnDPadLeft, value); }
    public bool BtnDPadRight { get => _btnDPadRight; private set => SetField(ref _btnDPadRight, value); }

    public bool IsServerRunning
    {
        get => _isServerRunning;
        private set
        {
            if (SetField(ref _isServerRunning, value))
            {
                StartReceiverCommand.RaiseCanExecuteChanged();
                StopReceiverCommand.RaiseCanExecuteChanged();
            }
        }
    }

    public bool InjectionEnabled
    {
        get => _injectionEnabled;
        set
        {
            if (SetField(ref _injectionEnabled, value))
            {
                _inputInjector.InjectionEnabled = value;
                if (!value) _inputInjector.ReleaseAll();
                AddLog(value ? "Win32 SendInput Mouse/Keyboard injection enabled." : "Win32 SendInput injection paused (tester only).");
            }
        }
    }

    public bool StartWithWindows
    {
        get => _startWithWindows;
        set
        {
            if (SetField(ref _startWithWindows, value))
            {
                bool ok = StartupHelper.SetEnabled(value);
                AddLog(ok
                    ? (value ? "Enabled Start with Windows." : "Disabled Start with Windows.")
                    : "Could not update Windows Startup registry key.");
            }
        }
    }

    public void StartReceiver()
    {
        bool ok = _server.Start();
        IsServerRunning = ok;
    }

    public void StopReceiver()
    {
        _server.Stop();
        IsServerRunning = false;
    }

    public void ReleaseAll()
    {
        _gamepadBackend.ReleaseAll();
        _inputInjector.ReleaseAll();
        AddLog("Manually released all held inputs.");
        SetToast("All held inputs released.");
    }

    public void RefreshDriverStatus()
    {
        DriverDetectionReport report = DriverDetector.Scan();
        LuminalVgBusInstalled = report.LuminalVgBusInstalled;
        LuminalVgBusStatus = report.LuminalVgBusDetail;
        LegacyViGEmBusInstalled = report.LegacyViGEmBusInstalled;
        LegacyViGEmBusStatus = report.LegacyViGEmBusDetail;
        DriverBadgeText = report.SummaryBadge;
        DriverRecommendationText = report.RecommendedAction;
        DriverLastCheckedText = $"Last scanned: {report.CheckedAt:HH:mm:ss}";
        AddLog($"Driver scan complete: {report.SummaryBadge} (LuminalVGBus={report.LuminalVgBusInstalled}, LegacyViGEmBus={report.LegacyViGEmBusInstalled})");
    }

    private void OpenOfficialLuminalPage()
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = OfficialLuminalUrl,
                UseShellExecute = true
            });
            AddLog($"Opened official LuminalVGBus page: {OfficialLuminalUrl}");
        }
        catch (Exception ex)
        {
            AddLog($"Could not open browser: {ex.Message}");
            SetToast("Unable to launch default browser.");
        }
    }

    private void CopyUuidToClipboard()
    {
        try
        {
            System.Windows.Clipboard.SetText(ServiceUuidText);
            SetToast("Service UUID copied to clipboard.");
        }
        catch (Exception ex)
        {
            AddLog($"Clipboard copy failed: {ex.Message}");
        }
    }

    private void CopyLogToClipboard()
    {
        try
        {
            System.Windows.Clipboard.SetText(string.Join(Environment.NewLine, LogLines));
            SetToast("Diagnostics log copied to clipboard.");
        }
        catch (Exception ex)
        {
            AddLog($"Clipboard copy failed: {ex.Message}");
        }
    }

    private void SetToast(string message)
    {
        ToastMessage = message;
        Task.Run(async () =>
        {
            await Task.Delay(2600);
            Dispatch(() =>
            {
                if (ToastMessage == message) ToastMessage = "";
            });
        });
    }

    private void OnServerStatusChanged(object? sender, ReceiverStatusSnapshot snap)
    {
        Dispatch(() =>
        {
            ServerStatusText = snap.StatusText;
            ActiveModeText = snap.ActiveModeLabel;
            RttText = snap.RttMs.HasValue ? $"{snap.RttMs.Value} ms" : "— ms";
            PacketsText = $"RX {snap.RxPackets}  •  TX {snap.TxPackets}";
            ConnectedDeviceText = string.IsNullOrWhiteSpace(snap.ConnectedDeviceName)
                ? "No device connected"
                : $"{snap.ConnectedDeviceName} ({snap.ConnectedDeviceAddress ?? "RFCOMM"})";

            switch (snap.State)
            {
                case ReceiverServerState.Connected:
                    ServerBadgeText = "CONNECTED";
                    IsServerRunning = true;
                    break;
                case ReceiverServerState.Listening:
                    ServerBadgeText = "LISTENING";
                    IsServerRunning = true;
                    break;
                case ReceiverServerState.Error:
                    ServerBadgeText = "ERROR";
                    IsServerRunning = false;
                    break;
                default:
                    ServerBadgeText = "OFFLINE";
                    IsServerRunning = false;
                    break;
            }
        });
    }

    private void OnGamepadStateUpdated(object? sender, GamepadStatePayload gp)
    {
        Dispatch(() =>
        {
            double lx = gp.LeftX / 32767.0;
            double ly = gp.LeftY / 32767.0;
            double rx = gp.RightX / 32767.0;
            double ry = gp.RightY / 32767.0;

            LeftStickCanvasX = 48.0 + (lx * 38.0);
            LeftStickCanvasY = 48.0 + (ly * 38.0);
            RightStickCanvasX = 48.0 + (rx * 38.0);
            RightStickCanvasY = 48.0 + (ry * 38.0);

            double l2 = (gp.L2 / 255.0) * 100.0;
            double r2 = (gp.R2 / 255.0) * 100.0;
            L2Percent = l2;
            R2Percent = r2;
            L2Label = $"{l2:F0}%";
            R2Label = $"{r2:F0}%";

            StickCoordsSummary = $"L({lx:F2}, {ly:F2})  R({rx:F2}, {ry:F2})";
            ushort m = gp.ButtonsMask;

            BtnA = (m & BluePadProtocol.BtnACross) != 0;
            BtnB = (m & BluePadProtocol.BtnBCircle) != 0;
            BtnX = (m & BluePadProtocol.BtnXSquare) != 0;
            BtnY = (m & BluePadProtocol.BtnYTriangle) != 0;
            BtnL1 = (m & BluePadProtocol.BtnL1Lb) != 0;
            BtnR1 = (m & BluePadProtocol.BtnR1Rb) != 0;
            BtnSelect = (m & BluePadProtocol.BtnSelectBack) != 0;
            BtnStart = (m & BluePadProtocol.BtnStartMenu) != 0;
            BtnL3 = (m & BluePadProtocol.BtnL3) != 0;
            BtnR3 = (m & BluePadProtocol.BtnR3) != 0;
            BtnGuide = (m & BluePadProtocol.BtnGuideBluePad) != 0;
            BtnDPadUp = (m & BluePadProtocol.BtnDPadUp) != 0;
            BtnDPadDown = (m & BluePadProtocol.BtnDPadDown) != 0;
            BtnDPadLeft = (m & BluePadProtocol.BtnDPadLeft) != 0;
            BtnDPadRight = (m & BluePadProtocol.BtnDPadRight) != 0;
            BtnTouchpad = (m & BluePadProtocol.BtnTouchpadClick) != 0;

            ActiveButtonsSummary = FormatButtons(m);
        });
    }

    private void OnInputActivity(object? sender, string summary) =>
        Dispatch(() => LastInputActivity = summary);

    private void OnServerLogMessage(object? sender, string line) =>
        Dispatch(() => AddLog(line));

    private void AddLog(string line)
    {
        LogLines.Insert(0, line);
        while (LogLines.Count > 100)
        {
            LogLines.RemoveAt(LogLines.Count - 1);
        }
    }

    private static string FormatButtons(ushort mask)
    {
        if (mask == 0) return "None";
        var names = new List<string>(8);
        if ((mask & BluePadProtocol.BtnACross) != 0) names.Add("A/✕");
        if ((mask & BluePadProtocol.BtnBCircle) != 0) names.Add("B/○");
        if ((mask & BluePadProtocol.BtnXSquare) != 0) names.Add("X/□");
        if ((mask & BluePadProtocol.BtnYTriangle) != 0) names.Add("Y/△");
        if ((mask & BluePadProtocol.BtnL1Lb) != 0) names.Add("L1");
        if ((mask & BluePadProtocol.BtnR1Rb) != 0) names.Add("R1");
        if ((mask & BluePadProtocol.BtnSelectBack) != 0) names.Add("Select");
        if ((mask & BluePadProtocol.BtnStartMenu) != 0) names.Add("Start");
        if ((mask & BluePadProtocol.BtnL3) != 0) names.Add("L3");
        if ((mask & BluePadProtocol.BtnR3) != 0) names.Add("R3");
        if ((mask & BluePadProtocol.BtnGuideBluePad) != 0) names.Add("Guide");
        if ((mask & BluePadProtocol.BtnDPadUp) != 0) names.Add("Up");
        if ((mask & BluePadProtocol.BtnDPadDown) != 0) names.Add("Down");
        if ((mask & BluePadProtocol.BtnDPadLeft) != 0) names.Add("Left");
        if ((mask & BluePadProtocol.BtnDPadRight) != 0) names.Add("Right");
        if ((mask & BluePadProtocol.BtnTouchpadClick) != 0) names.Add("Pad");
        return string.Join(" + ", names);
    }

    private static void Dispatch(Action action)
    {
        var disp = System.Windows.Application.Current?.Dispatcher;
        if (disp == null || disp.CheckAccess())
        {
            action();
        }
        else
        {
            disp.BeginInvoke(action);
        }
    }

    private bool SetField<T>(ref T field, T value, [CallerMemberName] string? name = null)
    {
        if (EqualityComparer<T>.Default.Equals(field, value)) return false;
        field = value;
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(name));
        return true;
    }

    public void Dispose()
    {
        _gamepadBackend.StateUpdated -= OnGamepadStateUpdated;
        _inputInjector.InputActivity -= OnInputActivity;
        _server.StatusChanged -= OnServerStatusChanged;
        _server.LogMessage -= OnServerLogMessage;
        _server.Dispose();
        _inputInjector.Dispose();
        _gamepadBackend.Dispose();
    }
}
