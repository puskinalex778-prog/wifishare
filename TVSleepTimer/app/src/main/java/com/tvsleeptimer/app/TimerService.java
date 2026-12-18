package com.tvsleeptimer.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TimerService extends Service {

    public static final String PREFS_NAME = "tv_sleep_timer_prefs";
    public static final String KEY_PAUSE_MEDIA = "pause_media";
    public static final String KEY_HAS_ROOT = "has_root";

    public static final String ACTION_START = "com.tvsleeptimer.app.ACTION_START";
    public static final String ACTION_ADD = "com.tvsleeptimer.app.ACTION_ADD";
    public static final String ACTION_CANCEL = "com.tvsleeptimer.app.ACTION_CANCEL";
    public static final String ACTION_PREVIEW_WARNING = "com.tvsleeptimer.app.ACTION_PREVIEW_WARNING";
    public static final String ACTION_TIMER_UPDATE = "com.tvsleeptimer.app.ACTION_TIMER_UPDATE";

    public static final String EXTRA_DURATION_MS = "duration_ms";
    public static final String EXTRA_DELTA_MS = "delta_ms";

    public static final long WARNING_THRESHOLD_MS = 40_000L;

    private static final String CHANNEL_ID = "tv_sleep_timer_channel";
    private static final String WARN_CHANNEL_ID = "tv_sleep_timer_warn_channel";
    private static final int NOTIF_ID = 1001;
    private static final int WARN_NOTIF_ID = 1002;

    private static volatile boolean running = false;
    private static volatile boolean previewMode = false;
    private static volatile long totalDurationMs = 0L;
    private static volatile long targetElapsedRealtime = 0L;
    private static volatile long targetWallTimeMs = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private NotificationManager notificationManager;
    private WindowManager windowManager;
    private View overlayView;
    private TextView tvOverlayTitle;
    private TextView tvOverlayCountdown;
    private TextView tvOverlaySubtitle;
    private ProgressBar pbOverlayProgress;
    private boolean warningShown = false;
    private boolean executingPowerOff = false;
    private long lastNotifSecond = -1L;

    public static boolean isRunning() {
        return running && getRemainingMs() > 0;
    }

    public static boolean isPreviewMode() {
        return previewMode;
    }

    public static long getTotalDurationMs() {
        return totalDurationMs;
    }

    public static long getRemainingMs() {
        if (!running) {
            return 0L;
        }
        long rem = targetElapsedRealtime - SystemClock.elapsedRealtime();
        return Math.max(0L, rem);
    }

    public static long getTargetWallTimeMs() {
        return targetWallTimeMs;
    }

    public static boolean canDrawOverlays(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        try {
            return Settings.canDrawOverlays(context);
        } catch (Throwable e) {
            return false;
        }
    }

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            long remainingMs = targetElapsedRealtime - SystemClock.elapsedRealtime();
            if (remainingMs <= 0) {
                onTimerFinished();
                return;
            }

            if (remainingMs <= WARNING_THRESHOLD_MS) {
                if (!warningShown) {
                    warningShown = true;
                    showWarning(remainingMs);
                } else {
                    updateOverlayCountdown(remainingMs);
                }
            } else if (warningShown) {
                warningShown = false;
                removeOverlay();
                cancelWarningNotification();
            }

            long currentSec = (remainingMs + 999L) / 1000L;
            if (currentSec != lastNotifSecond) {
                lastNotifSecond = currentSec;
                updateNotification(remainingMs);
            }

            broadcastUpdate();
            long nextDelay = remainingMs <= WARNING_THRESHOLD_MS ? 200L : 1000L;
            handler.postDelayed(this, nextDelay);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        createNotificationChannels();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) {
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_START.equals(action)) {
            long durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 30 * 60 * 1000L);
            previewMode = false;
            startOrResetTimer(durationMs);
        } else if (ACTION_PREVIEW_WARNING.equals(action)) {
            previewMode = true;
            startOrResetTimer(WARNING_THRESHOLD_MS);
        } else if (ACTION_ADD.equals(action)) {
            long deltaMs = intent.getLongExtra(EXTRA_DELTA_MS, 0L);
            previewMode = false;
            if (running) {
                long newRemaining = Math.max(60_000L, getRemainingMs() + deltaMs);
                startOrResetTimer(newRemaining);
            } else if (deltaMs > 0) {
                startOrResetTimer(deltaMs);
            }
        } else if (ACTION_CANCEL.equals(action)) {
            cancelTimer();
        }

        return START_NOT_STICKY;
    }

    private void startOrResetTimer(long durationMs) {
        if (durationMs < 5_000L) {
            durationMs = 5_000L;
        }
        executingPowerOff = false;
        running = true;
        totalDurationMs = durationMs;
        targetElapsedRealtime = SystemClock.elapsedRealtime() + durationMs;
        targetWallTimeMs = System.currentTimeMillis() + durationMs;
        lastNotifSecond = -1L;

        if (durationMs > WARNING_THRESHOLD_MS) {
            warningShown = false;
            removeOverlay();
            cancelWarningNotification();
        }

        Notification notif = buildNotification(durationMs);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, notif);
        }

        handler.removeCallbacks(tickRunnable);
        handler.post(tickRunnable);
        broadcastUpdate();
    }

    private void cancelTimer() {
        running = false;
        previewMode = false;
        totalDurationMs = 0L;
        targetElapsedRealtime = 0L;
        targetWallTimeMs = 0L;
        warningShown = false;
        handler.removeCallbacks(tickRunnable);
        removeOverlay();
        cancelWarningNotification();
        broadcastUpdate();
        stopForeground(true);
        stopSelf();
    }

    private void onTimerFinished() {
        if (executingPowerOff) {
            return;
        }
        boolean wasPreview = previewMode;
        executingPowerOff = true;
        running = false;
        previewMode = false;
        totalDurationMs = 0L;
        targetElapsedRealtime = 0L;
        targetWallTimeMs = 0L;
        warningShown = false;
        handler.removeCallbacks(tickRunnable);
        removeOverlay();
        cancelWarningNotification();
        broadcastUpdate();

        if (wasPreview) {
            Toast.makeText(getApplicationContext(), "Тест предупреждения завершён (без выключения)", Toast.LENGTH_SHORT).show();
            stopForeground(true);
            stopSelf();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final boolean pauseMedia = prefs.getBoolean(KEY_PAUSE_MEDIA, true);
        final boolean cachedRoot = prefs.getBoolean(KEY_HAS_ROOT, false);

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        final PowerManager.WakeLock wakeLock = pm != null
                ? pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TVSleepTimer:PowerOff")
                : null;
        if (wakeLock != null) {
            try {
                wakeLock.acquire(10_000L);
            } catch (Throwable ignored) {
            }
        }

        new Thread(() -> {
            try {
                boolean hasRoot = cachedRoot;
                if (!hasRoot) {
                    hasRoot = RootChecker.check().isGranted();
                }
                final PowerController.ExecutionResult result =
                        PowerController.performPowerOff(getApplicationContext(), hasRoot, pauseMedia);

                handler.post(() -> {
                    if (!result.success) {
                        Toast.makeText(getApplicationContext(), result.message, Toast.LENGTH_LONG).show();
                    }
                    stopForeground(true);
                    stopSelf();
                });
            } finally {
                if (wakeLock != null && wakeLock.isHeld()) {
                    try {
                        wakeLock.release();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }).start();
    }

    private void showWarning(long remainingMs) {
        if (canDrawOverlays(this) && windowManager != null) {
            try {
                removeOverlay();
                LayoutInflater inflater = LayoutInflater.from(this);
                overlayView = inflater.inflate(R.layout.overlay_warning, null);
                tvOverlayTitle = overlayView.findViewById(R.id.tvOverlayTitle);
                tvOverlayCountdown = overlayView.findViewById(R.id.tvOverlayCountdown);
                tvOverlaySubtitle = overlayView.findViewById(R.id.tvOverlaySubtitle);
                pbOverlayProgress = overlayView.findViewById(R.id.pbOverlayProgress);
                Button btnCancel = overlayView.findViewById(R.id.btnOverlayCancel);
                Button btnPlus15 = overlayView.findViewById(R.id.btnOverlayPlus15);

                TvFocusHelper.attach(btnCancel, 1.06f);
                TvFocusHelper.attach(btnPlus15, 1.06f);

                tvOverlayTitle.setText(previewMode ? "Тест окна предупреждения" : "Приставка скоро выключится");
                tvOverlaySubtitle.setText(previewMode
                        ? "Так окно появится за 40 сек до выключения (сейчас выключение отключено)"
                        : "Нажмите «Отменить» на пульте, чтобы продолжить просмотр");

                btnCancel.setOnClickListener(v -> {
                    Toast.makeText(getApplicationContext(),
                            previewMode ? "Тест окна закрыт" : "Выключение отменено",
                            Toast.LENGTH_SHORT).show();
                    cancelTimer();
                });
                btnPlus15.setOnClickListener(v -> {
                    if (previewMode) {
                        Toast.makeText(getApplicationContext(), "Тест: выбрано +15 мин", Toast.LENGTH_SHORT).show();
                        cancelTimer();
                        return;
                    }
                    Toast.makeText(getApplicationContext(), "Продлено на 15 минут", Toast.LENGTH_SHORT).show();
                    startOrResetTimer(getRemainingMs() + 15 * 60 * 1000L);
                });

                View.OnKeyListener backCancelListener = (v, keyCode, event) -> {
                    if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                        Toast.makeText(getApplicationContext(),
                                previewMode ? "Тест окна закрыт" : "Выключение отменено",
                                Toast.LENGTH_SHORT).show();
                        cancelTimer();
                        return true;
                    }
                    return false;
                };
                btnCancel.setOnKeyListener(backCancelListener);
                btnPlus15.setOnKeyListener(backCancelListener);

                int layoutType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE;

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        layoutType,
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                                | WindowManager.LayoutParams.FLAG_DIM_BEHIND
                                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                        PixelFormat.TRANSLUCENT
                );
                params.gravity = Gravity.CENTER;
                params.dimAmount = 0.55f;

                windowManager.addView(overlayView, params);
                updateOverlayCountdown(remainingMs);
                btnCancel.requestFocus();
                return;
            } catch (Throwable e) {
                overlayView = null;
            }
        }

        // Fallback when "Draw over other apps" is not granted:
        // Launch translucent WarningActivity + show heads-up notification with Cancel button
        showWarningFallbackActivity();
        showHeadsUpWarningNotification(remainingMs);
    }

    private void showWarningFallbackActivity() {
        try {
            Intent warnIntent = new Intent(this, WarningActivity.class);
            warnIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(warnIntent);
        } catch (Throwable ignored) {
            Toast.makeText(getApplicationContext(), "Приставка выключится через 40 секунд!", Toast.LENGTH_LONG).show();
        }
    }

    private void showHeadsUpWarningNotification(long remainingMs) {
        if (notificationManager == null) {
            return;
        }
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }

        Intent warnIntent = new Intent(this, WarningActivity.class);
        warnIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent fullScreenPi = PendingIntent.getActivity(this, 20, warnIntent, piFlags);

        Intent cancelIntent = new Intent(this, TimerService.class);
        cancelIntent.setAction(ACTION_CANCEL);
        PendingIntent cancelPi = PendingIntent.getService(this, 21, cancelIntent, piFlags);

        long sec = (remainingMs + 999L) / 1000L;
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, WARN_CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Приставка выключится через " + sec + " сек")
                .setContentText("Нажмите «Отменить», чтобы продолжить просмотр")
                .setPriority(Notification.PRIORITY_HIGH)
                .setCategory(Notification.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(fullScreenPi)
                .addAction(0, "Отменить", cancelPi);

        notificationManager.notify(WARN_NOTIF_ID, builder.build());
    }

    private void cancelWarningNotification() {
        if (notificationManager != null) {
            notificationManager.cancel(WARN_NOTIF_ID);
        }
    }

    private void updateOverlayCountdown(long remainingMs) {
        if (tvOverlayCountdown != null) {
            long sec = (remainingMs + 999L) / 1000L;
            tvOverlayCountdown.setText(sec + " сек");
        }
        if (pbOverlayProgress != null) {
            pbOverlayProgress.setMax((int) WARNING_THRESHOLD_MS);
            pbOverlayProgress.setProgress((int) Math.max(0L, Math.min(WARNING_THRESHOLD_MS, remainingMs)));
        }
    }

    private void removeOverlay() {
        if (overlayView != null && windowManager != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Throwable ignored) {
            }
            overlayView = null;
            tvOverlayTitle = null;
            tvOverlayCountdown = null;
            tvOverlaySubtitle = null;
            pbOverlayProgress = null;
        }
    }

    private void broadcastUpdate() {
        Intent update = new Intent(ACTION_TIMER_UPDATE);
        update.setPackage(getPackageName());
        sendBroadcast(update);
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Таймер выключения ТВ",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Показывает обратный отсчёт до выключения приставки");
            notificationManager.createNotificationChannel(channel);

            NotificationChannel warnChannel = new NotificationChannel(
                    WARN_CHANNEL_ID,
                    "Предупреждение о выключении (40 сек)",
                    NotificationManager.IMPORTANCE_HIGH
            );
            warnChannel.setDescription("Срочное предупреждение за 40 секунд до выключения приставки");
            notificationManager.createNotificationChannel(warnChannel);
        }
    }

    private void updateNotification(long remainingMs) {
        if (notificationManager != null) {
            notificationManager.notify(NOTIF_ID, buildNotification(remainingMs));
        }
    }

    private Notification buildNotification(long remainingMs) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openIntent, piFlags);

        Intent cancelIntent = new Intent(this, TimerService.class);
        cancelIntent.setAction(ACTION_CANCEL);
        PendingIntent cancelPi = PendingIntent.getService(this, 1, cancelIntent, piFlags);

        String timeText = formatDuration(remainingMs);
        String endClock = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(targetWallTimeMs));

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(previewMode ? "Тест предупреждения: " + timeText : "Выключение через " + timeText)
                .setContentText(previewMode ? "Выключение отключено" : "Запланировано на " + endClock)
                .setOngoing(true)
                .setContentIntent(contentIntent)
                .addAction(0, "Отменить", cancelPi);

        return builder.build();
    }

    public static String formatDuration(long ms) {
        long totalSec = (ms + 999L) / 1000L;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tickRunnable);
        removeOverlay();
        cancelWarningNotification();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
