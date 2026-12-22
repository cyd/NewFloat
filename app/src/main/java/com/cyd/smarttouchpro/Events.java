package com.cyd.smarttouchpro;

/** Broadcast actions exchanged between the settings activities and the floating service. */
public final class Events {
    public static final String GESTURE_CHANGED = "pro_action_gesture_function_changed";
    public static final String HIDDEN_APPS_CHANGED = "pro_action_hidden_apps_changed";
    public static final String QUICK_SETTING_CHANGED = "pro_action_quick_setting_changed";
    public static final String PANEL_APP_CHANGED = "pro_action_panel_app_changed";
    public static final String UI_SETTING_CHANGED = "pro_action_uiposition_setting_changed";
    public static final String SIZE_ALPHA_CHANGED = "pro_action_size_alpha_changed";
    public static final String UPDATE_ICON = "pro_action_update_button_icon";
    public static final String TIME_SETTING_UPDATE = "pro_time_setting_update";
    public static final String HOLD_CHANGED = "pro_hold_function_change";
    public static final String SHOW_BUTTON_AGAIN = "pro_action_show_button_again";
    public static final String LAUNCH_RECENT_APPS = "pro_launch_recent_apps";

    private Events() {
    }
}
