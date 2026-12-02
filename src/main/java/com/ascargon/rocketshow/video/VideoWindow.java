package com.ascargon.rocketshow.video;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// The black window without border over a monitor of Windows, which the videos are drawn into. It never takes the
// focus, so the browser keeps the keyboard, and hides the mouse pointer.
final class VideoWindow {

    private final static Logger logger = LoggerFactory.getLogger(VideoWindow.class);

    private static final String CLASS_NAME = "RocketShowVideo";

    private static final int WS_POPUP = 0x80000000;
    private static final int WS_EX_TOPMOST = 0x00000008;
    private static final int WS_EX_NOACTIVATE = 0x08000000;

    private static final int WM_CLOSE = 0x0010;
    private static final int WM_SETCURSOR = 0x0020;
    private static final int WM_MOUSEACTIVATE = 0x0021;
    private static final int MA_NOACTIVATE = 3;
    private static final int HTCLIENT = 1;

    private static final int SW_HIDE = 0;
    private static final int SW_SHOWNOACTIVATE = 4;

    private static final int SWP_NOACTIVATE = 0x0010;
    private static final WinDef.HWND HWND_TOPMOST = new WinDef.HWND(Pointer.createConstant(-1));

    private static final int BLACK_BRUSH = 4;
    private static final int MONITORINFOF_PRIMARY = 1;

    // What jna-platform doesn't have
    private interface User32Extra extends StdCallLibrary {
        User32Extra INSTANCE = Native.load("user32", User32Extra.class, W32APIOptions.DEFAULT_OPTIONS);

        WinDef.HCURSOR SetCursor(WinDef.HCURSOR cursor);
    }

    private interface Gdi32Extra extends StdCallLibrary {
        Gdi32Extra INSTANCE = Native.load("gdi32", Gdi32Extra.class, W32APIOptions.DEFAULT_OPTIONS);

        Pointer GetStockObject(int object);
    }

    // Kept, so the callback isn't collected while Windows calls it
    private final WinUser.WindowProc windowProc = this::windowProc;

    private volatile WinDef.HWND hwnd;
    private Thread thread;

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().startsWith("windows");
    }

    static List<VideoDisplay> getDisplays() {
        List<VideoDisplay> displays = new ArrayList<>();

        User32.INSTANCE.EnumDisplayMonitors(null, null, (monitor, hdc, rect, lparam) -> {
            WinUser.MONITORINFOEX info = new WinUser.MONITORINFOEX();
            if (User32.INSTANCE.GetMonitorInfo(monitor, info).booleanValue()) {
                String device = Native.toString(info.szDevice);
                WinDef.RECT bounds = info.rcMonitor;
                int width = bounds.right - bounds.left;
                int height = bounds.bottom - bounds.top;
                boolean primary = (info.dwFlags & MONITORINFOF_PRIMARY) != 0;
                String number = device.replaceAll("\\D", "");
                String name = (number.isEmpty() ? device : "Monitor " + number) + " (" + width + " x " + height + ")";
                displays.add(new VideoDisplay(device, name, bounds.left, bounds.top, width, height, primary));
            }
            return 1;
        }, new WinDef.LPARAM(0));

        displays.sort((a, b) -> a.primary() != b.primary() ? (a.primary() ? -1 : 1) : a.id().compareTo(b.id()));
        return displays;
    }

    // Opens the window, or moves it to the monitor. Returns its handle, 0 if it could not be opened.
    synchronized long show(VideoDisplay display) {
        if (hwnd == null) {
            open(display);
        }

        if (hwnd == null) {
            return 0;
        }

        User32.INSTANCE.SetWindowPos(hwnd, HWND_TOPMOST, display.x(), display.y(), display.width(), display.height(), SWP_NOACTIVATE);
        User32.INSTANCE.ShowWindow(hwnd, SW_SHOWNOACTIVATE);
        return Pointer.nativeValue(hwnd.getPointer());
    }

    synchronized void hide() {
        if (hwnd != null) {
            User32.INSTANCE.ShowWindow(hwnd, SW_HIDE);
        }
    }

    private void open(VideoDisplay display) {
        CountDownLatch created = new CountDownLatch(1);

        // The window belongs to the thread which created it: its messages are handled there, as long as it lives
        thread = new Thread(() -> {
            WinDef.HINSTANCE instance = Kernel32.INSTANCE.GetModuleHandle(null);

            WinUser.WNDCLASSEX windowClass = new WinUser.WNDCLASSEX();
            windowClass.hInstance = instance;
            windowClass.lpfnWndProc = windowProc;
            windowClass.lpszClassName = CLASS_NAME;
            windowClass.hbrBackground = new WinDef.HBRUSH(Gdi32Extra.INSTANCE.GetStockObject(BLACK_BRUSH));
            User32.INSTANCE.RegisterClassEx(windowClass);

            hwnd = User32.INSTANCE.CreateWindowEx(WS_EX_TOPMOST | WS_EX_NOACTIVATE, CLASS_NAME, "Rocket Show Video",
                    WS_POPUP, display.x(), display.y(), display.width(), display.height(), null, null, instance, null);
            created.countDown();

            if (hwnd == null) {
                logger.error("Could not open the video window: error {}", Kernel32.INSTANCE.GetLastError());
                return;
            }

            WinUser.MSG message = new WinUser.MSG();
            while (User32.INSTANCE.GetMessage(message, null, 0, 0) > 0) {
                User32.INSTANCE.TranslateMessage(message);
                User32.INSTANCE.DispatchMessage(message);
            }
        }, "video-window");
        thread.setDaemon(true);
        thread.start();

        try {
            if (!created.await(5, TimeUnit.SECONDS)) {
                logger.error("The video window did not open in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private WinDef.LRESULT windowProc(WinDef.HWND window, int message, WinDef.WPARAM wParam, WinDef.LPARAM lParam) {
        switch (message) {
            case WM_SETCURSOR:
                // No mouse pointer over the video
                if ((lParam.longValue() & 0xFFFF) == HTCLIENT) {
                    User32Extra.INSTANCE.SetCursor(null);
                    return new WinDef.LRESULT(1);
                }
                break;
            case WM_MOUSEACTIVATE:
                return new WinDef.LRESULT(MA_NOACTIVATE);
            case WM_CLOSE:
                // E.g. Alt+F4: hidden, not closed, since the next video plays in it again
                User32.INSTANCE.ShowWindow(window, SW_HIDE);
                return new WinDef.LRESULT(0);
            default:
                break;
        }

        return User32.INSTANCE.DefWindowProc(window, message, wParam, lParam);
    }

}
