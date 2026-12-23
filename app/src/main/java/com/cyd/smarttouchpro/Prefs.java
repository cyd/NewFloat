package com.cyd.smarttouchpro;

import android.content.Context;
import android.content.SharedPreferences;

/** Central place for SharedPreferences keys and default values. */
public final class Prefs {
    private static final String FILE = "float_prefs";

    // gesture keys
    public static final String KEY_SINGLE_CLICK = "key_single_click";
    public static final String KEY_DOUBLE_CLICK = "key_double_click";
    public static final String KEY_LONG_PRESS = "key_long_press";
    public static final String KEY_SWIPE_UP = "key_swipe_up";
    public static final String KEY_SWIPE_DOWN = "key_swipe_down";
    public static final String KEY_SWIPE_LEFT = "key_swipe_left";
    public static final String KEY_SWIPE_RIGHT = "key_swipe_right";
    public static final String KEY_SWIPE_UP_HOLD = "key_swipe_up_hold";
    public static final String KEY_SWIPE_DOWN_HOLD = "key_swipe_down_hold";
    public static final String KEY_SWIPE_LEFT_HOLD = "key_swipe_left_hold";
    public static final String KEY_SWIPE_RIGHT_HOLD = "key_swipe_right_hold";
    public static final String KEY_APP_PANEL_AGAIN = "key_app_panel_gesture_again";
    public static final String KEY_QS_PANEL_AGAIN = "key_qs_panel_gesture_again";

    // quick setting slots
    public static final String KEY_QS_PREFIX = "key_qs";
    // app panel slots
    public static final String KEY_APP_PREFIX = "key_app";

    public static final String KEY_HIDDEN_APPS = "key_hidden_apps";

    // appearance / behavior
    public static final String KEY_BUTTON_SIZE = "button_size";
    public static final String KEY_BUTTON_ALPHA = "button_alpha";
    public static final String KEY_BUTTON_ALPHA_IDLE = "button_alpha_idle";
    public static final String KEY_VIBRATE_LENGTH = "vibrate_length";
    public static final String KEY_LONG_PRESS_TIME = "long_press_time";
    public static final String KEY_TEMP_MOVE_TIME = "temp_move_time";
    public static final String KEY_TEMP_HIDE_TIME = "temp_hide_time";
    public static final String KEY_IDLE_ALPHA_TIME = "idle_alpha_time";

    public static final String KEY_DEFAULT_SIZE = "isDefaultSize";
    public static final String KEY_DEFAULT_ALPHA = "isDefaultAlpha";
    public static final String KEY_ROUND_PIC = "isRoundPicEnabled";
    public static final String KEY_VIBRATE = "isVibrateEnabled";
    public static final String KEY_LONGPRESS_VIBRATE = "isLongpressVibrateEnabled";
    public static final String KEY_AUTO_HIDE = "isAutoHideEnabled";
    public static final String KEY_MANUAL_HIDE = "isManualHideEnabled";
    public static final String KEY_ANTI_BURN = "isAntiScreenBurnEnabled";
    public static final String KEY_TEMP_MOVE = "isTempMoveEnabled";
    public static final String KEY_COVER_BY_INPUT = "isCoverByInput";
    public static final String KEY_IDLE_ALPHA = "isIdleAlphaEnabled";
    public static final String KEY_HOLD_FUNCTION = "isHoldFunctionEnabled";
    public static final String KEY_TOP_LEVEL_SHOW = "isTopLevelShowEnabled";
    public static final String KEY_SHOW_IN_LOCKSCREEN = "isShowInLockScreenEnabled";
    public static final String KEY_CUSTOM_ICON_USED = "isCustomIconUsed";
    public static final String KEY_CUR_DEF_ICON = "cur_def_icon";
    public static final String KEY_FIRST_RUN = "first_run";

    // ball position, one pair per orientation
    public static final String KEY_X_PORT = "layout_x_port";
    public static final String KEY_Y_PORT = "layout_y_port";
    public static final String KEY_X_LAND = "layout_x_land";
    public static final String KEY_Y_LAND = "layout_y_land";

    private Prefs() {
    }

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
