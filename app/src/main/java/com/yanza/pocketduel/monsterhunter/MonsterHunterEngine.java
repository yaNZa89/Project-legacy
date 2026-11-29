package com.yanza.pocketduel.monsterhunter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

/**
 * First native engine slice: fixed 240x320 logical framebuffer, physical-key input,
 * deterministic update loop and Canvas renderer. Original game assets/data are
 * intentionally not fabricated; this screen is an engine harness until source
 * original resources are decoded and mapped.
 */
public final class MonsterHunterEngine extends View {
    private static final int LOGICAL_W = 240;
    private static final int LOGICAL_H = 320;
    private static final int SCENE_TITLE = 0;
    private static final int SCENE_FIELD = 1;

    private final Paint p = new Paint();
    private final RectF r = new RectF();
    private final State state = new State();
    private boolean running;
    private long lastFrame;
    private String resourceStatus = "ORIGINAL DATA: NOT LOADED";

    public MonsterHunterEngine(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(false);
        p.setAntiAlias(false);
        p.setFilterBitmap(false);
        setBackgroundColor(Color.BLACK);
    }

    public void start() { running = true; lastFrame = System.currentTimeMillis(); postInvalidate(); }

    public void setResourceStatus(String status) {
        resourceStatus = status;
        postInvalidate();
    }
    public void pause() { running = false; }
    public void resume() { if (!running) { running = true; lastFrame = System.currentTimeMillis(); postInvalidate(); } }
    public void stop() { running = false; }

