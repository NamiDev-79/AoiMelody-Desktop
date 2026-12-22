$ErrorActionPreference = 'SilentlyContinue'
[Console]::InputEncoding = [System.Text.Encoding]::UTF8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

Add-Type -TypeDefinition @"
using System;
using System.Collections.Concurrent;
using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading;

public static class AoiNativeBridge {
    private const int WH_KEYBOARD_LL = 13;
    private const int WM_KEYDOWN = 0x0100;
    private const int WM_SYSKEYDOWN = 0x0104;

    private const int VK_MEDIA_NEXT_TRACK = 0xB0;
    private const int VK_MEDIA_PREV_TRACK = 0xB1;
    private const int VK_MEDIA_STOP = 0xB2;
    private const int VK_MEDIA_PLAY_PAUSE = 0xB3;
    private const int VK_MEDIA_PLAY = 0xFA;
    private const int VK_MEDIA_PAUSE = 0xFB;

    [StructLayout(LayoutKind.Sequential)]
    private struct KBDLLHOOKSTRUCT {
        public uint vkCode;
        public uint scanCode;
        public uint flags;
        public uint time;
        public IntPtr dwExtraInfo;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct MSG {
        public IntPtr hwnd;
        public uint message;
        public IntPtr wParam;
        public IntPtr lParam;
        public uint time;
        public int ptX;
        public int ptY;
    }

    private delegate IntPtr LowLevelKeyboardProc(int nCode, IntPtr wParam, IntPtr lParam);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern IntPtr SetWindowsHookEx(int idHook, LowLevelKeyboardProc lpfn, IntPtr hMod, uint dwThreadId);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern bool UnhookWindowsHookEx(IntPtr hhk);

    [DllImport("user32.dll")]
    private static extern IntPtr CallNextHookEx(IntPtr hhk, int nCode, IntPtr wParam, IntPtr lParam);

    [DllImport("kernel32.dll", CharSet = CharSet.Auto, SetLastError = true)]
    private static extern IntPtr GetModuleHandle(string lpModuleName);

    [DllImport("user32.dll")]
    private static extern int GetMessage(out MSG lpMsg, IntPtr hWnd, uint wMsgFilterMin, uint wMsgFilterMax);

    [DllImport("user32.dll")]
    private static extern bool TranslateMessage(ref MSG lpMsg);

    [DllImport("user32.dll")]
    private static extern IntPtr DispatchMessage(ref MSG lpMsg);

    private static IntPtr _hookId = IntPtr.Zero;
    private static LowLevelKeyboardProc _hookProc;
    private static readonly object _emitLock = new object();
    private static long _lastHookTicks = 0;

    public static readonly ConcurrentQueue<string> StdinQueue = new ConcurrentQueue<string>();
    public static volatile bool Running = true;

    public static void Emit(string cmd, bool fromHook) {
        lock (_emitLock) {
            long now = Environment.TickCount;
            if (fromHook) {
                _lastHookTicks = now;
            } else {
                long diff = unchecked(now - _lastHookTicks);
                if (diff >= 0 && diff < 350) return;
            }
            Console.Out.WriteLine(cmd);
            Console.Out.Flush();
        }
    }

    private static IntPtr HookCallback(int nCode, IntPtr wParam, IntPtr lParam) {
        if (nCode >= 0 && (wParam == (IntPtr)WM_KEYDOWN || wParam == (IntPtr)WM_SYSKEYDOWN)) {
            var info = (KBDLLHOOKSTRUCT)Marshal.PtrToStructure(lParam, typeof(KBDLLHOOKSTRUCT));
            switch ((int)info.vkCode) {
                case VK_MEDIA_PLAY_PAUSE: Emit("toggle", true); break;
                case VK_MEDIA_PLAY: Emit("play", true); break;
                case VK_MEDIA_PAUSE: Emit("pause", true); break;
                case VK_MEDIA_STOP: Emit("stop", true); break;
                case VK_MEDIA_NEXT_TRACK: Emit("next", true); break;
                case VK_MEDIA_PREV_TRACK: Emit("previous", true); break;
            }
        }
        return CallNextHookEx(_hookId, nCode, wParam, lParam);
    }

