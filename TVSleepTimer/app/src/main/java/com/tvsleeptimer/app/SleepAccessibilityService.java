package com.tvsleeptimer.app;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

public class SleepAccessibilityService extends AccessibilityService {

    private static volatile SleepAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used: service is only used for GLOBAL_ACTION_LOCK_SCREEN
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    public static boolean isServiceRunning() {
        return instance != null;
    }

    public static boolean lockScreen() {
        SleepAccessibilityService svc = instance;
        if (svc == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
            } catch (Throwable ignored) {
            }
        }
        return false;
    }
}
