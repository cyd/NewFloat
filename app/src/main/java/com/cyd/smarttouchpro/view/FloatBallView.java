package com.cyd.smarttouchpro.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;

import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Prefs;

/**
 * The floating ball. Handles drag / long press / double click / fling gestures and reports
 * everything to the service through {@link Listener}. Position persistence is delegated to the
 * service so that the ball and the service always agree on which orientation is active.
 */
@SuppressLint("AppCompatCustomView")
public class FloatBallView extends ImageView implements View.OnTouchListener {

    public interface Listener {
        void onBallDown();

        void onBallUp();

        int getLongPressTime();

        boolean isTempMoveEnabled();

        int getTempMoveTimeSec();

        boolean isHoldFunctionEnabled();

        boolean areHoldActionsEmpty();

        boolean isVibrateEnabled();

        boolean isLongpressVibrateEnabled();

        String getAction(String key);

        void onTapAction(boolean doubleTap);

        void onFlingSwipe(String key);

        void onFlingHide();

        void onLongPress(String action, boolean vibrate);

        void onHoldStart();

        void dispatchHoldSwipe(float dx, float dy);

        void onBallDrag(int x, int y);

        void onBallDragEnd(int x, int y, boolean landscapeAtDown);

        void onTempMoveTimeout();

        boolean isLandscapeNow();

        int getFlingThreshold();

        int clampX(int x);

        int clampY(int y);
    }

    private static final float SLOP = 50f;

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private GestureDetector gestureDetector;

    private float downRawX, downRawY, curRawX, curRawY;
    private float touchOffsetX, touchOffsetY;
    private boolean landscapeAtDown;
    private boolean positionLocked = true;
    private boolean longPressFired;
    private boolean holdActive;
    private boolean waitingSecondTap;

    private final Runnable singleTapRunnable = new Runnable() {
        @Override
        public void run() {
            waitingSecondTap = false;
            listener.onTapAction(false);
        }
    };

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (!positionLocked) {
                return;
            }
            boolean moved = Math.abs(curRawX - downRawX) > SLOP || Math.abs(curRawY - downRawY) > SLOP;
            if (moved) {
                if (!listener.isHoldFunctionEnabled() || listener.areHoldActionsEmpty()) {
                    // Move the ball to the finger and start dragging.
                    longPressFired = true;
                    listener.onLongPress(Actions.MOVE_POSITION, false);
                    listener.onBallDrag(listener.clampX((int) (curRawX - touchOffsetX)),
                            listener.clampY((int) (curRawY - touchOffsetY)));
                } else {
                    setScaleX(1.0f);
                    setScaleY(1.0f);
                    holdActive = true;
                    listener.onHoldStart();
                }
            } else {
                longPressFired = true;
                String action = listener.getAction(Prefs.KEY_LONG_PRESS);
                if (action == null) {
                    action = Actions.NONE;
                }
                boolean vibrate = listener.isLongpressVibrateEnabled() && !listener.isVibrateEnabled()
                        && !Actions.NONE.equals(action);
                listener.onLongPress(action, vibrate);
            }
        }
    };

    public FloatBallView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setScaleType(ScaleType.FIT_XY);
        setOnTouchListener(this);
        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                handleFling(e1, e2);
                return true;
            }
        });
    }

    public boolean getPositionLocked() {
        return positionLocked;
    }

    public void setPositionLocked(boolean locked) {
        this.positionLocked = locked;
    }

    public void setScaleFactor(float scale) {
        setScaleX(scale);
        setScaleY(scale);
    }

    private void handleFling(MotionEvent e1, MotionEvent e2) {
        if (e1 == null || e2 == null || !positionLocked) {
            return;
        }
        float up = e1.getY() - e2.getY();
        float down = e2.getY() - e1.getY();
        float left = e1.getX() - e2.getX();
        float right = e2.getX() - e1.getX();
        float absDx = Math.abs(e1.getX() - e2.getX());
        float absDy = Math.abs(e1.getY() - e2.getY());
        int threshold = listener.getFlingThreshold();

        if (up > SLOP && up <= threshold && absDx < up) {
            listener.onFlingSwipe(Prefs.KEY_SWIPE_UP);
            return;
        }
        if (up > threshold && absDx < up) {
            listener.onFlingHide();
            return;
        }
        if (down > SLOP && down <= threshold && absDx < down) {
            listener.onFlingSwipe(Prefs.KEY_SWIPE_DOWN);
            return;
        }
        if (down > threshold && absDx < down) {
            listener.onFlingHide();
            return;
        }
        if (left > SLOP && absDy < left) {
            listener.onFlingSwipe(Prefs.KEY_SWIPE_LEFT);
            return;
        }
        if (right > SLOP && absDy < right) {
            listener.onFlingSwipe(Prefs.KEY_SWIPE_RIGHT);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View v, MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            setScaleFactor(0.85f);
            listener.onBallDown();
            downRawX = curRawX = event.getRawX();
            downRawY = curRawY = event.getRawY();
            touchOffsetX = event.getX();
            touchOffsetY = event.getY();
            longPressFired = false;
            holdActive = false;
            landscapeAtDown = listener.isLandscapeNow();
            handler.removeCallbacks(longPressRunnable);
            handler.postDelayed(longPressRunnable, listener.getLongPressTime());
        } else if (action == MotionEvent.ACTION_MOVE) {
            curRawX = event.getRawX();
            curRawY = event.getRawY();
            if (!positionLocked) {
                listener.onBallDrag(listener.clampX((int) (curRawX - touchOffsetX)),
                        listener.clampY((int) (curRawY - touchOffsetY)));
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            setScaleFactor(1.0f);
            listener.onBallUp();
            handler.removeCallbacks(longPressRunnable);
            curRawX = event.getRawX();
            curRawY = event.getRawY();
            boolean moved = Math.abs(curRawX - downRawX) > SLOP || Math.abs(curRawY - downRawY) > SLOP;
            if (holdActive) {
                holdActive = false;
                if (action == MotionEvent.ACTION_UP) {
                    listener.dispatchHoldSwipe(curRawX - downRawX, curRawY - downRawY);
                }
                return true;
            }
            if (positionLocked) {
                if (action == MotionEvent.ACTION_UP && !longPressFired && !moved) {
                    handleTap();
                }
            } else {
                int x = listener.clampX((int) (curRawX - touchOffsetX));
                int y = listener.clampY((int) (curRawY - touchOffsetY));
                positionLocked = true;
                listener.onBallDragEnd(x, y, landscapeAtDown);
            }
        }
        if (gestureDetector != null) {
            gestureDetector.onTouchEvent(event);
        }
        return true;
    }

    private void handleTap() {
        String dbl = listener.getAction(Prefs.KEY_DOUBLE_CLICK);
        boolean hasDouble = dbl != null && !Actions.NONE.equals(dbl);
        if (!hasDouble) {
            listener.onTapAction(false);
            return;
        }
        if (waitingSecondTap) {
            waitingSecondTap = false;
            handler.removeCallbacks(singleTapRunnable);
            listener.onTapAction(true);
        } else {
            waitingSecondTap = true;
            handler.postDelayed(singleTapRunnable, 220L);
        }
    }
}
