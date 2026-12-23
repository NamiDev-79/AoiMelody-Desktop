// Puente nativo de AoiMelody: controles multimedia de Windows, teclas globales y modo juego.
// Se compila con compilar.ps1 (el compilador de C# viene con Windows) y sustituye a aoi_smtc.ps1.
// Entrada (una orden por línea):  META:título\tartista\tálbum\tportada · STATUS:Playing|Paused|Stopped · LOW:1|0 · KEYS:1|0 (atajos del modo Gaming) · TRIM · QUIT
// Salida: play pause toggle stop next previous volume+ volume- bar · game:0 (nada a pantalla completa) game:1 (en otra pantalla) game:2 (tapa la app)
using System;
using System.Collections.Concurrent;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Runtime.InteropServices.WindowsRuntime;
using System.Text;
using System.Threading;
using Windows.Media;
using Windows.Storage;
using Windows.Storage.Streams;

[assembly: AssemblyTitle("AoiMelody")]
[assembly: AssemblyProduct("AoiMelody")]
[assembly: AssemblyDescription("Controles multimedia de AoiMelody")]
[assembly: AssemblyVersion("1.0.0.0")]

[ComImport, Guid("ddb0472d-c911-4a1f-86d9-dc3d71a95f5a"), InterfaceType(ComInterfaceType.InterfaceIsIInspectable)]
interface ISmtcInterop { SystemMediaTransportControls GetForWindow(IntPtr window, [In] ref Guid iid); }

static class AoiBridge {
    [StructLayout(LayoutKind.Sequential)] struct MSG { public IntPtr hwnd; public uint message; public IntPtr wParam, lParam; public uint time; public int x, y; }
    [StructLayout(LayoutKind.Sequential)] struct RECT { public int L, T, R, B; }
    [StructLayout(LayoutKind.Sequential)] struct MONITORINFO { public int size; public RECT monitor, work; public uint flags; }
    [StructLayout(LayoutKind.Sequential)] struct THROTTLE { public uint version, control, state; }
    delegate IntPtr HookProc(int code, IntPtr w, IntPtr l);
    delegate bool EnumProc(IntPtr h, IntPtr l);