    public static void Start() {
        var hookThread = new Thread(() => {
            _hookProc = HookCallback;
            using (var curProc = Process.GetCurrentProcess())
            using (var curMod = curProc.MainModule) {
                _hookId = SetWindowsHookEx(WH_KEYBOARD_LL, _hookProc, GetModuleHandle(curMod != null ? curMod.ModuleName : null), 0);
            }
            MSG msg;
            while (Running && GetMessage(out msg, IntPtr.Zero, 0, 0) > 0) {
                TranslateMessage(ref msg);
                DispatchMessage(ref msg);
            }
            if (_hookId != IntPtr.Zero) UnhookWindowsHookEx(_hookId);
        });
        hookThread.IsBackground = true;
        hookThread.SetApartmentState(ApartmentState.STA);
        hookThread.Start();

        var stdinThread = new Thread(() => {
            try {
                string line;
                while ((line = Console.In.ReadLine()) != null) {
                    if (line == "QUIT") break;
                    StdinQueue.Enqueue(line);
                }
            } catch {
            } finally {
                Running = false;
            }
        });
        stdinThread.IsBackground = true;
        stdinThread.Start();
    }
}
"@

[AoiNativeBridge]::Start()

$smtc = $null
$player = $null
try {
    [Windows.Media.Playback.MediaPlayer, Windows.Media.Playback, ContentType = WindowsRuntime] | Out-Null
    [Windows.Media.SystemMediaTransportControls, Windows.Media, ContentType = WindowsRuntime] | Out-Null
    [Windows.Media.MediaPlaybackStatus, Windows.Media, ContentType = WindowsRuntime] | Out-Null
    [Windows.Media.MediaPlaybackType, Windows.Media, ContentType = WindowsRuntime] | Out-Null
    [Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime] | Out-Null
    [Windows.Storage.Streams.RandomAccessStreamReference, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null

    $player = New-Object Windows.Media.Playback.MediaPlayer
    $player.CommandManager.IsEnabled = $false
    $smtc = $player.SystemMediaTransportControls
    $smtc.IsEnabled = $true
    $smtc.IsPlayEnabled = $true
    $smtc.IsPauseEnabled = $true
    $smtc.IsNextEnabled = $true
    $smtc.IsPreviousEnabled = $true
    $smtc.IsStopEnabled = $true
    $smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus]::Stopped

    Register-ObjectEvent -InputObject $smtc -EventName ButtonPressed -SourceIdentifier "SmtcBtn" | Out-Null
} catch {
    $smtc = $null
}

while ([AoiNativeBridge]::Running) {
    $ev = Get-Event -SourceIdentifier "SmtcBtn" -ErrorAction SilentlyContinue
    while ($ev -ne $null) {
        $btn = $ev.SourceEventArgs.Button.ToString()
        Remove-Event -EventIdentifier $ev.EventIdentifier -ErrorAction SilentlyContinue
        switch ($btn) {
            "Play" { [AoiNativeBridge]::Emit("play", $false) }
            "Pause" { [AoiNativeBridge]::Emit("pause", $false) }
            "Stop" { [AoiNativeBridge]::Emit("stop", $false) }
            "Next" { [AoiNativeBridge]::Emit("next", $false) }
            "Previous" { [AoiNativeBridge]::Emit("previous", $false) }
        }
        $ev = Get-Event -SourceIdentifier "SmtcBtn" -ErrorAction SilentlyContinue
    }

    $line = $null
    while ([AoiNativeBridge]::StdinQueue.TryDequeue([ref]$line)) {
        if ($smtc -eq $null) { continue }
        if ($line.StartsWith("STATUS:")) {
            $st = $line.Substring(7)
            switch ($st) {
                "Playing" { $smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus]::Playing }
                "Paused"  { $smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus]::Paused }
                "Closed"  { $smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus]::Closed }
                default   { $smtc.PlaybackStatus = [Windows.Media.MediaPlaybackStatus]::Stopped }
            }
        } elseif ($line.StartsWith("META:")) {
            $parts = $line.Substring(5).Split("`t")
            $title = if ($parts.Length -gt 0) { $parts[0] } else { "" }
            $artist = if ($parts.Length -gt 1) { $parts[1] } else { "" }
            $album = if ($parts.Length -gt 2) { $parts[2] } else { "" }
            $artPath = if ($parts.Length -gt 3) { $parts[3] } else { "" }
            try {
                $updater = $smtc.DisplayUpdater
                $updater.Type = [Windows.Media.MediaPlaybackType]::Music
                $updater.MusicProperties.Title = $title
                $updater.MusicProperties.Artist = $artist
                $updater.MusicProperties.AlbumTitle = $album
                if (-not [string]::IsNullOrWhiteSpace($artPath) -and (Test-Path -LiteralPath $artPath)) {
                    $op = [Windows.Storage.StorageFile]::GetFileFromPathAsync($artPath)
                    while ($op.Status -eq 'Started') { Start-Sleep -Milliseconds 10 }
                    if ($op.Status -eq 'Completed') {
                        $updater.Thumbnail = [Windows.Storage.Streams.RandomAccessStreamReference]::CreateFromFile($op.GetResults())
                    }
                } else {
                    $updater.Thumbnail = $null
                }
                $updater.Update()
            } catch {}
        }
    }

    Start-Sleep -Milliseconds 100
}

if ($player -ne $null) { $player.Dispose() }
