package com.tvsleeptimer.app;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.view.KeyEvent;

public final class PowerController {

    public enum Method {
        ROOT_POWER_KEY("Root (кнопка питания пульта)"),
        ACCESSIBILITY_LOCK("Без Root (Спец. возможности)"),
        DEVICE_ADMIN_LOCK("Без Root (Администратор)"),
        NONE("Не настроено");

        public final String label;

        Method(String label) {
            this.label = label;
        }
    }

    public static final class ExecutionResult {
        public final boolean success;
        public final Method methodUsed;
        public final String message;

        public ExecutionResult(boolean success, Method methodUsed, String message) {
            this.success = success;
            this.methodUsed = methodUsed;
            this.message = message;
        }
    }

    private PowerController() {}

    public static Method getBestAvailableMethod(Context context, boolean hasRoot) {
        if (hasRoot) {
            return Method.ROOT_POWER_KEY;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && SleepAccessibilityService.isServiceRunning()) {
            return Method.ACCESSIBILITY_LOCK;
        }
        if (SleepDeviceAdminReceiver.isAdminActive(context)) {
            return Method.DEVICE_ADMIN_LOCK;
        }
        return Method.NONE;
    }

    public static void pauseMediaPlayback(Context context) {
        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build();
                AudioFocusRequest req = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(attrs)
                        .setOnAudioFocusChangeListener(focusChange -> {})
                        .build();
                am.requestAudioFocus(req);
            } else {
                //noinspection deprecation
                am.requestAudioFocus(focusChange -> {}, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            }

            long eventTime = SystemClock.uptimeMillis();
            am.dispatchMediaKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0));
        } catch (Throwable ignored) {
        }
    }

    public static ExecutionResult performPowerOff(Context context, boolean hasRoot, boolean pauseMedia) {
        if (pauseMedia) {
            pauseMediaPlayback(context);
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
            }
        }

        // 1. Root: exact equivalent of pressing the remote's Power button (KEYCODE_POWER = 26)
        if (hasRoot) {
            if (RootChecker.execRootCommand("input keyevent 26")) {
                return new ExecutionResult(true, Method.ROOT_POWER_KEY, "Отправлена команда кнопки питания (Root)");
            }
            // Fallback keyevent KEYCODE_SLEEP = 223
            if (RootChecker.execRootCommand("input keyevent 223")) {
                return new ExecutionResult(true, Method.ROOT_POWER_KEY, "Отправлена команда сна (Root)");
            }
        }

        // 2. Accessibility Service (Android 9+, works without Root)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && SleepAccessibilityService.isServiceRunning()) {
            if (SleepAccessibilityService.lockScreen()) {
                return new ExecutionResult(true, Method.ACCESSIBILITY_LOCK, "Приставка переведена в сон (Спец. возможности)");
            }
        }

        // 3. Device Admin lockNow() (Android 5.0+, works without Root)
        if (SleepDeviceAdminReceiver.isAdminActive(context)) {
            try {
                DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
                if (dpm != null) {
                    dpm.lockNow();
                    return new ExecutionResult(true, Method.DEVICE_ADMIN_LOCK, "Приставка переведена в сон (Администратор)");
                }
            } catch (Throwable e) {
                return new ExecutionResult(false, Method.DEVICE_ADMIN_LOCK, "Ошибка lockNow(): " + e.getMessage());
            }
        }

        return new ExecutionResult(
                false,
                Method.NONE,
                "Нет прав для выключения. Включите «Администратор устройства» или «Спец. возможности»."
        );
    }
}
