package com.yanza.pocketduel.monsterhunter;

import android.content.Context;
import android.graphics.Bitmap;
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
    private MonsterHunterAssetCatalog assets;
    private MonsterHunterMapData mapData;
    private MonsterHunterMbacResource geometryData;
    private MonsterHunterMtraResource animationData;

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

    public void setAssetCatalog(MonsterHunterAssetCatalog catalog) {
        assets = catalog;
        resourceStatus = catalog.getImageCount() + " ORIGINAL IMAGES DECODED";
        postInvalidate();
    }

    public void setMapData(MonsterHunterMapData map) {
        mapData = map;
        if (mapData != null) {
            resourceStatus = assets.getImageCount() + " IMAGES / MAP " + mapData.getWidth()
                    + "x" + mapData.getHeight();
        }
        postInvalidate();
    }

    public void setGeometryResource(MonsterHunterMbacResource geometry) {
        geometryData = geometry;
        if (geometryData != null) {
            resourceStatus = assets.getImageCount() + " IMG / MBAC v"
                    + geometryData.getVersion() + " / V" + geometryData.getVertexCount()
                    + " T" + geometryData.getTriangleCount() + " Q"
                    + geometryData.getQuadCount() + " B" + geometryData.getBoneCount();
        }
        postInvalidate();
    }

    public void setAnimationResource(MonsterHunterMtraResource animation) {
        animationData = animation;
        if (animationData != null) {
            resourceStatus = assets.getImageCount() + " IMG / MBAC v"
                    + (geometryData == null ? "?" : geometryData.getVersion())
                    + " / MTRA v" + animationData.getFormatVersion()
                    + " / BONES " + (geometryData == null ? "?" : geometryData.getBoneCount());
        }
        postInvalidate();
    }

    public void setResourceBanks(MonsterHunterIndexedBank enemy, MonsterHunterIndexedBank palette) {
        if (enemy != null && palette != null) {
            resourceStatus = assets.getImageCount() + " IMG / MBAC v"
                    + (geometryData == null ? "?" : geometryData.getVersion())
                    + " V" + (geometryData == null ? "?" : geometryData.getVertexCount())
                    + " / MTRA v" + (animationData == null ? "?" : animationData.getFormatVersion())
                    + " / BANKS " + enemy.size() + "+" + palette.size();
        }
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
        c.drawColor(Color.rgb(12, 17, 20));
        fill(c, 0, 0, 240, 320, Color.rgb(27, 35, 31));
        drawImage(c, 0, 15, 17, 225, 164);
        fill(c, 20, 178, 220, 289, Color.argb(220, 12, 18, 18));
        String[] menu = {"NEW GAME", "CONTINUE", "OPTIONS"};
        for (int i = 0; i < menu.length; i++) {
            int y = 207 + i * 34;
            if (state.selection == i) {
                fill(c, 39, y - 17, 201, y + 8, Color.rgb(91, 72, 34));
                text(c, ">", 51, y, 13, Color.rgb(255, 224, 139), true, false);
            }
            text(c, menu[i], 120, y, 12, Color.WHITE, state.selection == i, true);
        }
        text(c, "D-PAD SELECT   CENTER CONFIRM", 120, 302, 7, Color.LTGRAY, false, true);
        text(c, resourceStatus, 120, 314, 7, Color.rgb(179, 205, 169), false, true);
    }

    private void drawField(Canvas c) {
        c.drawColor(Color.rgb(35, 48, 39));
        drawImage(c, 2, 0, 67, 240, 291);
        fill(c, 0, 0, 240, 66, Color.argb(205, 10, 15, 17));
        drawImage(c, 5, 8, 5, 232, 67);
        text(c, "HUNTER", 45, 25, 8, Color.WHITE, true, false);
        text(c, "HP", 13, 43, 7, Color.WHITE, true, false);
        fill(c, 34, 36, 112, 43, Color.rgb(70, 20, 16));
        fill(c, 34, 36, 108, 43, Color.rgb(190, 46, 31));
        text(c, "ST", 121, 43, 7, Color.WHITE, true, false);
        fill(c, 139, 36, 211, 43, Color.rgb(28, 47, 19));
        fill(c, 139, 36, 204, 43, Color.rgb(125, 175, 56));
        text(c, state.actionText, 13, 58, 7, Color.rgb(255, 235, 177), false, false);
        // Temporary movement marker: original 3D player model is not yet decoded.
        fill(c, state.hunterX - 5, state.hunterY - 12, state.hunterX + 5, state.hunterY + 12, Color.rgb(45, 48, 54));
        fill(c, state.hunterX - 8, state.hunterY - 8, state.hunterX + 8, state.hunterY + 3, Color.rgb(190, 177, 132));
        fill(c, state.hunterX - 4, state.hunterY - 18, state.hunterX + 4, state.hunterY - 10, Color.rgb(205, 167, 126));
        drawImage(c, 22, 171, 214, 234, 285);
        fill(c, 0, 291, 240, 320, Color.argb(225, 12, 18, 18));
        text(c, "D-PAD MOVE   OK ACTION", 120, 303, 8, Color.WHITE, true, true);
        text(c, "SOFT-L MENU   SOFT-R BACK", 120, 315, 7, Color.LTGRAY, false, true);
    }

    private void drawImage(Canvas canvas, int index, float left, float top, float right, float bottom) {
        if (assets == null) return;
        Bitmap bitmap = assets.getImage(index);
        if (bitmap == null || bitmap.isRecycled()) return;
        p.setColor(Color.WHITE);
        p.setAlpha(255);
        p.setStyle(Paint.Style.FILL);
        p.setFilterBitmap(false);
        canvas.drawBitmap(bitmap, null, new RectF(left, top, right, bottom), p);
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
