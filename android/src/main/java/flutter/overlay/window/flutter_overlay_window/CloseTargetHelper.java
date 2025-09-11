package flutter.overlay.window.flutter_overlay_window;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Shader;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class CloseTargetHelper {
    private final WindowManager windowManager;
    private final Context context;
    private final Point screenSize;

    private View closeTargetView;
    private WindowManager.LayoutParams closeTargetParams;

    private AnimatorSet pulseAnimator;
    private boolean isHighlighted = false;

    public CloseTargetHelper(Context context, WindowManager windowManager, Point screenSize) {
        this.context = context;
        this.windowManager = windowManager;
        this.screenSize = screenSize;
    }

    private int dpToPx(int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    public void showCloseTarget() {
        if (windowManager == null || closeTargetView != null) return;

        // Custom View with gradient circle + X
        closeTargetView = new View(context) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                int w = getWidth(), h = getHeight();
                int r = Math.min(w, h) / 2;

                // Gradient circle background
                Shader shader = new LinearGradient(
                        0, 0, w, h,
                        new int[]{Color.parseColor("#FF3B30"), Color.parseColor("#FF5E57")},
                        null,
                        Shader.TileMode.CLAMP
                );
                p.setShader(shader);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(w / 2f, h / 2f, r, p);

                // White X
                p.setShader(null);
                p.setColor(Color.WHITE);
                p.setStrokeWidth(dpToPx(4));
                p.setStrokeCap(Paint.Cap.ROUND);
                float pad = dpToPx(20);
                c.drawLine(pad, pad, w - pad, h - pad, p);
                c.drawLine(w - pad, pad, pad, h - pad, p);
            }
        };

        int size = dpToPx(80);
        closeTargetParams = new WindowManager.LayoutParams(
                size, size,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
        );
        closeTargetParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        closeTargetParams.y = dpToPx(50);

        windowManager.addView(closeTargetView, closeTargetParams);

        // Start idle pulse animation
        startPulse();
    }

    public void hideCloseTarget() {
        if (windowManager != null && closeTargetView != null) {
            stopPulse();
            windowManager.removeView(closeTargetView);
            closeTargetView = null;
            closeTargetParams = null;
        }
    }

    public void highlightCloseTarget() {
        if (closeTargetView != null && !isHighlighted) {
            isHighlighted = true;
            stopPulse();

            ObjectAnimator scaleX = ObjectAnimator.ofFloat(closeTargetView, "scaleX", 1.0f, 1.2f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(closeTargetView, "scaleY", 1.0f, 1.2f);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(closeTargetView, "alpha", 0.9f, 1.0f);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(scaleX, scaleY, alpha);
            set.setDuration(200);
            set.start();
        }
    }

    public void resetCloseTarget() {
        if (closeTargetView != null && isHighlighted) {
            isHighlighted = false;
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(closeTargetView, "scaleX", 1.2f, 1.0f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(closeTargetView, "scaleY", 1.2f, 1.0f);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(closeTargetView, "alpha", 1.0f, 0.9f);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(scaleX, scaleY, alpha);
            set.setDuration(200);
            set.start();

            // Resume idle pulse after reset
            startPulse();
        }
    }

    public boolean isOverlapping(WindowManager.LayoutParams overlayParams) {
        if (overlayParams == null || closeTargetParams == null || closeTargetView == null) return false;

        int overlayCenterX = overlayParams.x + overlayParams.width / 2;
        int overlayCenterY = overlayParams.y + overlayParams.height / 2;

        int targetCenterX = screenSize.x / 2;
        int targetCenterY = screenSize.y - (closeTargetParams.height / 2 + dpToPx(50));

        int dx = overlayCenterX - targetCenterX;
        int dy = overlayCenterY - targetCenterY;
        int radius = closeTargetParams.width / 2;

        return (dx * dx + dy * dy) < (radius * radius);
    }

    // --- Pulse animation like Messenger ---
    private void startPulse() {
        if (closeTargetView == null) return;

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(closeTargetView, "scaleX", 1.0f, 1.05f);
        scaleX.setRepeatMode(ValueAnimator.REVERSE);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);

        ObjectAnimator scaleY = ObjectAnimator.ofFloat(closeTargetView, "scaleY", 1.0f, 1.05f);
        scaleY.setRepeatMode(ValueAnimator.REVERSE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);

        pulseAnimator = new AnimatorSet();
        pulseAnimator.playTogether(scaleX, scaleY);
        pulseAnimator.setDuration(1000);
        pulseAnimator.start();
    }

    private void stopPulse() {
        if (pulseAnimator != null && pulseAnimator.isRunning()) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
    }
}
