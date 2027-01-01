package com.dishii.zelda3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.hardware.input.InputManager;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.libsdl.app.SDLActivity;

/**
 * What lies over the game on devices with a single screen: a button that opens the map of the
 * lower screen, and a joypad as long as no gamepad is connected. The game waits while the map is open.
 */
public class OneScreenOverlay extends FrameLayout implements InputManager.InputDeviceListener {

    private static final int PAD_B = 1, PAD_Y = 1 << 1, PAD_SELECT = 1 << 2, PAD_START = 1 << 3, PAD_UP = 1 << 4, PAD_DOWN = 1 << 5,
            PAD_LEFT = 1 << 6, PAD_RIGHT = 1 << 7, PAD_A = 1 << 8, PAD_X = 1 << 9, PAD_L = 1 << 10, PAD_R = 1 << 11;
    /** Not buttons of the joypad: the map and the settings of the game. */
    private static final int PAD_MAP = 1 << 12, PAD_SETTINGS = 1 << 13;
    /** Shape of the lower screen the map view is made for. */
    private static final float MAP_SHAPE = 1240f / 1080f;

    private final InputManager input;
    private final Buttons buttons;
    private final MinimapView map;
    private boolean gamepad;

    public OneScreenOverlay(Context context) {
        super(context);
        setMotionEventSplittingEnabled(false);
        buttons = new Buttons(context);
        addView(buttons, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        map = new MinimapView(context, false);
        map.setVisibility(GONE);
        addView(map, new LayoutParams(0, 0, Gravity.CENTER));
        input = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
        gamepad = hasGamepad();
        GameState.setHudHidden(false);  // the lower screen may have been here before and shown the hearts
    }

    /** Lets go of all buttons and closes the map. */
    public void release() {
        openMap(false);
        buttons.release();
    }

    /** Whether the joypad on the screen is left out. */
    protected boolean hasGamepad() {
        for (int id : input.getInputDeviceIds()) {
            InputDevice device = input.getInputDevice(id);
            if (device == null || device.isVirtual() || (device.getSources() & InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD) continue;
            if (device.hasKeys(KeyEvent.KEYCODE_BUTTON_A)[0]) return true;  // some phones call their fingerprint sensor a gamepad
        }
        return false;
    }

    private void openMap(boolean open) {
        map.setVisibility(open ? VISIBLE : GONE);
        buttons.invalidate();
        GameState.setHold(open);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        LayoutParams p = (LayoutParams) map.getLayoutParams();
        p.width = Math.min(Math.round(w * 0.86f), Math.round(h * MAP_SHAPE));  // there is always something beside it to tap on
        p.height = Math.min(h, Math.round(p.width / MAP_SHAPE));
        post(map::requestLayout);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        input.registerInputDeviceListener(this, null);
    }

    @Override
    protected void onDetachedFromWindow() {
        input.unregisterInputDeviceListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onInputDeviceAdded(int id) { gamepadsChanged(); }
    @Override public void onInputDeviceRemoved(int id) { gamepadsChanged(); }
    @Override public void onInputDeviceChanged(int id) { gamepadsChanged(); }

    private void gamepadsChanged() {
        boolean now = hasGamepad();
        if (now == gamepad) return;
        gamepad = now;
        buttons.release();
        buttons.invalidate();
    }

    /** The buttons themselves. Their places are in parts of the height, from the nearer side of the screen. */
    private final class Buttons extends View {
        private final int[] bits = { PAD_A, PAD_B, PAD_X, PAD_Y, PAD_L, PAD_R, PAD_SELECT, PAD_START, PAD_MAP, PAD_SETTINGS };
        private final String[] names = { "A", "B", "X", "Y", "L", "R", "SELECT", "START", "MAP", "MENU" };
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final float CROSS_X = 0.20f, CROSS_Y = 0.66f, CROSS_R = 0.17f, FACE_X = 0.22f, FACE_Y = 0.66f, FACE_OFF = 0.115f;
        private int held;

        Buttons(Context context) {
            super(context);
            text.setColor(0xD0FFFFFF);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTypeface(Typeface.DEFAULT_BOLD);
        }

        private boolean shown(int i) { return !gamepad || bits[i] == PAD_MAP; }

        private float x(int i) {
            float w = getWidth(), h = getHeight();
            switch (bits[i]) {
                case PAD_A: return w - (FACE_X - FACE_OFF) * h;
                case PAD_Y: return w - (FACE_X + FACE_OFF) * h;
                case PAD_B: case PAD_X: return w - FACE_X * h;
                case PAD_L: return 0.14f * h;
                case PAD_R: return w - 0.14f * h;
                case PAD_SELECT: return w / 2 - 0.27f * h;
                case PAD_START: return w / 2 - 0.09f * h;
                case PAD_MAP: return gamepad ? w / 2 : w / 2 + 0.09f * h;
                default: return w / 2 + 0.27f * h;
            }
        }

        private float y(int i) {
            float h = getHeight();
            switch (bits[i]) {
                case PAD_A: case PAD_Y: return FACE_Y * h;
                case PAD_B: return (FACE_Y + FACE_OFF) * h;
                case PAD_X: return (FACE_Y - FACE_OFF) * h;
                case PAD_L: case PAD_R: return 0.36f * h;
                default: return 0.95f * h;
            }
        }

        private float halfWidth(int i) { return (i < 4 ? 0.068f : i < 6 ? 0.10f : 0.080f) * getHeight(); }

        private float halfHeight(int i) { return (i < 4 ? 0.068f : i < 6 ? 0.045f : 0.030f) * getHeight(); }

        @Override
        protected void onDraw(Canvas canvas) {
            float h = getHeight();
            if (map.getVisibility() == VISIBLE) {
                canvas.drawColor(0xA0000000);
                text.setTextSize(0.07f * h);
                canvas.drawText("\u2715", getWidth() - 0.05f * h, 0.09f * h, text);
                return;
            }
            for (int i = 0; i < bits.length; i++) {
                if (!shown(i)) continue;
                float x = x(i), y = y(i), hw = halfWidth(i), hh = halfHeight(i);
                fill.setColor((held & bits[i]) != 0 ? 0x90FFFFFF : 0x50202020);
                canvas.drawRoundRect(x - hw, y - hh, x + hw, y + hh, hh, hh, fill);
                text.setTextSize((i < 4 ? 0.055f : i < 6 ? 0.045f : 0.028f) * h);
                canvas.drawText(names[i], x, y - (text.ascent() + text.descent()) / 2, text);
            }
            if (gamepad) return;
            float cx = CROSS_X * h, cy = CROSS_Y * h, r = CROSS_R * h, arm = r * 0.36f;
            fill.setColor(0x50202020);
            canvas.drawRoundRect(cx - r, cy - arm, cx + r, cy + arm, arm / 2, arm / 2, fill);
            canvas.drawRoundRect(cx - arm, cy - r, cx + arm, cy + r, arm / 2, arm / 2, fill);
            fill.setColor(0x90FFFFFF);
            int dx = ((held & PAD_RIGHT) != 0 ? 1 : 0) - ((held & PAD_LEFT) != 0 ? 1 : 0), dy = ((held & PAD_DOWN) != 0 ? 1 : 0) - ((held & PAD_UP) != 0 ? 1 : 0);
            canvas.drawCircle(cx + dx * r * 0.62f, cy + dy * r * 0.62f, arm * 0.7f, fill);
        }

        private int at(float x, float y) {
            for (int i = 0; i < bits.length; i++) {
                float slack = 0.02f * getHeight();
                if (shown(i) && Math.abs(x - x(i)) < halfWidth(i) + slack && Math.abs(y - y(i)) < halfHeight(i) + slack) return bits[i];
            }
            if (gamepad) return 0;
            float dx = x - CROSS_X * getHeight(), dy = y - CROSS_Y * getHeight(), far = (float) Math.hypot(dx, dy), r = CROSS_R * getHeight();
            if (far > r * 1.5f || far < r * 0.18f) return 0;
            float part = far * 0.38f;  // eight directions of the same width
            return (dx > part ? PAD_RIGHT : dx < -part ? PAD_LEFT : 0) | (dy > part ? PAD_DOWN : dy < -part ? PAD_UP : 0);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            int action = ev.getActionMasked(), now = 0;
            if (map.getVisibility() == VISIBLE) {  // beside the map
                if (action == MotionEvent.ACTION_DOWN) openMap(false);
                return true;
            }
            for (int i = 0; i < ev.getPointerCount(); i++) {
                boolean lifted = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                        || (action == MotionEvent.ACTION_POINTER_UP && i == ev.getActionIndex());
                if (!lifted) now |= at(ev.getX(i), ev.getY(i));
            }
            int fresh = now & ~held;
            hold(now);
            if ((fresh & PAD_SETTINGS) != 0) {
                SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_ESCAPE);
                SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_ESCAPE);
            }
            if ((fresh & PAD_MAP) != 0) {
                release();
                openMap(true);
            }
            return true;
        }

        private void hold(int now) {
            if (now == held) return;
            held = now;
            GameState.setPad(now & (PAD_MAP - 1));
            invalidate();
        }

        void release() { hold(0); }
    }
}
