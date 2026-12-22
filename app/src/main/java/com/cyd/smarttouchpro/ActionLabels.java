package com.cyd.smarttouchpro;

/** Maps action ids to display names and static icons. */
public final class ActionLabels {
    private ActionLabels() {
    }

    public static int labelRes(String action) {
        if (action == null) {
            return R.string.action_none;
        }
        switch (action) {
            case Actions.NONE:
                return R.string.action_none;
            case Actions.LOCK:
                return R.string.action_lock;
            case Actions.HOME:
                return R.string.action_home;
            case Actions.BACK:
                return R.string.action_back;
            case Actions.NOTIFICATION:
                return R.string.action_notification;
            case Actions.QUICK_SETTING_SYSTEM:
                return R.string.action_quick_setting_system;
            case Actions.RECENTS:
                return R.string.action_recents;
            case Actions.APP_OR_SHORTCUT:
                return R.string.action_open_app_or_shortcut;
            case Actions.MOVE_POSITION:
                return R.string.action_move_position;
            case Actions.LAST_APP:
                return R.string.action_last_app;
            case Actions.QUICK_SETTING:
                return R.string.action_quick_setting;
            case Actions.APP_PANEL:
                return R.string.action_app_panel;
            case Actions.TEMP_HIDE:
                return R.string.action_temp_hide;
            case Actions.HIDE:
                return R.string.action_hide_desc;
            case Actions.WEIXIN_SCAN:
                return R.string.action_wx_scan;
            case Actions.ALIPAY_SCAN:
                return R.string.action_alipay_scan;
            case Actions.ALIPAY_QRCODE:
                return R.string.action_alipay_qrcode;
            case Actions.WIFI:
                return R.string.qs_wifi;
            case Actions.BLUETOOTH:
                return R.string.qs_bluetooth;
            case Actions.MUTE:
                return R.string.qs_mute;
            case Actions.VOLUME:
                return R.string.qs_volume;
            case Actions.ROTATION:
                return R.string.qs_rotation;
            case Actions.SCREEN_ON:
                return R.string.qs_screen_always_on;
            case Actions.POWER:
                return R.string.qs_power;
            case Actions.FLASH_LIGHT:
                return R.string.qs_flash_light;
            case Actions.SPLITSCREEN:
                return R.string.qs_splitscreen;
            case Actions.PLAY_PAUSE:
                return R.string.action_play_pause;
            case Actions.NEXT_TRACK:
                return R.string.action_next_track;
            case Actions.PREVIOUS_TRACK:
                return R.string.action_previous_track;
            default:
                return R.string.action_none;
        }
    }

    /** Label used in the action picker list (a bit more descriptive for system quick settings). */
    public static int pickerLabelRes(String action) {
        if (Actions.QUICK_SETTING_SYSTEM.equals(action)) {
            return R.string.action_quick_setting_system_desc;
        }
        return labelRes(action);
    }

    public static int quickLabelRes(String action) {
        return labelRes(action);
    }

    public static int staticQuickIcon(String action) {
        if (action == null) {
            return R.drawable.ic_qs_add;
        }
        switch (action) {
            case Actions.WIFI:
                return R.drawable.ic_qs_wifi_on;
            case Actions.BLUETOOTH:
                return R.drawable.ic_qs_bluetooth_on;
            case Actions.MUTE:
                return R.drawable.ic_qs_ringmode_normal;
            case Actions.VOLUME:
                return R.drawable.ic_qs_volume;
            case Actions.ROTATION:
                return R.drawable.ic_qs_rotation_on;
            case Actions.SCREEN_ON:
                return R.drawable.ic_qs_screen_always_on;
            case Actions.POWER:
                return R.drawable.ic_qs_power;
            case Actions.FLASH_LIGHT:
                return R.drawable.ic_qs_flashlight_on;
            case Actions.WEIXIN_SCAN:
                return R.drawable.ic_qs_weixin_scan;
            case Actions.ALIPAY_SCAN:
                return R.drawable.ic_qs_alipay_scan;
            case Actions.ALIPAY_QRCODE:
                return R.drawable.ic_qs_alipay_qrcode;
            case Actions.SPLITSCREEN:
                return R.drawable.ic_qs_splitscreen;
            case Actions.PLAY_PAUSE:
                return R.drawable.ic_play_pause;
            case Actions.NEXT_TRACK:
                return R.drawable.ic_next;
            case Actions.PREVIOUS_TRACK:
                return R.drawable.ic_previous;
            case Actions.NONE:
            default:
                return R.drawable.ic_qs_add;
        }
    }
}
