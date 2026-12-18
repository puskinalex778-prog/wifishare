package com.tvsleeptimer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_DEVICE_ADMIN = 101;

    private TextView tvDeviceInfo;
    private TextView tvActiveMethodBadge;
    private CountdownRingView countdownRing;
    private TextView tvCountdown;
    private TextView tvRingHint;
    private TextView tvTimerHeadline;
    private TextView tvTimerStatus;
    private TextView tvScheduledClock;
    private TextView tvRootStatus;
    private TextView tvRootDetail;

    private Button btnCheckRoot;
    private Button btnDeviceAdmin;
    private Button btnAccessibility;
    private Button btnOverlay;
    private Button btnPauseMedia;
    private Button btnTestOverlay;
    private Button btnTestPowerOff;

    private SharedPreferences prefs;
    private volatile boolean hasRoot = false;
    private volatile boolean checkingRoot = false;

    private final BroadcastReceiver timerReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateTimerUi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(TimerService.PREFS_NAME, MODE_PRIVATE);
        hasRoot = prefs.getBoolean(TimerService.KEY_HAS_ROOT, false);

        bindViews();
        setupListeners();
        attachTvFocusAnimations();

        tvDeviceInfo.setText(Build.MODEL + " • Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");

        // Default focus for TV remote (D-Pad): 30 min preset
        Button btn30 = findViewById(R.id.btn30m);
        if (btn30 != null) {
            btn30.requestFocus();
        }

        runRootCheck(false);
    }

    private void bindViews() {
        tvDeviceInfo = findViewById(R.id.tvDeviceInfo);
        tvActiveMethodBadge = findViewById(R.id.tvActiveMethodBadge);
        countdownRing = findViewById(R.id.countdownRing);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvRingHint = findViewById(R.id.tvRingHint);
        tvTimerHeadline = findViewById(R.id.tvTimerHeadline);
        tvTimerStatus = findViewById(R.id.tvTimerStatus);
        tvScheduledClock = findViewById(R.id.tvScheduledClock);
        tvRootStatus = findViewById(R.id.tvRootStatus);
        tvRootDetail = findViewById(R.id.tvRootDetail);

        btnCheckRoot = findViewById(R.id.btnCheckRoot);
        btnDeviceAdmin = findViewById(R.id.btnDeviceAdmin);
        btnAccessibility = findViewById(R.id.btnAccessibility);
        btnOverlay = findViewById(R.id.btnOverlay);
        btnPauseMedia = findViewById(R.id.btnPauseMedia);
        btnTestOverlay = findViewById(R.id.btnTestOverlay);
        btnTestPowerOff = findViewById(R.id.btnTestPowerOff);
    }

    private void attachTvFocusAnimations() {
        int[] presetIds = {
                R.id.btn15m, R.id.btn30m, R.id.btn45m,
                R.id.btn60m, R.id.btn90m, R.id.btn120m,
                R.id.btnMinus5, R.id.btnPlus5, R.id.btnPlus15, R.id.btnCancel
        };
        for (int id : presetIds) {
            TvFocusHelper.attach(findViewById(id), 1.05f);
        }
        TvFocusHelper.attach(btnCheckRoot, 1.03f);
        TvFocusHelper.attach(btnDeviceAdmin, 1.03f);
        TvFocusHelper.attach(btnAccessibility, 1.03f);
        TvFocusHelper.attach(btnOverlay, 1.03f);
        TvFocusHelper.attach(btnPauseMedia, 1.03f);
        TvFocusHelper.attach(btnTestOverlay, 1.04f);
        TvFocusHelper.attach(btnTestPowerOff, 1.04f);
    }

    private void setupListeners() {
        findViewById(R.id.btn15m).setOnClickListener(v -> onPresetSelected(15));
        findViewById(R.id.btn30m).setOnClickListener(v -> onPresetSelected(30));
        findViewById(R.id.btn45m).setOnClickListener(v -> onPresetSelected(45));
        findViewById(R.id.btn60m).setOnClickListener(v -> onPresetSelected(60));
        findViewById(R.id.btn90m).setOnClickListener(v -> onPresetSelected(90));
        findViewById(R.id.btn120m).setOnClickListener(v -> onPresetSelected(120));

        findViewById(R.id.btnMinus5).setOnClickListener(v -> adjustTimer(-5));
        findViewById(R.id.btnPlus5).setOnClickListener(v -> adjustTimer(5));
        findViewById(R.id.btnPlus15).setOnClickListener(v -> adjustTimer(15));

        findViewById(R.id.btnCancel).setOnClickListener(v -> {
            if (TimerService.isRunning()) {
                Intent intent = new Intent(this, TimerService.class);
                intent.setAction(TimerService.ACTION_CANCEL);
                startService(intent);
                Toast.makeText(this, "Таймер отменён", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Таймер не запущен", Toast.LENGTH_SHORT).show();
            }
        });

        btnCheckRoot.setOnClickListener(v -> runRootCheck(true));
        btnDeviceAdmin.setOnClickListener(v -> onDeviceAdminClick());
        btnAccessibility.setOnClickListener(v -> openAccessibilitySettings());
        btnOverlay.setOnClickListener(v -> openOverlaySettings());

        btnPauseMedia.setOnClickListener(v -> {
            boolean current = prefs.getBoolean(TimerService.KEY_PAUSE_MEDIA, true);
            prefs.edit().putBoolean(TimerService.KEY_PAUSE_MEDIA, !current).apply();
            updatePermissionsUi();
        });

        btnTestOverlay.setOnClickListener(v -> {
            Intent intent = new Intent(this, TimerService.class);
            intent.setAction(TimerService.ACTION_PREVIEW_WARNING);
            startTimerServiceCompat(intent);
        });

        btnTestPowerOff.setOnClickListener(v -> confirmTestPowerOff());
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(TimerService.ACTION_TIMER_UPDATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timerReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(timerReceiver, filter);
        }
        updatePermissionsUi();
        updateTimerUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(timerReceiver);
        } catch (Throwable ignored) {
        }
    }

    private void runRootCheck(final boolean showToast) {
        if (checkingRoot) {
            return;
        }
        checkingRoot = true;
        tvRootStatus.setText("Проверяем Root...");
        tvRootStatus.setTextColor(Color.parseColor("#FACC15"));
        btnCheckRoot.setEnabled(false);

        new Thread(() -> {
            final RootChecker.RootResult result = RootChecker.check();
            hasRoot = result.isGranted();
            prefs.edit().putBoolean(TimerService.KEY_HAS_ROOT, hasRoot).apply();

            runOnUiThread(() -> {
                checkingRoot = false;
                btnCheckRoot.setEnabled(true);

                if (result.status == RootChecker.Status.GRANTED) {
                    tvRootStatus.setText("● Root: АКТИВЕН (uid=0)");
                    tvRootStatus.setTextColor(Color.parseColor("#4ADE80"));
                } else if (result.status == RootChecker.Status.DENIED_OR_PENDING) {
                    tvRootStatus.setText("● Root: НАЙДЕН, НО НЕТ ДОСТУПА");
                    tvRootStatus.setTextColor(Color.parseColor("#FACC15"));
                } else {
                    tvRootStatus.setText("● Root: НЕ НАЙДЕН (режим без Root)");
                    tvRootStatus.setTextColor(Color.parseColor("#38BDF8"));
                }
                tvRootDetail.setText(result.details);
                updatePermissionsUi();

                if (showToast) {
                    Toast.makeText(this, tvRootStatus.getText(), Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void onPresetSelected(final int minutes) {
        PowerController.Method method = PowerController.getBestAvailableMethod(this, hasRoot);
        if (method == PowerController.Method.NONE) {
            new AlertDialog.Builder(this)
                    .setTitle("Нужно разрешение для выключения")
                    .setMessage("Root-права не активны. Чтобы приставка выключалась по таймеру без Root, включите «Администратор устройства» (быстро в 1 клик) или «Спец. возможности».")
                    .setPositiveButton("Включить Администратор", (d, w) -> requestDeviceAdmin())
                    .setNeutralButton("Запустить всё равно", (d, w) -> startTimerMinutes(minutes))
                    .setNegativeButton("Отмена", null)
                    .show();
            return;
        }
        startTimerMinutes(minutes);
    }

    private void startTimerMinutes(int minutes) {
        long durationMs = minutes * 60L * 1000L;
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(TimerService.ACTION_START);
        intent.putExtra(TimerService.EXTRA_DURATION_MS, durationMs);
        startTimerServiceCompat(intent);
        Toast.makeText(this, "Таймер запущен на " + minutes + " мин", Toast.LENGTH_SHORT).show();
    }

    private void adjustTimer(int deltaMinutes) {
        if (!TimerService.isRunning() && deltaMinutes < 0) {
            Toast.makeText(this, "Таймер не запущен", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(TimerService.ACTION_ADD);
        intent.putExtra(TimerService.EXTRA_DELTA_MS, deltaMinutes * 60L * 1000L);
        startTimerServiceCompat(intent);
    }

    private void startTimerServiceCompat(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void onDeviceAdminClick() {
        if (SleepDeviceAdminReceiver.isAdminActive(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("Администратор устройства активен")
                    .setMessage("Право уже выдано — приставка сможет уходить в спящий режим без Root. Отключить это право?")
                    .setPositiveButton("Отключить", (d, w) -> {
                        try {
                            DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
                            if (dpm != null) {
                                dpm.removeActiveAdmin(SleepDeviceAdminReceiver.getComponentName(this));
                            }
                        } catch (Throwable ignored) {
                        }
                        updatePermissionsUi();
                    })
                    .setNegativeButton("Оставить включённым", null)
                    .show();
        } else {
            requestDeviceAdmin();
        }
    }

    private void requestDeviceAdmin() {
        try {
            Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, SleepDeviceAdminReceiver.getComponentName(this));
            intent.putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Необходимо для выключения экрана / перевода приставки в спящий режим по таймеру без Root."
            );
            startActivityForResult(intent, REQ_DEVICE_ADMIN);
        } catch (Throwable e) {
            Toast.makeText(this, "Не удалось открыть настройки Администратора: используйте «Спец. возможности»", Toast.LENGTH_LONG).show();
        }
    }

    private void openAccessibilitySettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            Toast.makeText(this, "Выключение через Спец. возможности доступно с Android 9+. Используйте Администратор устройства.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            Toast.makeText(this, "Найдите «TV Таймер» и включите службу", Toast.LENGTH_LONG).show();
        } catch (Throwable e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
            }
        }
    }

    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            Toast.makeText(this, "На Android 5 право поверх окон выдано автоматически", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
        } catch (Throwable e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Throwable ex) {
                Toast.makeText(this, "Откройте Настройки -> Приложения -> Поверх других окон", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void confirmTestPowerOff() {
        PowerController.Method method = PowerController.getBestAvailableMethod(this, hasRoot);
        if (method == PowerController.Method.NONE) {
            new AlertDialog.Builder(this)
                    .setTitle("Нет прав для выключения")
                    .setMessage("Root не найден. Сначала включите «Администратор устройства» или «Спец. возможности».")
                    .setPositiveButton("Включить Администратор", (d, w) -> requestDeviceAdmin())
                    .setNegativeButton("Отмена", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Тест выключения")
                .setMessage("Приставка сейчас выключится способом:\n" + method.label + "\n\nПродолжить?")
                .setPositiveButton("Выключить сейчас", (d, w) -> {
                    final boolean pauseMedia = prefs.getBoolean(TimerService.KEY_PAUSE_MEDIA, true);
                    new Thread(() -> {
                        final PowerController.ExecutionResult res =
                                PowerController.performPowerOff(getApplicationContext(), hasRoot, pauseMedia);
                        runOnUiThread(() -> {
                            if (!res.success) {
                                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
                            }
                        });
                    }).start();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void updatePermissionsUi() {
        boolean adminActive = SleepDeviceAdminReceiver.isAdminActive(this);
        boolean accActive = SleepAccessibilityService.isServiceRunning();
        boolean overlayActive = TimerService.canDrawOverlays(this);
        boolean pauseMedia = prefs.getBoolean(TimerService.KEY_PAUSE_MEDIA, true);

        btnDeviceAdmin.setText("Администратор устройства: " + (adminActive ? "ВКЛ ✓" : "ВЫКЛ"));
        btnDeviceAdmin.setTextColor(Color.parseColor(adminActive ? "#4ADE80" : "#F8FAFC"));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            btnAccessibility.setText("Спец. возможности (Android 9+): " + (accActive ? "ВКЛ ✓" : "ВЫКЛ"));
            btnAccessibility.setTextColor(Color.parseColor(accActive ? "#4ADE80" : "#F8FAFC"));
        } else {
            btnAccessibility.setText("Спец. возможности: только Android 9+");
            btnAccessibility.setTextColor(Color.parseColor("#64748B"));
        }

        btnOverlay.setText("Окно поверх экрана (40с): " + (overlayActive ? "ВКЛ ✓" : "ВЫКЛ"));
        btnOverlay.setTextColor(Color.parseColor(overlayActive ? "#4ADE80" : "#FACC15"));

        btnPauseMedia.setText("Пауза видео перед выключением: " + (pauseMedia ? "ВКЛ ✓" : "ВЫКЛ"));
        btnPauseMedia.setTextColor(Color.parseColor(pauseMedia ? "#38BDF8" : "#94A3B8"));

        PowerController.Method method = PowerController.getBestAvailableMethod(this, hasRoot);
        tvActiveMethodBadge.setText("● " + method.label);
        if (method == PowerController.Method.NONE) {
            tvActiveMethodBadge.setTextColor(Color.parseColor("#FB7185"));
        } else if (method == PowerController.Method.ROOT_POWER_KEY) {
            tvActiveMethodBadge.setTextColor(Color.parseColor("#4ADE80"));
        } else {
            tvActiveMethodBadge.setTextColor(Color.parseColor("#38BDF8"));
        }
    }

    private void updateTimerUi() {
        if (TimerService.isRunning()) {
            long rem = TimerService.getRemainingMs();
            long total = Math.max(1L, TimerService.getTotalDurationMs());
            float progress = Math.max(0f, Math.min(1f, (float) rem / (float) total));
            boolean isWarning = rem <= TimerService.WARNING_THRESHOLD_MS;

            countdownRing.setState(true, progress, isWarning);
            tvCountdown.setText(TimerService.formatDuration(rem));
            tvCountdown.setTextColor(Color.parseColor(isWarning ? "#FB7185" : "#F8FAFC"));
            tvRingHint.setText(isWarning ? "ВЫКЛЮЧЕНИЕ" : "ОСТАЛОСЬ");
            tvRingHint.setTextColor(Color.parseColor(isWarning ? "#FB7185" : "#38BDF8"));

            String endClock = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    .format(new Date(TimerService.getTargetWallTimeMs()));
            tvTimerHeadline.setText(TimerService.isPreviewMode() ? "Тест окна (40 сек)" : "Таймер активен");
            tvTimerStatus.setText("Можете свернуть приложение и смотреть фильмы — таймер работает в фоне.");
            tvScheduledClock.setText("Выключение в " + endClock);
            tvScheduledClock.setTextColor(Color.parseColor(isWarning ? "#FB7185" : "#4ADE80"));
        } else {
            countdownRing.setState(false, 0f, false);
            tvCountdown.setText("00:00:00");
            tvCountdown.setTextColor(Color.parseColor("#94A3B8"));
            tvRingHint.setText("ОЖИДАНИЕ");
            tvRingHint.setTextColor(Color.parseColor("#64748B"));

            tvTimerHeadline.setText("Таймер выключен");
            tvTimerStatus.setText("Выберите время ниже на пульте. За 40 секунд до выключения появится окно с кнопкой «Отменить».");
            tvScheduledClock.setText("Предупреждение за 40 сек");
            tvScheduledClock.setTextColor(Color.parseColor("#38BDF8"));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_DEVICE_ADMIN) {
            updatePermissionsUi();
        }
    }
}
