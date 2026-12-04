package com.adsurge.mediation.sample;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

/**
 * Keeps page content below the status bar and the action bar.
 * The sample targets Android SDK 35 and higher, so Android 15+ forces edge-to-edge: without handling
 * the window insets, the content is laid out behind the status bar and the action bar.
 */
public final class WindowInsetsUtils {

    private WindowInsetsUtils() {
    }

    /** Call after {@code setContentView()} in every Activity. */
    public static void applySystemBarInsets(Activity activity) {
        // Edge-to-edge is not enforced below Android 11 (API 30), nothing to handle there.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }
        View content = activity.findViewById(android.R.id.content);
        content.setOnApplyWindowInsetsListener((v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });
        content.requestApplyInsets();
    }
}
