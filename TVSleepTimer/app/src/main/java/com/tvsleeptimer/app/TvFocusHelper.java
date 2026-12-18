package com.tvsleeptimer.app;

import android.view.View;

public final class TvFocusHelper {

    private TvFocusHelper() {}

    public static void attach(View view, final float scaleUp) {
        if (view == null) {
            return;
        }
        view.setOnFocusChangeListener((v, hasFocus) -> {
            float target = hasFocus ? scaleUp : 1.0f;
            v.animate()
                    .scaleX(target)
                    .scaleY(target)
                    .setDuration(140)
                    .start();
            v.setElevation(hasFocus ? 14f : 2f);
        });
    }
}
