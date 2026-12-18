package com.tvsleeptimer.app;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public class WarningActivity extends Activity {

    private TextView tvTitle;
    private TextView tvCountdown;
    private TextView tvSubtitle;
    private ProgressBar pbProgress;
    private Button btnCancel;
    private Button btnPlus15;

    private final BroadcastReceiver timerReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        );

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        root.setClipChildren(false);
        root.setClipToPadding(false);

        android.view.View card = getLayoutInflater().inflate(R.layout.overlay_warning, root, false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                card.getLayoutParams().width,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        root.addView(card, lp);
        setContentView(root);

        tvTitle = card.findViewById(R.id.tvOverlayTitle);
        tvCountdown = card.findViewById(R.id.tvOverlayCountdown);
        tvSubtitle = card.findViewById(R.id.tvOverlaySubtitle);
        pbProgress = card.findViewById(R.id.pbOverlayProgress);
        btnCancel = card.findViewById(R.id.btnOverlayCancel);
        btnPlus15 = card.findViewById(R.id.btnOverlayPlus15);

        TvFocusHelper.attach(btnCancel, 1.06f);
        TvFocusHelper.attach(btnPlus15, 1.06f);

        btnCancel.setOnClickListener(v -> cancelFromWarning());
        btnPlus15.setOnClickListener(v -> {
            if (TimerService.isPreviewMode()) {
                Toast.makeText(getApplicationContext(), "Тест: выбрано +15 мин", Toast.LENGTH_SHORT).show();
                sendServiceAction(TimerService.ACTION_CANCEL);
                finish();
                return;
            }
            Toast.makeText(getApplicationContext(), "Продлено на 15 минут", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, TimerService.class);
            intent.setAction(TimerService.ACTION_ADD);
            intent.putExtra(TimerService.EXTRA_DELTA_MS, 15 * 60 * 1000L);
            startServiceCompat(intent);
            finish();
        });

        btnCancel.requestFocus();
        refreshState();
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
        refreshState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(timerReceiver);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            cancelFromWarning();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void cancelFromWarning() {
        Toast.makeText(getApplicationContext(),
                TimerService.isPreviewMode() ? "Тест окна закрыт" : "Выключение отменено",
                Toast.LENGTH_SHORT).show();
        sendServiceAction(TimerService.ACTION_CANCEL);
        finish();
    }

    private void sendServiceAction(String action) {
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(action);
        startServiceCompat(intent);
    }

    private void startServiceCompat(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void refreshState() {
        if (!TimerService.isRunning()) {
            finish();
            return;
        }
        long rem = TimerService.getRemainingMs();
        if (rem > TimerService.WARNING_THRESHOLD_MS) {
            finish();
            return;
        }

        boolean preview = TimerService.isPreviewMode();
        tvTitle.setText(preview ? "Тест окна предупреждения" : "Приставка скоро выключится");
        tvSubtitle.setText(preview
                ? "Так окно появится за 40 сек до выключения (сейчас выключение отключено)"
                : "Нажмите «Отменить» на пульте, чтобы продолжить просмотр");

        long sec = (rem + 999L) / 1000L;
        tvCountdown.setText(sec + " сек");
        pbProgress.setMax((int) TimerService.WARNING_THRESHOLD_MS);
        pbProgress.setProgress((int) Math.max(0L, Math.min(TimerService.WARNING_THRESHOLD_MS, rem)));
    }
}