    public boolean onPhysicalKey(int keyCode, boolean down) {
        if (!down) return isGameKey(keyCode);
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (state.scene == SCENE_TITLE) state.selection = (state.selection + (keyCode == KeyEvent.KEYCODE_DPAD_UP ? 2 : 1)) % 3;
                else moveHunter(keyCode);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A:
                if (state.scene == SCENE_TITLE) state.scene = SCENE_FIELD;
                else state.actionText = "ACTION: ATTACK";
                return true;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE:
            case KeyEvent.KEYCODE_SOFT_RIGHT:
                if (state.scene == SCENE_FIELD) state.scene = SCENE_TITLE;
                else state.selection = 0;
                return true;
            case KeyEvent.KEYCODE_SOFT_LEFT: case KeyEvent.KEYCODE_MENU:
                state.actionText = state.scene == SCENE_FIELD ? "MENU" : "SELECT";
                return true;
            case KeyEvent.KEYCODE_1: state.actionText = "ITEM 1"; return true;
            case KeyEvent.KEYCODE_2: if (state.scene == SCENE_FIELD) moveHunter(KeyEvent.KEYCODE_DPAD_UP); return true;
            case KeyEvent.KEYCODE_3: state.actionText = "ITEM 2"; return true;
            case KeyEvent.KEYCODE_4: if (state.scene == SCENE_FIELD) moveHunter(KeyEvent.KEYCODE_DPAD_LEFT); return true;
            case KeyEvent.KEYCODE_5: if (state.scene == SCENE_FIELD) state.actionText = "ACTION: USE"; else state.scene = SCENE_FIELD; return true;
            case KeyEvent.KEYCODE_6: if (state.scene == SCENE_FIELD) moveHunter(KeyEvent.KEYCODE_DPAD_RIGHT); return true;
            case KeyEvent.KEYCODE_7: state.actionText = "ITEM 3"; return true;
            case KeyEvent.KEYCODE_8: if (state.scene == SCENE_FIELD) moveHunter(KeyEvent.KEYCODE_DPAD_DOWN); return true;
            case KeyEvent.KEYCODE_9: state.actionText = "ITEM 4"; return true;
            default: return false;
        }
    }

    private boolean isGameKey(int k) {
        return (k >= KeyEvent.KEYCODE_1 && k <= KeyEvent.KEYCODE_9)
                || k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN
                || k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT
                || k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER
                || k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE
                || k == KeyEvent.KEYCODE_SOFT_LEFT || k == KeyEvent.KEYCODE_SOFT_RIGHT
                || k == KeyEvent.KEYCODE_MENU || k == KeyEvent.KEYCODE_BUTTON_A;
    }

    private void moveHunter(int key) {
        if (key == KeyEvent.KEYCODE_DPAD_UP) state.hunterY = Math.max(145, state.hunterY - 8);
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) state.hunterY = Math.min(270, state.hunterY + 8);
        if (key == KeyEvent.KEYCODE_DPAD_LEFT) state.hunterX = Math.max(18, state.hunterX - 8);
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT) state.hunterX = Math.min(222, state.hunterX + 8);
        state.actionText = "HUNTER MOVED";
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!running) return;
        long now = System.currentTimeMillis();
        long dt = Math.min(100, now - lastFrame);
        lastFrame = now;
        state.elapsed += dt;
        int save = canvas.save();
        float scale = Math.min(getWidth() / (float) LOGICAL_W, getHeight() / (float) LOGICAL_H);
        canvas.scale(scale, scale);
        canvas.translate((getWidth() / scale - LOGICAL_W) / 2f, (getHeight() / scale - LOGICAL_H) / 2f);
        if (state.scene == SCENE_TITLE) drawTitle(canvas); else drawField(canvas);
        canvas.restoreToCount(save);
        postInvalidateDelayed(33);
    }

    private void drawTitle(Canvas c) {
        c.drawColor(Color.rgb(17, 25, 31));
        fill(c, 0, 0, 240, 76, Color.rgb(38, 53, 47));
        text(c, "MONSTER HUNTER", 120, 34, 19, Color.WHITE, true, true);
        text(c, "NATIVE ANDROID ENGINE", 120, 57, 8, Color.rgb(201, 213, 191), false, true);
        fill(c, 22, 103, 218, 279, Color.rgb(28, 36, 37));
        text(c, "ENGINE TEST BUILD", 120, 127, 10, Color.rgb(220, 190, 118), true, true);
        String[] menu = {"NEW GAME", "CONTINUE", "OPTIONS"};
        for (int i = 0; i < menu.length; i++) {
            int y = 166 + i * 35;
            if (state.selection == i) fill(c, 40, y - 17, 200, y + 7, Color.rgb(83, 105, 76));
            text(c, menu[i], 120, y, 12, Color.WHITE, state.selection == i, true);
        }
        text(c, "D-PAD: SELECT     CENTER: OK", 120, 294, 8, Color.LTGRAY, false, true);
        text(c, resourceStatus, 120, 309, 7, Color.GRAY, false, true);
    }

    private void drawField(Canvas c) {
        c.drawColor(Color.rgb(91, 119, 83));
        fill(c, 0, 0, 240, 92, Color.rgb(57, 83, 70));
        fill(c, 0, 92, 240, 320, Color.rgb(105, 129, 83));
        // Temporary terrain grid for validating the logical framebuffer and movement.
        for (int x = 0; x < 240; x += 24) line(c, x, 92, x, 320, Color.argb(45, 20, 45, 25));
        for (int y = 100; y < 320; y += 24) line(c, 0, y, 240, y, Color.argb(45, 20, 45, 25));
        fill(c, 7, 7, 233, 82, Color.argb(225, 18, 27, 30));
        text(c, "FIELD / INPUT TEST", 12, 22, 10, Color.WHITE, true, false);
        text(c, "HP 100/100     STAMINA 100", 12, 40, 8, Color.rgb(240, 232, 202), false, false);
        text(c, state.actionText, 12, 63, 8, Color.rgb(255, 222, 142), false, false);
        // Temporary marker, not an original Monster Hunter character sprite.
        fill(c, state.hunterX - 5, state.hunterY - 12, state.hunterX + 5, state.hunterY + 12, Color.rgb(45, 48, 54));
        fill(c, state.hunterX - 8, state.hunterY - 8, state.hunterX + 8, state.hunterY + 3, Color.rgb(190, 177, 132));
        fill(c, state.hunterX - 4, state.hunterY - 18, state.hunterX + 4, state.hunterY - 10, Color.rgb(205, 167, 126));
        text(c, "D-PAD MOVE  OK ATTACK", 120, 300, 8, Color.WHITE, true, true);
        text(c, "SOFT-L MENU   SOFT-R BACK", 120, 313, 7, Color.WHITE, false, true);
    }

    private void fill(Canvas c, float l, float t, float rr, float b, int color) {
        p.setColor(color); p.setStyle(Paint.Style.FILL); c.drawRect(l, t, rr, b, p);
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2, int color) {
        p.setColor(color); p.setStrokeWidth(1); c.drawLine(x1, y1, x2, y2, p);
    }
    private void text(Canvas c, String s, float x, float y, float size, int color, boolean bold, boolean center) {
        p.setColor(color); p.setTextSize(size); p.setTypeface(bold ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
        p.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT); c.drawText(s, x, y, p);
    }

    private static final class State {
        int scene = SCENE_TITLE;
        int selection = 0;
        int hunterX = 120;
        int hunterY = 205;
        long elapsed;
        String actionText = "READY";
    }
}
