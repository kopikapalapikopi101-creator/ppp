using System.ComponentModel;
using System.Drawing;
using System.IO;
using System.Windows;
using System.Windows.Forms;

namespace BluePad.Receiver.Wpf;

public partial class MainWindow : Window
{
    private readonly MainViewModel _viewModel;
    private readonly NotifyIcon _trayIcon;
    private readonly Icon? _customTrayIcon;

    public MainWindow()
    {
        InitializeComponent();
        _viewModel = new MainViewModel();
        DataContext = _viewModel;

        _customTrayIcon = TryLoadAppIcon();
        _trayIcon = new NotifyIcon
        {
            Text = "BluePad Receiver",
            Icon = _customTrayIcon ?? SystemIcons.Application,
            Visible = false,
            ContextMenuStrip = BuildTrayMenu()
        };
        _trayIcon.DoubleClick += (_, _) => RestoreFromTray();
    }

    private static Icon? TryLoadAppIcon()
    {
        try
        {
            var info = System.Windows.Application.GetResourceStream(
                new Uri("pack://application:,,,/Assets/bluepad.ico"));
            if (info?.Stream != null)
            {
                using Stream stream = info.Stream;
                return new Icon(stream);
            }
        }
        catch
        {
            // Fallback gracefully to system application icon
        }
        return null;
    }

    private ContextMenuStrip BuildTrayMenu()
    {
        var menu = new ContextMenuStrip();
        menu.Items.Add("Open BluePad Receiver", null, (_, _) => RestoreFromTray());
        menu.Items.Add("Start Receiver", null, (_, _) => _viewModel.StartReceiver());
        menu.Items.Add("Stop Receiver", null, (_, _) => _viewModel.StopReceiver());
        menu.Items.Add("Release All Inputs", null, (_, _) => _viewModel.ReleaseAll());
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add("Exit", null, (_, _) => Close());
        return menu;
    }

    private void OnHideToTrayClick(object sender, RoutedEventArgs e)
    {
        Hide();
        _trayIcon.Visible = true;
        _trayIcon.ShowBalloonTip(1500, "BluePad Receiver", "Running in the system tray.", ToolTipIcon.Info);
    }

    private void RestoreFromTray()
    {
        Show();
        WindowState = WindowState.Normal;
        Activate();
        _trayIcon.Visible = false;
    }

    protected override void OnClosing(CancelEventArgs e)
    {
        _trayIcon.Visible = false;
        _trayIcon.Dispose();
        _customTrayIcon?.Dispose();
        _viewModel.Dispose();
        base.OnClosing(e);
    }
}
