package com.alinbu.wiplaybot;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

public class BotAccessibilityService extends AccessibilityService {

    private static volatile BotAccessibilityService instance;

    public static BotAccessibilityService getInstance() {
        return instance;
    }

    public static boolean isConnected() {
        return instance != null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (instance == this) {
            instance = null;
        }
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Ekrandagi hodisalar kelganda kerakli tekshiruvlar shu yerda bajariladi.
    }

    @Override
    public void onInterrupt() {
        // Xizmat vaqtincha to'xtatilganda chaqiriladi.
    }

    public boolean tap(float x, float y) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false;
        }
        if (x < 0 || y < 0) {
            return false;
        }

        Path path = new Path();
        path.moveTo(x, y);

        GestureDescription.StrokeDescription stroke =
            new GestureDescription.StrokeDescription(path, 0, 80);

        GestureDescription gesture =
            new GestureDescription.Builder()
                .addStroke(stroke)
                .build();

        return dispatchGesture(gesture, null, null);
    }

    public boolean tapCell(Rect boardBounds, int row, int col) {
        if (boardBounds == null || !ReversiEngine.isInBounds(row, col)) {
            return false;
        }
        float cellWidth = boardBounds.width() / (float) ReversiEngine.SIZE;
        float cellHeight = boardBounds.height() / (float) ReversiEngine.SIZE;
        float targetX = boardBounds.left + (col + 0.5f) * cellWidth;
        float targetY = boardBounds.top + (row + 0.5f) * cellHeight;
        return tap(targetX, targetY);
    }
}