    [DllImport("user32.dll")] static extern IntPtr SetWindowsHookEx(int id, HookProc p, IntPtr mod, uint thread);
    [DllImport("user32.dll")] static extern bool UnhookWindowsHookEx(IntPtr h);
    [DllImport("user32.dll")] static extern IntPtr CallNextHookEx(IntPtr h, int code, IntPtr w, IntPtr l);
    [DllImport("user32.dll")] static extern int GetMessage(out MSG m, IntPtr h, uint a, uint b);
    [DllImport("user32.dll")] static extern bool TranslateMessage(ref MSG m);
    [DllImport("user32.dll")] static extern IntPtr DispatchMessage(ref MSG m);
    [DllImport("user32.dll")] static extern bool PostThreadMessage(uint thread, uint msg, IntPtr w, IntPtr l);
    [DllImport("user32.dll")] static extern IntPtr SetTimer(IntPtr h, IntPtr id, uint ms, IntPtr p);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] static extern IntPtr CreateWindowEx(uint ex, string cls, string name, uint style, int x, int y, int w, int h, IntPtr parent, IntPtr menu, IntPtr inst, IntPtr p);
    [DllImport("user32.dll")] static extern bool RegisterHotKey(IntPtr h, int id, uint mods, uint vk);
    [DllImport("user32.dll")] static extern bool UnregisterHotKey(IntPtr h, int id);
    [DllImport("user32.dll")] static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
    [DllImport("user32.dll")] static extern bool GetWindowRect(IntPtr h, out RECT r);
    [DllImport("user32.dll")] static extern bool IsZoomed(IntPtr h);
    [DllImport("user32.dll")] static extern bool IsIconic(IntPtr h);
    [DllImport("user32.dll")] static extern bool IsWindowVisible(IntPtr h);
    [DllImport("user32.dll")] static extern bool EnumWindows(EnumProc p, IntPtr l);
    [DllImport("user32.dll")] static extern IntPtr MonitorFromWindow(IntPtr h, uint flags);
    [DllImport("user32.dll")] static extern bool GetMonitorInfo(IntPtr m, ref MONITORINFO i);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] static extern int GetClassName(IntPtr h, StringBuilder s, int n);
    [DllImport("user32.dll")] static extern bool SetProcessDPIAware();
    [DllImport("shell32.dll")] static extern int SHQueryUserNotificationState(out int state);
    [DllImport("kernel32.dll")] static extern uint GetCurrentThreadId();
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode)] static extern IntPtr GetModuleHandle(string n);
    [DllImport("kernel32.dll")] static extern IntPtr OpenProcess(uint access, bool inherit, uint pid);
    [DllImport("kernel32.dll")] static extern IntPtr GetCurrentProcess();
    [DllImport("kernel32.dll")] static extern bool SetPriorityClass(IntPtr h, uint cls);
    [DllImport("kernel32.dll")] static extern bool SetProcessInformation(IntPtr h, int cls, ref THROTTLE info, int size);
    [DllImport("kernel32.dll")] static extern bool SetProcessInformation(IntPtr h, int cls, ref uint info, int size);
    [DllImport("psapi.dll")] static extern bool EmptyWorkingSet(IntPtr h);

    const uint WM_TIMER = 0x113, WM_QUIT = 0x12, WM_LINE = 0x8001, WM_HOTKEY = 0x312;

    static readonly ConcurrentQueue<string> lines = new ConcurrentQueue<string>();
    static readonly object outLock = new object();
    static StreamWriter output;
    static uint parent;
    static IntPtr parentHandle, hook;
    static HookProc hookProc;
    static int lastHook = Environment.TickCount - 10000;
    static SystemMediaTransportControls smtc;
    static int lastGame = -1;

    static void Emit(string s, bool fromHook) {
        lock (outLock) {
            // Windows avisa dos veces de la misma tecla (gancho y SMTC): la segunda se descarta
            if (fromHook) lastHook = Environment.TickCount;
            else if (unchecked(Environment.TickCount - lastHook) < 350) return;
            Write(s);
        }
    }
    static void Write(string s) { lock (outLock) { try { output.WriteLine(s); output.Flush(); } catch { Environment.Exit(0); } } }

    static IntPtr OnKey(int code, IntPtr w, IntPtr l) {
        if (code >= 0 && (w == (IntPtr)0x100 || w == (IntPtr)0x104)) {
            switch (Marshal.ReadInt32(l)) {
                case 0xB3: Emit("toggle", true); break;
                case 0xFA: Emit("play", true); break;
                case 0xFB: Emit("pause", true); break;
                case 0xB2: Emit("stop", true); break;
                case 0xB0: Emit("next", true); break;
                case 0xB1: Emit("previous", true); break;
            }
        }
        return CallNextHookEx(hook, code, w, l);
    }

    static void Hook(bool on) {
        if (on && hook == IntPtr.Zero) hook = SetWindowsHookEx(13, hookProc, GetModuleHandle(null), 0);
        if (!on && hook != IntPtr.Zero) { UnhookWindowsHookEx(hook); hook = IntPtr.Zero; }
    }

    static void OnButton(SystemMediaTransportControls s, SystemMediaTransportControlsButtonPressedEventArgs e) {
        switch (e.Button) {
            case SystemMediaTransportControlsButton.Play: Emit("play", false); break;
            case SystemMediaTransportControlsButton.Pause: Emit("pause", false); break;
            case SystemMediaTransportControlsButton.Stop: Emit("stop", false); break;
            case SystemMediaTransportControlsButton.Next: Emit("next", false); break;
            case SystemMediaTransportControlsButton.Previous: Emit("previous", false); break;
        }
    }

    static void OpenSmtc() {
        IntPtr win = CreateWindowEx(0, "STATIC", "AoiMelody", 0, 0, 0, 0, 0, IntPtr.Zero, IntPtr.Zero, IntPtr.Zero, IntPtr.Zero);
        var factory = (ISmtcInterop)WindowsRuntimeMarshal.GetActivationFactory(typeof(SystemMediaTransportControls));
        var iid = new Guid("99fa3ff4-1742-42a6-902e-087d41f965ec");
        var s = factory.GetForWindow(win, ref iid);
        s.IsEnabled = s.IsPlayEnabled = s.IsPauseEnabled = s.IsNextEnabled = s.IsPreviousEnabled = s.IsStopEnabled = true;
        s.PlaybackStatus = MediaPlaybackStatus.Stopped;
        s.ButtonPressed += OnButton;
        smtc = s;
    }

    static void SetMeta(string line) {
        var p = line.Split('\t');
        var u = smtc.DisplayUpdater;
        u.Type = MediaPlaybackType.Music;
        u.MusicProperties.Title = p.Length > 0 ? p[0] : "";
        u.MusicProperties.Artist = p.Length > 1 ? p[1] : "";
        u.MusicProperties.AlbumTitle = p.Length > 2 ? p[2] : "";
        u.Thumbnail = null;
        string art = p.Length > 3 ? p[3] : "";
        if (art.Length > 0 && File.Exists(art)) {
            var op = StorageFile.GetFileFromPathAsync(art);
            for (int i = 0; i < 100 && op.Status == Windows.Foundation.AsyncStatus.Started; i++) Thread.Sleep(10);
            if (op.Status == Windows.Foundation.AsyncStatus.Completed) u.Thumbnail = RandomAccessStreamReference.CreateFromFile(op.GetResults());
        }
        u.Update();
    }

    /** Prioridad, velocidad de CPU y memoria por debajo de lo que se usa en primer plano. */
    static void Low(bool on) {
        foreach (var h in new[] { parentHandle, GetCurrentProcess() }) {
            SetPriorityClass(h, on ? 0x4000u : 0x20u);
            var t = new THROTTLE { version = 1, control = 1, state = on ? 1u : 0u };
            SetProcessInformation(h, 4, ref t, Marshal.SizeOf(t));
            uint mem = on ? 2u : 5u;
            SetProcessInformation(h, 0, ref mem, 4);
        }
    }

    // Ctrl+Alt + espacio, derecha, izquierda, arriba, abajo y H. Windows solo avisa de estas: no se lee el resto del teclado.
    static readonly uint[] keyCodes = { 0x20, 0x27, 0x25, 0x26, 0x28, 0x48 };
    static readonly string[] keyNames = { "toggle", "next", "previous", "volume+", "volume-", "bar" };

    static void Keys(bool on) {
        for (int i = 0; i < keyCodes.Length; i++) {
            UnregisterHotKey(IntPtr.Zero, i + 1);
            // Solo el volumen se repite al mantenerlo pulsado
            if (on) RegisterHotKey(IntPtr.Zero, i + 1, 3u | (i == 3 || i == 4 ? 0u : 0x4000u), keyCodes[i]);
        }
    }

    static void CheckGame() {
        int g = 0;
        IntPtr fg = GetForegroundWindow();
        uint pid = 0;
        if (fg != IntPtr.Zero) GetWindowThreadProcessId(fg, out pid);
        if (pid != 0 && pid != parent) {
            IntPtr mon = MonitorFromWindow(fg, 2);
            int state;
            bool full = SHQueryUserNotificationState(out state) == 0 && state == 3;
            if (!full && !IsZoomed(fg)) {
                var mi = new MONITORINFO(); mi.size = Marshal.SizeOf(mi);
                RECT r;
                var cls = new StringBuilder(64); GetClassName(fg, cls, 64);
                string c = cls.ToString();
                full = c != "Progman" && c != "WorkerW" && c != "Shell_TrayWnd" && c != "XamlExplorerHostIslandWindow" && c != "MultitaskingViewFrame" && c != "Windows.UI.Core.CoreWindow"
                    && GetMonitorInfo(mon, ref mi) && GetWindowRect(fg, out r)
                    && r.L <= mi.monitor.L && r.T <= mi.monitor.T && r.R >= mi.monitor.R && r.B >= mi.monitor.B;
            }
            if (full) {
                g = 1;
                EnumWindows((h, l) => {
                    uint p; GetWindowThreadProcessId(h, out p);
                    if (p != parent || !IsWindowVisible(h) || IsIconic(h)) return true;
                    RECT r; GetWindowRect(h, out r);
                    if (r.R - r.L < 700 || MonitorFromWindow(h, 2) != mon) return true;
                    g = 2; return false;
                }, IntPtr.Zero);
            }
        }
        if (g == lastGame) return;
        lastGame = g;
        // El gancho de teclado añade un paso a cada pulsación: jugando bastan los controles de Windows
        Hook(g == 0 || smtc == null);
        Write("game:" + g);
    }

    static void Handle(string line) {
        try {
            if (line.StartsWith("STATUS:") && smtc != null) {
                switch (line.Substring(7)) {
                    case "Playing": smtc.PlaybackStatus = MediaPlaybackStatus.Playing; break;
                    case "Paused": smtc.PlaybackStatus = MediaPlaybackStatus.Paused; break;
                    case "Closed": smtc.PlaybackStatus = MediaPlaybackStatus.Closed; break;
                    default: smtc.PlaybackStatus = MediaPlaybackStatus.Stopped; break;
                }
            }
            else if (line.StartsWith("META:") && smtc != null) SetMeta(line.Substring(5));
            else if (line == "LOW:1") Low(true);
            else if (line == "LOW:0") Low(false);
            else if (line == "KEYS:1") Keys(true);
            else if (line == "KEYS:0") Keys(false);
            else if (line == "TRIM") { EmptyWorkingSet(parentHandle); EmptyWorkingSet(GetCurrentProcess()); }
        } catch { }
    }

    [STAThread]
    static int Main(string[] args) {
        if (args.Length < 1 || !uint.TryParse(args[0], out parent)) return 2;
        SetProcessDPIAware();
        parentHandle = OpenProcess(0x1000 | 0x0400 | 0x0200 | 0x0100, false, parent);
        var utf8 = new UTF8Encoding(false);
        output = new StreamWriter(Console.OpenStandardOutput(), utf8);
        uint main = GetCurrentThreadId();
        try { OpenSmtc(); } catch { smtc = null; }
        hookProc = OnKey;
        Hook(true);
        SetTimer(IntPtr.Zero, IntPtr.Zero, 2000, IntPtr.Zero);
        var reader = new Thread(() => {
            try {
                var input = new StreamReader(Console.OpenStandardInput(), utf8);
                string s;
                while ((s = input.ReadLine()) != null && s != "QUIT") { lines.Enqueue(s); PostThreadMessage(main, WM_LINE, IntPtr.Zero, IntPtr.Zero); }
            } catch { }
            PostThreadMessage(main, WM_QUIT, IntPtr.Zero, IntPtr.Zero);
        }, 256 * 1024);
        reader.IsBackground = true;
        reader.Start();
        Write("ready:" + (smtc != null ? "smtc" : "hook"));
        MSG m;
        while (GetMessage(out m, IntPtr.Zero, 0, 0) > 0) {
            string s;
            while (lines.TryDequeue(out s)) Handle(s);
            if (m.message == WM_TIMER && m.hwnd == IntPtr.Zero) CheckGame();
            if (m.message == WM_HOTKEY) { int k = (int)m.wParam - 1; if (k >= 0 && k < keyNames.Length) Write(keyNames[k]); }
            TranslateMessage(ref m); DispatchMessage(ref m);
        }
        Low(false);
        Keys(false);
        Hook(false);
        return 0;
    }
}
