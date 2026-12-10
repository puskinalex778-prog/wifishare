package com.tvsleeptimer.app;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class SleepDeviceAdminReceiver extends DeviceAdminReceiver {

    public static ComponentName getComponentName(Context context) {
        return new ComponentName(context.getApplicationContext(), SleepDeviceAdminReceiver.class);
    }

    public static boolean isAdminActive(Context context) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            return dpm != null && dpm.isAdminActive(getComponentName(context));
        } catch (Throwable e) {
            return false;
        }
    }

    @Override
    public void onEnabled(Context context, Intent intent) {
        Toast.makeText(context, "Администратор устройства включён", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        Toast.makeText(context, "Администратор устройства отключён", Toast.LENGTH_SHORT).show();
    }
}
