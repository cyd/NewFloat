package com.cyd.smarttouchpro;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Action ids and action lists. Root-only and screenshot actions have been removed. */
public final class Actions {
    public static final String NONE = "none";
    public static final String LOCK = "lock";
    public static final String HOME = "home";
    public static final String BACK = "back";
    public static final String NOTIFICATION = "notification";
    public static final String QUICK_SETTING_SYSTEM = "quick_setting_system";
    public static final String RECENTS = "recents";
    public static final String SCREENSHOT = "screenshot";
    public static final String AREA_SCREENSHOT = "area_screenshot";
    public static final String APP_OR_SHORTCUT = "apporshortcut";
    public static final String MOVE_POSITION = "move_position";
    public static final String LAST_APP = "last_app";
    public static final String QUICK_SETTING = "quick_setting";
    public static final String APP_PANEL = "app_panel";
    public static final String TEMP_HIDE = "temp_hide";
    public static final String HIDE = "hide";

    public static final String WIFI = "wifi";
    public static final String BLUETOOTH = "bluetooth";
    public static final String MUTE = "mute";
    public static final String VOLUME = "volume";
    public static final String ROTATION = "rotation";
    public static final String SCREEN_ON = "screen_on";
    public static final String POWER = "power";
    public static final String FLASH_LIGHT = "flash_light";
    public static final String WEIXIN_SCAN = "weixin_scan";
    public static final String ALIPAY_SCAN = "alipay_scan";
    public static final String ALIPAY_QRCODE = "alipay_qrcode";
    public static final String SPLITSCREEN = "splitscreen";
    public static final String PLAY_PAUSE = "play_pause";
    public static final String NEXT_TRACK = "next_track";
    public static final String PREVIOUS_TRACK = "previous_track";

    /** Actions selectable for click / swipe gestures. */
    public static final List<String> GESTURE_ACTIONS = Arrays.asList(
            NONE, LOCK, HOME, BACK, NOTIFICATION, QUICK_SETTING_SYSTEM, RECENTS,
            APP_OR_SHORTCUT, LAST_APP, QUICK_SETTING, APP_PANEL, TEMP_HIDE, HIDE);

    /** Actions selectable for long press (adds move_position). */
    public static final List<String> LONG_PRESS_ACTIONS = Arrays.asList(
            NONE, LOCK, HOME, BACK, NOTIFICATION, QUICK_SETTING_SYSTEM, RECENTS,
            APP_OR_SHORTCUT, MOVE_POSITION, LAST_APP, QUICK_SETTING, APP_PANEL, TEMP_HIDE, HIDE);

    /** Actions selectable for the quick setting panel. */
    public static final List<String> QUICK_ACTIONS = Arrays.asList(
            NONE, WIFI, BLUETOOTH, MUTE, VOLUME, ROTATION, SCREEN_ON, POWER, FLASH_LIGHT,
            WEIXIN_SCAN, ALIPAY_SCAN, ALIPAY_QRCODE, SPLITSCREEN, PLAY_PAUSE, NEXT_TRACK, PREVIOUS_TRACK);

    private Actions() {
    }

    /**
     * Maps legacy / removed action ids to the new ones.
     * Root-only actions and screenshot actions degrade to "none".
     */
    public static String normalize(String action) {
        if (action == null || action.isEmpty()) {
            return NONE;
        }
        switch (action) {
            case "lock_root":
                return LOCK;
            case "menu_key":
            case "close_cur_app":
            case SCREENSHOT:
            case AREA_SCREENSHOT:
                return NONE;
            default:
                return action;
        }
    }

    /** Returns the 0-based index of the quick setting slot, or -1. */
    public static List<String> quickActionsForDevice(boolean hasWeixin, boolean hasAlipay) {
        List<String> list = new ArrayList<>(QUICK_ACTIONS);
        if (!hasWeixin) {
            list.remove(WEIXIN_SCAN);
        }
        if (!hasAlipay) {
            list.remove(ALIPAY_SCAN);
            list.remove(ALIPAY_QRCODE);
        }
        return list;
    }
}
