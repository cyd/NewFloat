package com.cyd.smarttouchpro.service;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.camera2.CameraManager;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.App;
import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.QuickActions;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;
import com.cyd.smarttouchpro.activity.AppPanelActivity;
import com.cyd.smarttouchpro.activity.QuickSettingActivity;
import com.cyd.smarttouchpro.view.AppPanelView;
import com.cyd.smarttouchpro.view.FloatBallView;
import com.cyd.smarttouchpro.view.QuickPanelView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Accessibility service that owns the floating ball, the quick setting panel and the app panel.
 *
 * <p>All position handling goes through {@link #updateScreenBounds()} / {@link #applyOrientationInternal()}.
 * The orientation is derived from the display rotation (the same signal used for layout bounds), and
 * portrait / landscape positions are stored separately and clamped to the current screen, so a
 * landscape session (e.g. the camera forcing landscape) can never overwrite or invalidate the
 * portrait position.</p>
 */
public class FloatService extends AccessibilityService implements
        FloatBallView.Listener, QuickPanelView.Listener, AppPanelView.Listener {

    private static final int NOTIFICATION_ID = 25278;
    private static final int PANEL_SIZE_DP = 210;
    private static final int HIDDEN_NONE = -1;
    private static final int HIDDEN_LANDSCAPE = 0;
    private static final int HIDDEN_STATUS_BAR = 1;
    private static final int HIDDEN_APP = 2;

    private static final String[] GESTURE_KEYS = {
            Prefs.KEY_SINGLE_CLICK, Prefs.KEY_DOUBLE_CLICK, Prefs.KEY_LONG_PRESS,
            Prefs.KEY_SWIPE_UP, Prefs.KEY_SWIPE_DOWN, Prefs.KEY_SWIPE_LEFT, Prefs.KEY_SWIPE_RIGHT,
            Prefs.KEY_SWIPE_UP_HOLD, Prefs.KEY_SWIPE_DOWN_HOLD, Prefs.KEY_SWIPE_LEFT_HOLD, Prefs.KEY_SWIPE_RIGHT_HOLD,
            Prefs.KEY_APP_PANEL_AGAIN, Prefs.KEY_QS_PANEL_AGAIN
    };
    private static final String[] GESTURE_DEFAULTS = {
            Actions.BACK, Actions.NONE, Actions.MOVE_POSITION,
            Actions.LOCK, Actions.QUICK_SETTING, Actions.HOME, Actions.APP_PANEL,
            Actions.NONE, Actions.NONE, Actions.NONE, Actions.NONE,
            Actions.RECENTS, Actions.NOTIFICATION
    };

    private final Map<String, String> gestureActions = new HashMap<>();
    private final List<String> quickActions = new ArrayList<>();
    private final List<String> appPanelValues = new ArrayList<>();
    private final List<String> hiddenApps = new ArrayList<>();
    private final List<String> launcherPackages = new ArrayList<>();

    private WindowManager wm;
    private WindowManager.LayoutParams ballParams;
    private FloatBallView ball;
    private QuickPanelView quickPanel;
    private AppPanelView appPanel;
    private boolean ballAttached;
    private boolean quickPanelAttached;
    private boolean appPanelAttached;

    private NotificationManager notificationManager;
    private DisplayManager displayManager;
    private CameraManager cameraManager;
    private String torchCameraId;
    private Handler handler;
    private Vibrator vibrator;
    private SharedPreferences prefs;

    // settings
    private boolean autoHide;
    private boolean manualHide;
    private boolean antiBurn;
    private boolean tempMove;
    private boolean coverByInput;
    private boolean vibrateEnabled;
    private boolean longpressVibrate;
    private boolean holdEnabled;
    private boolean idleAlphaEnabled;
    private boolean topLevelShow = true;
    private boolean keyguardHidden;
    private boolean screenOffSeen;
    private boolean keepScreenOn;
    private boolean torchOn;
    private int alpha = 255;
    private int idleAlpha = 128;
    private int vibrateLen = 30;
    private int longPressTime = 300;
    private int tempMoveTime = 2;
    private int tempHideTime = 3;
    private int idleAlphaTime = 5;

    // screen / state
    private int screenW;
    private int screenH;
    private int flingThreshold;
    private boolean landscape;
    private int hiddenReason = HIDDEN_NONE;
    private boolean tempHidden;
    private String currentPkg;
    private String prevPkg;

    private final Runnable antiBurnRunnable = new Runnable() {
        @Override
        public void run() {
            if (!antiBurn || wm == null || ball == null || !ballAttached || ballParams == null) {
                return;
            }
            int dx = (int) (Math.random() * 40) - 20;
            int dy = (int) (Math.random() * 40) - 20;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(ballParams);
            lp.x = clampX(ballParams.x + dx);
            lp.y = clampY(ballParams.y + dy);
            try {
                wm.updateViewLayout(ball, lp);
            } catch (Exception ignored) {
            }
            handler.postDelayed(this, 60000L);
        }
    };

    private final Runnable idleAlphaRunnable = new Runnable() {
        @Override
        public void run() {
            if (idleAlphaEnabled && ball != null) {
                ball.setImageAlpha(idleAlpha);
            }
        }
    };

    private final Runnable quickPanelAutoClose = new Runnable() {
        @Override
        public void run() {
            closeQuickPanel();
        }
    };

    private final Runnable appPanelAutoClose = new Runnable() {
        @Override
        public void run() {
            closeAppPanel();
        }
    };

    private final Runnable tempHideRunnable = new Runnable() {
        @Override
        public void run() {
            if (tempHidden) {
                tempHidden = false;
                applyBallVisibility();
            }
        }
    };

    private final Runnable tempMoveRunnable = new Runnable() {
        @Override
        public void run() {
            if (tempMove) {
                restorePosition();
                if (ball != null) {
                    ball.setPositionLocked(true);
                }
            }
        }
    };

    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int displayId) {
        }

        @Override
        public void onDisplayRemoved(int displayId) {
        }

        @Override
        public void onDisplayChanged(int displayId) {
            if (displayId != Display.DEFAULT_DISPLAY || handler == null) {
                return;
            }
            handler.post(new Runnable() {
                @Override
                public void run() {
                    applyOrientationIfNeeded();
                }
            });
        }
    };

    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeUnavailable(String cameraId) {
            torchOn = false;
        }

        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (cameraId != null && cameraId.equals(torchCameraId)) {
                torchOn = enabled;
                refreshQuickPanel();
            }
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            onEvent(intent);
        }
    };

    /** System broadcasts (screen on/off, user present) are delivered to exported receivers. */
    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            onEvent(intent);
        }
    };

    private final Runnable unlockCheckRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isKeyguardLocked()) {
                onUserPresent(false);
            }
        }
    };

    // ---------------------------------------------------------------------------------------------
    // lifecycle
    // ---------------------------------------------------------------------------------------------

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        prefs = Prefs.get(this);
        notificationManager = getSystemService(NotificationManager.class);
        vibrator = getSystemService(Vibrator.class);
        displayManager = getSystemService(DisplayManager.class);
        cameraManager = getSystemService(CameraManager.class);
        loadPrefs();
        loadLists();
        registerReceiver();
        registerTorchCallback();
        if (displayManager != null) {
            displayManager.registerDisplayListener(displayListener, handler);
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
        }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (ball != null) {
            removeBall();
        }
        loadPrefs();
        loadLists();
        updateScreenBounds();

        ballParams = new WindowManager.LayoutParams();
        ballParams.format = PixelFormat.TRANSLUCENT;
        ballParams.flags = baseFlags();
        ballParams.gravity = Gravity.TOP | Gravity.START;
        int size = ResUtils.dp(this, prefs.getInt(Prefs.KEY_BUTTON_SIZE, 25) + 25);
        ballParams.width = size;
        ballParams.height = size;
        int[] pos = loadPosition(landscape, size);
        ballParams.x = pos[0];
        ballParams.y = pos[1];

        ball = new FloatBallView(this, this);
        ball.setImageDrawable(ResUtils.loadBallIcon(this, prefs));
        ball.setImageAlpha(alpha);
        addBallView();
        keyguardHidden = topLevelShow && isKeyguardLocked();
        scheduleIdleAlpha();
        scheduleAntiBurn();
        updateVisibilityAfterOrientation();
        applyBallVisibility();
    }

    private int overlayWindowType() {
        return topLevelShow
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
    }

    private boolean addBallView() {
        if (wm == null || ball == null || ballParams == null) {
            return false;
        }
        ballParams.type = overlayWindowType();
        try {
            wm.addView(ball, ballParams);
            ballAttached = true;
            return true;
        } catch (Exception e) {
            // If the accessibility overlay type is rejected, fall back to the application overlay
            // type when the overlay permission is available.
            if (ballParams.type == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) {
                ballParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                try {
                    wm.addView(ball, ballParams);
                    ballAttached = true;
                    return true;
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
            } else {
                e.printStackTrace();
            }
        }
        ballAttached = false;
        return false;
    }

    private boolean isKeyguardLocked() {
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Exception e) {
            return false;
        }
    }

    private void applyBallVisibility() {
        if (ball == null) {
            return;
        }
        boolean visible = hiddenReason == HIDDEN_NONE && !tempHidden && !keyguardHidden;
        ball.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /**
     * Restores the ball after the keyguard is gone.
     *
     * @param force true when triggered by ACTION_USER_PRESENT: the broadcast means the keyguard is
     *              being dismissed, but KeyguardManager.isKeyguardLocked() can still return true for
     *              a short moment on some OEM builds, so do not gate on it.
     */
    private void onUserPresent(boolean force) {
        if (!force && isKeyguardLocked()) {
            return;
        }
        boolean restoreNeeded = force || keyguardHidden || screenOffSeen;
        keyguardHidden = false;
        screenOffSeen = false;
        if (handler != null) {
            handler.removeCallbacks(unlockCheckRunnable);
        }
        updateVisibilityAfterOrientation();
        if (hiddenReason == HIDDEN_NONE && !tempHidden) {
            if (restoreNeeded) {
                // The system may hide accessibility overlay windows while the keyguard is shown,
                // and a plain setVisibility(VISIBLE) is not always enough to bring them back.
                // Re-attaching the window guarantees the ball is visible again after unlocking.
                reattachBall();
            } else {
                applyBallVisibility();
            }
            scheduleIdleAlpha();
        }
    }

    private void reattachBall() {
        if (wm == null || ball == null || ballParams == null) {
            return;
        }
        removeBall();
        ball.setVisibility(View.VISIBLE);
        addBallView();
        applyBallVisibility();
    }

    @Override
    public void onDestroy() {
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        try {
            unregisterReceiver(receiver);
        } catch (Exception ignored) {
        }
        try {
            unregisterReceiver(systemReceiver);
        } catch (Exception ignored) {
        }
        if (displayManager != null) {
            try {
                displayManager.unregisterDisplayListener(displayListener);
            } catch (Exception ignored) {
            }
        }
        unregisterTorchCallback();
        removeBall();
        if (quickPanel != null) {
            removePanelView(quickPanel);
        }
        if (appPanel != null) {
            removePanelView(appPanel);
        }
        quickPanelAttached = false;
        appPanelAttached = false;
        if (notificationManager != null) {
            notificationManager.cancel(NOTIFICATION_ID);
        }
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {
    }

    private void removeBall() {
        if (wm != null && ball != null && ballAttached) {
            try {
                wm.removeViewImmediate(ball);
            } catch (Exception ignored) {
            }
        }
        ballAttached = false;
    }

    private void removePanelView(View view) {
        if (wm != null && view != null) {
            try {
                wm.removeViewImmediate(view);
            } catch (Exception ignored) {
            }
        }
    }

    private int baseFlags() {
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        if (coverByInput) {
            flags |= WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM;
        }
        if (keepScreenOn) {
            flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        }
        return flags;
    }

    private void registerReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Events.SHOW_BUTTON_AGAIN);
        filter.addAction(Events.GESTURE_CHANGED);
        filter.addAction(Events.HIDDEN_APPS_CHANGED);
        filter.addAction(Events.QUICK_SETTING_CHANGED);
        filter.addAction(Events.PANEL_APP_CHANGED);
        filter.addAction(Events.UI_SETTING_CHANGED);
        filter.addAction(Events.SIZE_ALPHA_CHANGED);
        filter.addAction(Events.UPDATE_ICON);
        filter.addAction(Events.TIME_SETTING_UPDATE);
        filter.addAction(Events.HOLD_CHANGED);
        filter.addAction(Events.LAUNCH_RECENT_APPS);
        registerAppReceiver(filter);

        IntentFilter systemFilter = new IntentFilter();
        systemFilter.addAction(Intent.ACTION_SCREEN_OFF);
        systemFilter.addAction(Intent.ACTION_SCREEN_ON);
        systemFilter.addAction(Intent.ACTION_USER_PRESENT);
        ContextCompat.registerReceiver(this, systemReceiver, systemFilter, ContextCompat.RECEIVER_EXPORTED);

        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addDataScheme("package");
        registerAppReceiver(pkgFilter);
    }

    /** Same-app broadcasts only. */
    private void registerAppReceiver(IntentFilter filter) {
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private void registerTorchCallback() {
        if (cameraManager == null) {
            return;
        }
        try {
            String[] ids = cameraManager.getCameraIdList();
            if (ids != null && ids.length > 0) {
                torchCameraId = ids[0];
                cameraManager.registerTorchCallback(torchCallback, handler);
            }
        } catch (Exception ignored) {
        }
    }

    private void unregisterTorchCallback() {
        if (cameraManager != null) {
            try {
                cameraManager.unregisterTorchCallback(torchCallback);
            } catch (Exception ignored) {
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // preferences
    // ---------------------------------------------------------------------------------------------

    private void loadPrefs() {
        autoHide = prefs.getBoolean(Prefs.KEY_AUTO_HIDE, false);
        manualHide = prefs.getBoolean(Prefs.KEY_MANUAL_HIDE, true);
        antiBurn = prefs.getBoolean(Prefs.KEY_ANTI_BURN, false);
        tempMove = prefs.getBoolean(Prefs.KEY_TEMP_MOVE, false);
        coverByInput = prefs.getBoolean(Prefs.KEY_COVER_BY_INPUT, false);
        vibrateEnabled = prefs.getBoolean(Prefs.KEY_VIBRATE, false);
        longpressVibrate = prefs.getBoolean(Prefs.KEY_LONGPRESS_VIBRATE, false);
        holdEnabled = prefs.getBoolean(Prefs.KEY_HOLD_FUNCTION, false);
        idleAlphaEnabled = prefs.getBoolean(Prefs.KEY_IDLE_ALPHA, false);
        topLevelShow = prefs.getBoolean(Prefs.KEY_TOP_LEVEL_SHOW, true);
        alpha = prefs.getInt(Prefs.KEY_BUTTON_ALPHA, 255);
        idleAlpha = prefs.getInt(Prefs.KEY_BUTTON_ALPHA_IDLE, 128);
        vibrateLen = prefs.getInt(Prefs.KEY_VIBRATE_LENGTH, 30);
        longPressTime = prefs.getInt(Prefs.KEY_LONG_PRESS_TIME, 300);
        tempMoveTime = prefs.getInt(Prefs.KEY_TEMP_MOVE_TIME, 2);
        tempHideTime = prefs.getInt(Prefs.KEY_TEMP_HIDE_TIME, 3);
        idleAlphaTime = prefs.getInt(Prefs.KEY_IDLE_ALPHA_TIME, 5);
        loadGestureActions();
    }

    private void loadGestureActions() {
        gestureActions.clear();
        for (int i = 0; i < GESTURE_KEYS.length; i++) {
            String value = Actions.normalize(prefs.getString(GESTURE_KEYS[i], GESTURE_DEFAULTS[i]));
            gestureActions.put(GESTURE_KEYS[i], value);
        }
    }

    private void loadLists() {
        quickActions.clear();
        for (int i = 1; i <= 8; i++) {
            quickActions.add(prefs.getString(Prefs.KEY_QS_PREFIX + i, Actions.NONE));
        }
        appPanelValues.clear();
        for (int i = 1; i <= 8; i++) {
            appPanelValues.add(prefs.getString(Prefs.KEY_APP_PREFIX + i, ""));
        }
        loadHiddenApps();
        loadLauncherPackages();
    }

    private void loadHiddenApps() {
        hiddenApps.clear();
        String value = prefs.getString(Prefs.KEY_HIDDEN_APPS, "");
        if (!value.isEmpty()) {
            for (String s : value.split(";")) {
                if (!s.isEmpty()) {
                    hiddenApps.add(s);
                }
            }
        }
    }

    private void loadLauncherPackages() {
        launcherPackages.clear();
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> list = getPackageManager().queryIntentActivities(intent, 0);
            if (list != null) {
                for (ResolveInfo info : list) {
                    if (info.activityInfo != null) {
                        launcherPackages.add(info.activityInfo.packageName);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void onEvent(Intent intent) {
        String action = intent.getAction();
        if (Events.SHOW_BUTTON_AGAIN.equals(action)) {
            if (hiddenReason != HIDDEN_NONE) {
                showBall();
            }
        } else if (Events.GESTURE_CHANGED.equals(action)) {
            String key = intent.getStringExtra("key_changed");
            String value = Actions.normalize(intent.getStringExtra("key_new_value"));
            if (key != null) {
                gestureActions.put(key, value);
            }
        } else if (Events.HIDDEN_APPS_CHANGED.equals(action)) {
            loadHiddenApps();
        } else if (Events.QUICK_SETTING_CHANGED.equals(action)) {
            for (int i = 1; i <= 8; i++) {
                quickActions.set(i - 1, prefs.getString(Prefs.KEY_QS_PREFIX + i, Actions.NONE));
            }
            if (quickPanel != null) {
                quickPanel.setActions(quickActions);
                quickPanel.refresh();
            }
        } else if (Events.PANEL_APP_CHANGED.equals(action)) {
            for (int i = 1; i <= 8; i++) {
                appPanelValues.set(i - 1, prefs.getString(Prefs.KEY_APP_PREFIX + i, ""));
            }
            if (appPanel != null) {
                appPanel.setValues(appPanelValues);
                appPanel.refresh();
            }
        } else if (Events.UI_SETTING_CHANGED.equals(action)) {
            onUiSettingChanged(intent.getStringExtra("key_changed"), intent.getBooleanExtra("key_new_value", false));
        } else if (Events.SIZE_ALPHA_CHANGED.equals(action)) {
            onSizeAlphaChanged(intent.getStringExtra("key_changed"), intent.getIntExtra("key_new_value", 0));
        } else if (Events.UPDATE_ICON.equals(action)) {
            if (ball != null) {
                ball.setImageDrawable(ResUtils.loadBallIcon(this, prefs));
            }
        } else if (Events.TIME_SETTING_UPDATE.equals(action)) {
            longPressTime = prefs.getInt(Prefs.KEY_LONG_PRESS_TIME, 300);
            tempMoveTime = prefs.getInt(Prefs.KEY_TEMP_MOVE_TIME, 2);
            tempHideTime = prefs.getInt(Prefs.KEY_TEMP_HIDE_TIME, 3);
            idleAlphaTime = prefs.getInt(Prefs.KEY_IDLE_ALPHA_TIME, 5);
        } else if (Events.HOLD_CHANGED.equals(action)) {
            holdEnabled = prefs.getBoolean(Prefs.KEY_HOLD_FUNCTION, false);
        } else if (Events.LAUNCH_RECENT_APPS.equals(action)) {
            performGlobalAction(GLOBAL_ACTION_RECENTS);
        } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
            screenOffSeen = true;
            handler.removeCallbacks(antiBurnRunnable);
            if (keepScreenOn) {
                setKeepScreenOn(false, true);
            }
            if (topLevelShow && isKeyguardLocked()) {
                keyguardHidden = true;
                closePanels();
                applyBallVisibility();
            }
        } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
            scheduleAntiBurn();
            handler.removeCallbacks(unlockCheckRunnable);
            if (keyguardHidden || screenOffSeen) {
                handler.postDelayed(unlockCheckRunnable, 500L);
                handler.postDelayed(unlockCheckRunnable, 1500L);
            }
        } else if (Intent.ACTION_USER_PRESENT.equals(action)) {
            onUserPresent(true);
        } else if (Intent.ACTION_PACKAGE_ADDED.equals(action) || Intent.ACTION_PACKAGE_REMOVED.equals(action)) {
            loadLauncherPackages();
            if (appPanel != null) {
                appPanel.refresh();
            }
        }
    }

    private void onUiSettingChanged(String key, boolean value) {
        if (key == null) {
            return;
        }
        switch (key) {
            case Prefs.KEY_AUTO_HIDE:
                autoHide = value;
                updateVisibilityAfterOrientation();
                break;
            case Prefs.KEY_MANUAL_HIDE:
                manualHide = value;
                break;
            case Prefs.KEY_TEMP_MOVE:
                tempMove = value;
                break;
            case Prefs.KEY_ANTI_BURN:
                antiBurn = value;
                handler.removeCallbacks(antiBurnRunnable);
                if (value) {
                    scheduleAntiBurn();
                } else {
                    updateBallLayout();
                }
                break;
            case Prefs.KEY_COVER_BY_INPUT:
                coverByInput = value;
                if (ballParams != null) {
                    ballParams.flags = baseFlags();
                    updateBallLayout();
                }
                break;
            case Prefs.KEY_VIBRATE:
                vibrateEnabled = value;
                break;
            case Prefs.KEY_LONGPRESS_VIBRATE:
                longpressVibrate = value;
                break;
            case Prefs.KEY_IDLE_ALPHA:
                idleAlphaEnabled = value;
                if (ball != null) {
                    if (value) {
                        scheduleIdleAlpha();
                    } else {
                        handler.removeCallbacks(idleAlphaRunnable);
                        ball.setImageAlpha(alpha);
                    }
                }
                break;
            case Prefs.KEY_TOP_LEVEL_SHOW:
                topLevelShow = value;
                applyWindowTypeChange();
                break;
            default:
                break;
        }
    }

    private void applyWindowTypeChange() {
        if (wm == null || ball == null || ballParams == null) {
            return;
        }
        closePanels();
        removeBall();
        if (!addBallView()) {
            return;
        }
        keyguardHidden = topLevelShow && isKeyguardLocked();
        updateVisibilityAfterOrientation();
        applyBallVisibility();
        scheduleIdleAlpha();
    }

    private void onSizeAlphaChanged(String key, int value) {
        if (key == null) {
            return;
        }
        switch (key) {
            case Prefs.KEY_BUTTON_SIZE:
                resizeBall(ResUtils.dp(this, value + 25));
                break;
            case Prefs.KEY_BUTTON_ALPHA:
                alpha = value;
                if (ball != null) {
                    ball.setImageAlpha(value);
                    scheduleIdleAlpha();
                }
                break;
            case Prefs.KEY_BUTTON_ALPHA_IDLE:
                idleAlpha = value;
                if (ball != null && idleAlphaEnabled) {
                    ball.setImageAlpha(value);
                }
                break;
            case Prefs.KEY_VIBRATE_LENGTH:
                vibrateLen = value;
                break;
            default:
                break;
        }
    }

    private void resizeBall(int newSize) {
        if (ballParams == null || ball == null || !ballAttached) {
            return;
        }
        int oldW = ballParams.width;
        int oldH = ballParams.height;
        if (oldW == newSize && oldH == newSize) {
            return;
        }
        int centerX = ballParams.x + oldW / 2;
        int centerY = ballParams.y + oldH / 2;
        ballParams.width = newSize;
        ballParams.height = newSize;
        ballParams.x = clampX(centerX - newSize / 2);
        ballParams.y = clampY(centerY - newSize / 2);
        updateBallLayout();
        savePositionFor(landscape, ballParams.x, ballParams.y);
    }

    // ---------------------------------------------------------------------------------------------
    // orientation & position handling (the camera rotation bug fix)
    // ---------------------------------------------------------------------------------------------

    private int getDisplayRotation() {
        try {
            Display display = displayManager != null ? displayManager.getDisplay(Display.DEFAULT_DISPLAY) : null;
            if (display != null) {
                return display.getRotation();
            }
        } catch (Exception ignored) {
        }
        try {
            if (wm != null) {
                return wm.getDefaultDisplay().getRotation();
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private boolean computeLandscape() {
        int rotation = getDisplayRotation();
        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            return true;
        }
        if (rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180) {
            return false;
        }
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Refreshes screenW / screenH / landscape / flingThreshold from the system. */
    private void updateScreenBounds() {
        int w = 0;
        int h = 0;
        if (Build.VERSION.SDK_INT >= 30 && wm != null) {
            try {
                WindowMetrics metrics = wm.getCurrentWindowMetrics();
                Rect bounds = metrics.getBounds();
                w = bounds.width();
                h = bounds.height();
            } catch (Exception ignored) {
            }
        }
        if (w <= 0 || h <= 0) {
            try {
                Point p = new Point();
                if (wm != null) {
                    wm.getDefaultDisplay().getRealSize(p);
                }
                w = p.x;
                h = p.y;
            } catch (Exception ignored) {
            }
        }
        if (w <= 0 || h <= 0) {
            w = getResources().getDisplayMetrics().widthPixels;
            h = getResources().getDisplayMetrics().heightPixels;
        }
        screenW = w;
        screenH = h;
        landscape = computeLandscape();
        // Matches the original gesture threshold: 2/5 of the current display height.
        flingThreshold = (h * 2) / 5;
    }

    private int orientationRetryCount;

    private final Runnable orientationRetry = new Runnable() {
        @Override
        public void run() {
            applyOrientationIfNeeded();
        }
    };

    private void applyOrientationIfNeeded() {
        if (wm == null || ballParams == null) {
            return;
        }
        int oldW = screenW;
        int oldH = screenH;
        boolean oldLandscape = landscape;
        updateScreenBounds();
        // Window metrics and display rotation can be delivered in different frames while the
        // camera rotates the display. If they disagree, wait a little for the system to settle
        // instead of computing a position from stale bounds.
        boolean mismatch = Math.abs(screenW - screenH) > 50 && ((screenW > screenH) != landscape);
        if (mismatch) {
            if (orientationRetryCount < 12) {
                orientationRetryCount++;
                handler.removeCallbacks(orientationRetry);
                handler.postDelayed(orientationRetry, 120L);
                return;
            }
            orientationRetryCount = 0;
            applyOrientationInternal();
            return;
        }
        orientationRetryCount = 0;
        if (oldW == screenW && oldH == screenH && oldLandscape == landscape) {
            return;
        }
        applyOrientationInternal();
    }

    private void applyOrientationInternal() {
        if (wm == null || ballParams == null) {
            return;
        }
        // Cancel pending temp move so the orientation specific saved position wins.
        if (handler != null) {
            handler.removeCallbacks(tempMoveRunnable);
        }
        closeQuickPanel();
        closeAppPanel();

        int size = ResUtils.dp(this, prefs.getInt(Prefs.KEY_BUTTON_SIZE, 25) + 25);
        ballParams.width = size;
        ballParams.height = size;
        int[] pos = loadPosition(landscape, size);
        ballParams.x = pos[0];
        ballParams.y = pos[1];
        updateBallLayout();
        // Keep the stored value consistent with what is actually displayed.
        savePositionFor(landscape, ballParams.x, ballParams.y);
        if (ball != null) {
            ball.setPositionLocked(true);
        }
        updateVisibilityAfterOrientation();
        refreshQuickPanel();
    }

    private int[] loadPosition(boolean land, int size) {
        String keyX = land ? Prefs.KEY_X_LAND : Prefs.KEY_X_PORT;
        String keyY = land ? Prefs.KEY_Y_LAND : Prefs.KEY_Y_PORT;
        int defX = Math.max(0, screenW - size);
        int defY = Math.max(0, (screenH - size) / 2);
        int x = prefs.getInt(keyX, defX);
        int y = prefs.getInt(keyY, defY);
        return new int[]{clampX(x, size), clampY(y, size)};
    }

    private void savePositionFor(boolean land, int x, int y) {
        prefs.edit()
                .putInt(land ? Prefs.KEY_X_LAND : Prefs.KEY_X_PORT, x)
                .putInt(land ? Prefs.KEY_Y_LAND : Prefs.KEY_Y_PORT, y)
                .apply();
    }

    @Override
    public int clampX(int x) {
        return clampX(x, ballParams != null ? ballParams.width : 0);
    }

    private int clampX(int x, int size) {
        int max = Math.max(0, screenW - size);
        return Math.max(0, Math.min(x, max));
    }

    @Override
    public int clampY(int y) {
        return clampY(y, ballParams != null ? ballParams.height : 0);
    }

    private int clampY(int y, int size) {
        int max = Math.max(0, screenH - size);
        return Math.max(0, Math.min(y, max));
    }

    private void restorePosition() {
        if (ballParams == null) {
            return;
        }
        int[] pos = loadPosition(landscape, ballParams.width);
        ballParams.x = pos[0];
        ballParams.y = pos[1];
        updateBallLayout();
    }

    private void updateBallLayout() {
        if (wm == null || ball == null || ballParams == null || !ballAttached) {
            return;
        }
        try {
            wm.updateViewLayout(ball, ballParams);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateVisibilityAfterOrientation() {
        if (ball == null) {
            return;
        }
        if (tempHidden || keyguardHidden || hiddenReason == HIDDEN_STATUS_BAR || hiddenReason == HIDDEN_APP) {
            return;
        }
        if (landscape && autoHide) {
            if (hiddenReason != HIDDEN_LANDSCAPE) {
                hideBall(HIDDEN_LANDSCAPE);
            }
        } else if (hiddenReason == HIDDEN_LANDSCAPE) {
            showBall();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (handler != null) {
            handler.post(new Runnable() {
                @Override
                public void run() {
                    applyOrientationIfNeeded();
                }
            });
        }
    }

    // ---------------------------------------------------------------------------------------------
    // hide / show ball
    // ---------------------------------------------------------------------------------------------

    private boolean canPostNotification() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return notificationManager != null && notificationManager.areNotificationsEnabled();
    }

    private void hideBall(int reason) {
        if (reason == HIDDEN_STATUS_BAR && !canPostNotification()) {
            Toast.makeText(this, R.string.need_notification_permission, Toast.LENGTH_SHORT).show();
            return;
        }
        hiddenReason = reason;
        applyBallVisibility();
        closePanels();
        if (canPostNotification()) {
            postHiddenNotification();
        }
        if (keepScreenOn) {
            setKeepScreenOn(false, false);
        }
    }

    private void showBall() {
        hiddenReason = HIDDEN_NONE;
        applyBallVisibility();
        if (notificationManager != null) {
            notificationManager.cancel(NOTIFICATION_ID);
        }
        scheduleIdleAlpha();
    }

    private void postHiddenNotification() {
        if (notificationManager == null) {
            return;
        }
        Intent intent = new Intent(Events.SHOW_BUTTON_AGAIN);
        intent.setPackage(getPackageName());
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(this, App.CHANNEL_STATUS)
                .setSmallIcon(R.drawable.ic_small)
                .setContentTitle(getString(R.string.button_hidden_string_in_statusbar))
                .setContentText(getString(R.string.click_to_show_float_button))
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setAutoCancel(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
        try {
            notificationManager.notify(NOTIFICATION_ID, notification);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void requestHide() {
        if (hiddenReason == HIDDEN_NONE) {
            hideBall(HIDDEN_STATUS_BAR);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // accessibility events (hidden apps, current app tracking, orientation safety net)
    // ---------------------------------------------------------------------------------------------

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        // Safety net for devices where ACTION_USER_PRESENT is delayed or missing: restore the
        // ball as soon as a window change happens while the keyguard is no longer locked.
        if (keyguardHidden || screenOffSeen) {
            if (!isKeyguardLocked()) {
                onUserPresent(false);
            }
        }
        // Safety net: some camera apps rotate the display without a configuration change callback
        // reaching the service in time. Every window change re-checks the real display state.
        applyOrientationIfNeeded();

        String pkg = event.getPackageName() != null ? event.getPackageName().toString() : "";
        String cls = event.getClassName() != null ? event.getClassName().toString() : "";
        if (!ResUtils.isIme(pkg) && !launcherPackages.contains(pkg)
                && !"com.android.systemui".equals(pkg) && !cls.contains("com.android.incallui")
                && !"android".equals(pkg)) {
            if (currentPkg == null) {
                currentPkg = pkg;
            } else if (!currentPkg.equals(pkg)) {
                prevPkg = currentPkg;
                currentPkg = pkg;
            }
        }
        if (ResUtils.isIme(pkg) || "android".equals(pkg)) {
            return;
        }
        if (hiddenApps.contains(pkg)) {
            if (ball != null && ball.getVisibility() == View.VISIBLE) {
                hideBall(HIDDEN_APP);
            }
            return;
        }
        if (!"com.android.systemui".equals(pkg) && ball != null
                && ball.getVisibility() != View.VISIBLE && hiddenReason == HIDDEN_APP) {
            showBall();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // ball callbacks
    // ---------------------------------------------------------------------------------------------

    @Override
    public void onBallDown() {
        if (handler != null) {
            handler.removeCallbacks(idleAlphaRunnable);
        }
        if (idleAlphaEnabled && ball != null) {
            ball.setImageAlpha(alpha);
        }
    }

    @Override
    public void onBallUp() {
        scheduleIdleAlpha();
    }

    @Override
    public int getLongPressTime() {
        return longPressTime;
    }

    @Override
    public boolean isTempMoveEnabled() {
        return tempMove;
    }

    @Override
    public int getTempMoveTimeSec() {
        return tempMoveTime;
    }

    @Override
    public boolean isHoldFunctionEnabled() {
        return holdEnabled;
    }

    @Override
    public boolean areHoldActionsEmpty() {
        return Actions.NONE.equals(getAction(Prefs.KEY_SWIPE_UP_HOLD))
                && Actions.NONE.equals(getAction(Prefs.KEY_SWIPE_DOWN_HOLD))
                && Actions.NONE.equals(getAction(Prefs.KEY_SWIPE_LEFT_HOLD))
                && Actions.NONE.equals(getAction(Prefs.KEY_SWIPE_RIGHT_HOLD));
    }

    @Override
    public boolean isVibrateEnabled() {
        return vibrateEnabled;
    }

    @Override
    public boolean isLongpressVibrateEnabled() {
        return longpressVibrate;
    }

    @Override
    public String getAction(String key) {
        String value = gestureActions.get(key);
        return value != null ? value : Actions.NONE;
    }

    @Override
    public void onTapAction(boolean doubleTap) {
        performAction(getAction(doubleTap ? Prefs.KEY_DOUBLE_CLICK : Prefs.KEY_SINGLE_CLICK));
    }

    @Override
    public void onFlingSwipe(String key) {
        performAction(getAction(key));
    }

    @Override
    public void onFlingHide() {
        if (manualHide) {
            requestHide();
        }
    }

    @Override
    public void onLongPress(String action, boolean vibrate) {
        if (vibrate) {
            vibrate();
        }
        performAction(action);
    }

    @Override
    public void onHoldStart() {
        vibrate();
        closePanels();
    }

    @Override
    public void dispatchHoldSwipe(float dx, float dy) {
        String action = Actions.NONE;
        if (dy < -50f && Math.abs(dx) < -dy) {
            action = getAction(Prefs.KEY_SWIPE_UP_HOLD);
        } else if (dy > 50f && Math.abs(dx) < dy) {
            action = getAction(Prefs.KEY_SWIPE_DOWN_HOLD);
        } else if (dx < -50f && Math.abs(dy) < -dx) {
            action = getAction(Prefs.KEY_SWIPE_LEFT_HOLD);
        } else if (dx > 50f && Math.abs(dy) < dx) {
            action = getAction(Prefs.KEY_SWIPE_RIGHT_HOLD);
        }
        performAction(action);
    }

    @Override
    public void onBallDrag(int x, int y) {
        if (ballParams == null) {
            return;
        }
        ballParams.x = x;
        ballParams.y = y;
        updateBallLayout();
    }

    @Override
    public void onBallDragEnd(int x, int y, boolean landscapeAtDown) {
        if (ballParams == null) {
            return;
        }
        ballParams.x = clampX(x);
        ballParams.y = clampY(y);
        updateBallLayout();
        if (tempMove) {
            handler.removeCallbacks(tempMoveRunnable);
            handler.postDelayed(tempMoveRunnable, Math.max(1, tempMoveTime) * 1000L);
        } else {
            savePositionFor(landscapeAtDown, ballParams.x, ballParams.y);
        }
    }

    @Override
    public void onTempMoveTimeout() {
        restorePosition();
        if (ball != null) {
            ball.setPositionLocked(true);
        }
    }

    @Override
    public boolean isLandscapeNow() {
        return landscape;
    }

    @Override
    public int getFlingThreshold() {
        return flingThreshold;
    }

    // ---------------------------------------------------------------------------------------------
    // timers
    // ---------------------------------------------------------------------------------------------

    private void scheduleIdleAlpha() {
        if (handler == null || !idleAlphaEnabled) {
            return;
        }
        handler.removeCallbacks(idleAlphaRunnable);
        handler.postDelayed(idleAlphaRunnable, Math.max(1, idleAlphaTime) * 1000L);
    }

    private void scheduleAntiBurn() {
        if (handler == null) {
            return;
        }
        handler.removeCallbacks(antiBurnRunnable);
        if (antiBurn) {
            handler.postDelayed(antiBurnRunnable, 60000L);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // action dispatch
    // ---------------------------------------------------------------------------------------------

    public void performAction(String rawAction) {
        String action = Actions.normalize(rawAction);
        if (Actions.NONE.equals(action)) {
            closePanels();
            return;
        }
        if (shouldVibrate(action)) {
            vibrate();
        }
        switch (action) {
            case Actions.BACK:
                if (quickPanelAttached) {
                    closeQuickPanel();
                } else if (appPanelAttached) {
                    closeAppPanel();
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK);
                }
                break;
            case Actions.HOME:
                performGlobalAction(GLOBAL_ACTION_HOME);
                closePanels();
                break;
            case Actions.RECENTS:
                performGlobalAction(GLOBAL_ACTION_RECENTS);
                closePanels();
                break;
            case Actions.LAST_APP:
                performGlobalAction(GLOBAL_ACTION_RECENTS);
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        performGlobalAction(GLOBAL_ACTION_HOME);
                    }
                }, 280L);
                closePanels();
                break;
            case Actions.NOTIFICATION:
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
                closePanels();
                break;
            case Actions.QUICK_SETTING_SYSTEM:
                performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
                closePanels();
                break;
            case Actions.LOCK:
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
                closePanels();
                break;
            case Actions.MOVE_POSITION:
                if (ball != null) {
                    ball.setPositionLocked(false);
                }
                closePanels();
                break;
            case Actions.QUICK_SETTING:
                if (quickPanelAttached) {
                    closeQuickPanel();
                    performAction(getAction(Prefs.KEY_QS_PANEL_AGAIN));
                } else {
                    closeAppPanel();
                    showQuickPanel();
                }
                break;
            case Actions.APP_PANEL:
                if (appPanelAttached) {
                    closeAppPanel();
                    performAction(getAction(Prefs.KEY_APP_PANEL_AGAIN));
                } else {
                    closeQuickPanel();
                    showAppPanel();
                }
                break;
            case Actions.TEMP_HIDE:
                tempHide();
                break;
            case Actions.HIDE:
                requestHide();
                break;
            case Actions.WEIXIN_SCAN:
                closePanels();
                ResUtils.launchWeixinScan(this);
                break;
            case Actions.ALIPAY_SCAN:
                closePanels();
                ResUtils.launchAlipayScan(this);
                break;
            case Actions.ALIPAY_QRCODE:
                closePanels();
                ResUtils.launchAlipayQrcode(this);
                break;
            default:
                if (action.startsWith("pkg:")) {
                    closePanels();
                    launchApp(ResUtils.pkgFromAction(action));
                } else if (action.startsWith("sct:")) {
                    closePanels();
                    launchShortcut(ResUtils.shortcutUriFromAction(action));
                }
                break;
        }
    }

    private boolean shouldVibrate(String action) {
        if (!vibrateEnabled) {
            return false;
        }
        switch (action) {
            case Actions.TEMP_HIDE:
            case Actions.WEIXIN_SCAN:
            case Actions.ALIPAY_SCAN:
            case Actions.ALIPAY_QRCODE:
                return false;
            default:
                return !action.startsWith("pkg:") && !action.startsWith("sct:");
        }
    }

    private void vibrate() {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            long ms = Math.max(1, vibrateLen);
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) {
        }
    }

    private void tempHide() {
        if (ball == null || ball.getVisibility() != View.VISIBLE) {
            return;
        }
        closePanels();
        tempHidden = true;
        applyBallVisibility();
        handler.removeCallbacks(tempHideRunnable);
        handler.postDelayed(tempHideRunnable, Math.max(1, tempHideTime) * 1000L);
    }

    private void launchApp(String pkg) {
        if (pkg == null || pkg.isEmpty()) {
            return;
        }
        try {
            Intent intent;
            if ("com.huawei.hidisk".equals(pkg)) {
                intent = new Intent();
                intent.setClassName("com.huawei.hidisk", "com.huawei.hidisk.filemanager.FileManager");
            } else {
                intent = getPackageManager().getLaunchIntentForPackage(pkg);
            }
            if (intent == null) {
                return;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void launchShortcut(String uriString) {
        try {
            Intent intent = Intent.parseUri(uriString, Intent.URI_INTENT_SCHEME);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.open_shortcut_fail, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // quick setting panel
    // ---------------------------------------------------------------------------------------------

    private void showQuickPanel() {
        if (wm == null || ballParams == null) {
            return;
        }
        if (quickPanel == null) {
            quickPanel = new QuickPanelView(this);
            quickPanel.setListener(this);
        }
        quickPanel.setActions(quickActions);
        quickPanel.refresh();
        if (!quickPanelAttached) {
            try {
                wm.addView(quickPanel, createPanelParams());
                quickPanelAttached = true;
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        }
        resetQuickPanelTimer();
    }

    private void resetQuickPanelTimer() {
        if (handler != null && quickPanelAttached) {
            handler.removeCallbacks(quickPanelAutoClose);
            handler.postDelayed(quickPanelAutoClose, 3000L);
        }
    }

    private void closeQuickPanel() {
        if (handler != null) {
            handler.removeCallbacks(quickPanelAutoClose);
        }
        if (quickPanelAttached && quickPanel != null) {
            removePanelView(quickPanel);
            quickPanelAttached = false;
        }
    }

    private void refreshQuickPanel() {
        if (quickPanel != null && quickPanelAttached) {
            quickPanel.refresh();
        }
    }

    private WindowManager.LayoutParams createPanelParams() {
        int size = ResUtils.dp(this, PANEL_SIZE_DP);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.type = overlayWindowType();
        lp.format = PixelFormat.TRANSLUCENT;
        lp.flags = baseFlags();
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.width = size;
        lp.height = size;
        int x = ballParams.x - (size - ballParams.width) / 2;
        int y = ballParams.y - (size - ballParams.height) / 2;
        lp.x = Math.max(0, Math.min(x, Math.max(0, screenW - size)));
        lp.y = Math.max(0, Math.min(y, Math.max(0, screenH - size)));
        return lp;
    }

    @Override
    public void onQuickAction(String action, boolean longClick) {
        String act = Actions.normalize(action);
        if (longClick) {
            handleQuickLongClick(act);
            return;
        }
        switch (act) {
            case Actions.NONE:
                closeQuickPanel();
                openQuickSettingActivity();
                break;
            case Actions.WIFI:
                closeQuickPanel();
                if (Build.VERSION.SDK_INT >= 29) {
                    Toast.makeText(this, R.string.wifi_panel_opening, Toast.LENGTH_SHORT).show();
                    QuickActions.openWifiPanel(this);
                } else {
                    Toast.makeText(this, QuickActions.isWifiEnabled(this) ? R.string.wifi_closing : R.string.wifi_opening, Toast.LENGTH_SHORT).show();
                    QuickActions.toggleWifiLegacy(this);
                }
                break;
            case Actions.BLUETOOTH:
                closeQuickPanel();
                Toast.makeText(this, R.string.bluetooth_panel_opening, Toast.LENGTH_SHORT).show();
                QuickActions.openBluetoothPanel(this);
                break;
            case Actions.MUTE:
                if (notificationManager != null && !notificationManager.isNotificationPolicyAccessGranted()) {
                    Toast.makeText(this, R.string.grant_dont_disturb_permission, Toast.LENGTH_SHORT).show();
                    closeQuickPanel();
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            QuickActions.openNotificationPolicySettings(FloatService.this);
                        }
                    }, 800L);
                } else {
                    QuickActions.toggleRinger(this);
                    refreshQuickPanel();
                    resetQuickPanelTimer();
                }
                break;
            case Actions.VOLUME:
                closeQuickPanel();
                QuickActions.volumeUp(this);
                break;
            case Actions.ROTATION:
                closeQuickPanel();
                if (!android.provider.Settings.System.canWrite(this)) {
                    Toast.makeText(this, R.string.grant_write_setting_permission, Toast.LENGTH_SHORT).show();
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            QuickActions.openWriteSettings(FloatService.this);
                        }
                    }, 800L);
                } else {
                    int res = QuickActions.toggleAutoRotate(this);
                    if (res != 0) {
                        Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
                    }
                }
                break;
            case Actions.SCREEN_ON:
                closeQuickPanel();
                setKeepScreenOn(!keepScreenOn, true);
                break;
            case Actions.POWER:
                closeQuickPanel();
                performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);
                break;
            case Actions.FLASH_LIGHT:
                closeQuickPanel();
                toggleTorch();
                break;
            case Actions.WEIXIN_SCAN:
                closeQuickPanel();
                ResUtils.launchWeixinScan(this);
                break;
            case Actions.ALIPAY_SCAN:
                closeQuickPanel();
                ResUtils.launchAlipayScan(this);
                break;
            case Actions.ALIPAY_QRCODE:
                closeQuickPanel();
                ResUtils.launchAlipayQrcode(this);
                break;
            case Actions.SPLITSCREEN:
                closeQuickPanel();
                performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
                break;
            case Actions.PLAY_PAUSE:
                closeQuickPanel();
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                break;
            case Actions.NEXT_TRACK:
                closeQuickPanel();
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
                break;
            case Actions.PREVIOUS_TRACK:
                closeQuickPanel();
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                break;
            default:
                closeQuickPanel();
                break;
        }
    }

    private void handleQuickLongClick(String action) {
        switch (action) {
            case Actions.WIFI:
                closeQuickPanel();
                QuickActions.openWifiSettings(this);
                break;
            case Actions.BLUETOOTH:
                closeQuickPanel();
                QuickActions.openBluetoothSettings(this);
                break;
            case Actions.VOLUME:
                closeQuickPanel();
                QuickActions.openSoundSettings(this);
                break;
            default:
                closeQuickPanel();
                openQuickSettingActivity();
                break;
        }
    }

    private void openQuickSettingActivity() {
        try {
            Intent intent = new Intent(this, QuickSettingActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void dispatchMediaKey(int keyCode) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) {
            return;
        }
        try {
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        } catch (Exception ignored) {
        }
    }

    private void toggleTorch() {
        if (cameraManager == null) {
            Toast.makeText(this, R.string.function_not_support, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String id = torchCameraId;
            if (id == null) {
                String[] ids = cameraManager.getCameraIdList();
                if (ids == null || ids.length == 0) {
                    Toast.makeText(this, R.string.function_not_support, Toast.LENGTH_SHORT).show();
                    return;
                }
                id = torchCameraId = ids[0];
            }
            boolean target = !torchOn;
            cameraManager.setTorchMode(id, target);
            torchOn = target;
        } catch (Exception e) {
            Toast.makeText(this, R.string.function_not_support, Toast.LENGTH_SHORT).show();
        }
    }

    public void setKeepScreenOn(boolean on, boolean toast) {
        keepScreenOn = on;
        if (ballParams != null) {
            if (on) {
                ballParams.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            } else {
                ballParams.flags &= ~WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            }
            updateBallLayout();
        }
        if (toast) {
            Toast.makeText(this, on ? R.string.screen_always_on_enabled : R.string.screen_always_on_disabled, Toast.LENGTH_SHORT).show();
        }
        refreshQuickPanel();
    }

    @Override
    public void onQuickPanelDismiss() {
        closeQuickPanel();
    }

    @Override
    public void onQuickPanelInteraction() {
        resetQuickPanelTimer();
    }

    @Override
    public boolean isKeepScreenOn() {
        return keepScreenOn;
    }

    @Override
    public boolean isTorchOn() {
        return torchOn;
    }

    // ---------------------------------------------------------------------------------------------
    // app panel
    // ---------------------------------------------------------------------------------------------

    private void showAppPanel() {
        if (wm == null || ballParams == null) {
            return;
        }
        if (appPanel == null) {
            appPanel = new AppPanelView(this);
            appPanel.setListener(this);
        }
        appPanel.setValues(appPanelValues);
        appPanel.refresh();
        if (!appPanelAttached) {
            try {
                wm.addView(appPanel, createPanelParams());
                appPanelAttached = true;
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }
        }
        resetAppPanelTimer();
    }

    private void resetAppPanelTimer() {
        if (handler != null && appPanelAttached) {
            handler.removeCallbacks(appPanelAutoClose);
            handler.postDelayed(appPanelAutoClose, 3000L);
        }
    }

    private void closeAppPanel() {
        if (handler != null) {
            handler.removeCallbacks(appPanelAutoClose);
        }
        if (appPanelAttached && appPanel != null) {
            removePanelView(appPanel);
            appPanelAttached = false;
        }
    }

    private void closePanels() {
        closeQuickPanel();
        closeAppPanel();
    }

    @Override
    public void onAppPanelLaunch(String value) {
        closeAppPanel();
        if (value == null || value.isEmpty()) {
            openAppPanelActivity();
            return;
        }
        if (Actions.WEIXIN_SCAN.equals(value)) {
            ResUtils.launchWeixinScan(this);
        } else if (Actions.ALIPAY_SCAN.equals(value)) {
            ResUtils.launchAlipayScan(this);
        } else if (Actions.ALIPAY_QRCODE.equals(value)) {
            ResUtils.launchAlipayQrcode(this);
        } else if (value.startsWith("intent:")) {
            launchShortcut(value);
        } else {
            launchApp(value);
        }
    }

    @Override
    public void onAppPanelEdit() {
        closeAppPanel();
        openAppPanelActivity();
    }

    private void openAppPanelActivity() {
        try {
            Intent intent = new Intent(this, AppPanelActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onAppPanelDismiss() {
        closeAppPanel();
    }

    @Override
    public void onAppPanelInteraction() {
        resetAppPanelTimer();
    }
}
