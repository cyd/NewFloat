package com.cyd.smarttouchpro.activity;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MenuItem;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;

import com.cyd.smarttouchpro.ActionLabels;
import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;
import com.cyd.smarttouchpro.service.FloatService;

import java.util.List;

public class MainActivity extends BaseActivity implements View.OnClickListener {

    private static final int REQ_PICK_ACTION = 200;
    private static final int REQ_NOTIFICATION_PERMISSION = 300;

    private static final int[] GESTURE_ROW_IDS = {
            R.id.ll_single_click, R.id.ll_double_click, R.id.ll_long_press,
            R.id.ll_swipe_up, R.id.ll_swipe_down, R.id.ll_swipe_left, R.id.ll_swipe_right,
            R.id.ll_swipe_up_hold, R.id.ll_swipe_down_hold, R.id.ll_swipe_left_hold, R.id.ll_swipe_right_hold
    };
    private static final int[] GESTURE_LABEL_IDS = {
            R.id.tv_single_click, R.id.tv_double_click, R.id.tv_long_press,
            R.id.tv_swipe_up, R.id.tv_swipe_down, R.id.tv_swipe_left, R.id.tv_swipe_right,
            R.id.tv_swipe_up_hold, R.id.tv_swipe_down_hold, R.id.tv_swipe_left_hold, R.id.tv_swipe_right_hold
    };
    private static final String[] GESTURE_KEYS = {
            Prefs.KEY_SINGLE_CLICK, Prefs.KEY_DOUBLE_CLICK, Prefs.KEY_LONG_PRESS,
            Prefs.KEY_SWIPE_UP, Prefs.KEY_SWIPE_DOWN, Prefs.KEY_SWIPE_LEFT, Prefs.KEY_SWIPE_RIGHT,
            Prefs.KEY_SWIPE_UP_HOLD, Prefs.KEY_SWIPE_DOWN_HOLD, Prefs.KEY_SWIPE_LEFT_HOLD, Prefs.KEY_SWIPE_RIGHT_HOLD
    };
    private static final String[] GESTURE_DEFAULTS = {
            Actions.BACK, Actions.NONE, Actions.MOVE_POSITION,
            Actions.LOCK, Actions.QUICK_SETTING, Actions.HOME, Actions.APP_PANEL,
            Actions.NONE, Actions.NONE, Actions.NONE, Actions.NONE
    };
    private static final int[] GESTURE_LABEL_RES = {
            R.string.single_click, R.string.double_click, R.string.long_press,
            R.string.swipe_up, R.string.swipe_down, R.string.swipe_left, R.string.swipe_right,
            R.string.swipe_up_hold, R.string.swipe_down_hold, R.string.swipe_left_hold, R.string.swipe_right_hold
    };
    private static final int[] HOLD_ROW_IDS = {
            R.id.ll_swipe_up_hold, R.id.ll_swipe_down_hold, R.id.ll_swipe_left_hold, R.id.ll_swipe_right_hold
    };

    private SharedPreferences prefs;
    private Switch swAll;
    private Switch swHold;
    private boolean updating;
    private boolean firstRunPending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        // Android 12+ moves the task to the background when Back is pressed on a root launcher
        // activity instead of finishing it, which leaves the app card in Recents. Finish and remove
        // the task explicitly so pressing Back on the main screen behaves like the original app.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAndRemoveTask();
            }
        });
        setContentView(R.layout.activity_main);
        initViews();
        refreshLabels();
        refreshRedPoints();

        firstRunPending = prefs.getBoolean(Prefs.KEY_FIRST_RUN, true);
        if (firstRunPending) {
            showFirstRunDialog();
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATION_PERMISSION);
        }
    }

    private void initViews() {
        swAll = findViewById(R.id.sw_all);
        swAll.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updating) {
                    return;
                }
                if (isChecked == isAccessibilityEnabled(MainActivity.this)) {
                    return;
                }
                showAccessibilityDialog(isChecked);
            }
        });

        // Lock screen uses the accessibility global action on Android 9+, no device admin needed.
        swHold = findViewById(R.id.sw_hold);
        swHold.setChecked(prefs.getBoolean(Prefs.KEY_HOLD_FUNCTION, false));
        updateHoldRows();
        swHold.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (updating) {
                    return;
                }
                if (isChecked) {
                    showHoldConfirmDialog();
                } else {
                    setHoldFunction(false);
                }
            }
        });

        int[] clickIds = {
                R.id.rl_keep_background, R.id.rl_ui_setting,
                R.id.rl_other_setting, R.id.rl_tips, R.id.rl_faq
        };
        for (int id : clickIds) {
            findViewById(id).setOnClickListener(this);
        }
        for (int id : GESTURE_ROW_IDS) {
            findViewById(id).setOnClickListener(this);
        }
    }

    private void updateHoldRows() {
        int visibility = swHold.isChecked() ? View.VISIBLE : View.GONE;
        for (int id : HOLD_ROW_IDS) {
            findViewById(id).setVisibility(visibility);
        }
        findViewById(R.id.divider_hold_function).setVisibility(visibility);
    }

    private void setHoldFunction(boolean enabled) {
        prefs.edit().putBoolean(Prefs.KEY_HOLD_FUNCTION, enabled).apply();
        Intent intent = new Intent(Events.HOLD_CHANGED);
        intent.setPackage(getPackageName());
        intent.putExtra("key_changed", Prefs.KEY_HOLD_FUNCTION);
        intent.putExtra("key_new_value", enabled);
        sendBroadcast(intent);
        updating = true;
        swHold.setChecked(enabled);
        updating = false;
        updateHoldRows();
    }

    private void refreshRedPoints() {
        setRedPoint(R.id.iv_redpoint_style, !prefs.getBoolean("isStyleUIViewed268", false));
        setRedPoint(R.id.iv_redpoint_othersetting, !prefs.getBoolean("isOtherSettingViewed271", false));
        setRedPoint(R.id.iv_redpoint_keep_background, !prefs.getBoolean("isKeepBackgroundSettingViewed", false));
    }

    private void setRedPoint(int id, boolean visible) {
        ImageView view = findViewById(id);
        if (view != null) {
            view.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private void refreshLabels() {
        for (int i = 0; i < GESTURE_KEYS.length; i++) {
            TextView tv = findViewById(GESTURE_LABEL_IDS[i]);
            tv.setText(actionName(prefs.getString(GESTURE_KEYS[i], GESTURE_DEFAULTS[i])));
        }
    }

    private String actionName(String action) {
        if (action == null) {
            return "";
        }
        if (action.startsWith("pkg:") || action.startsWith("sct:")) {
            String name = ResUtils.embeddedName(action);
            return name != null ? name : "";
        }
        return getString(ActionLabels.labelRes(action));
    }

    private void refreshAccessibilitySwitch() {
        updating = true;
        swAll.setChecked(isAccessibilityEnabled(this));
        updating = false;
    }

    public static boolean isAccessibilityEnabled(Context context) {
        try {
            AccessibilityManager am = (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am == null) {
                return false;
            }
            ComponentName expected = new ComponentName(context, FloatService.class);
            List<AccessibilityServiceInfo> list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            if (list != null) {
                for (AccessibilityServiceInfo info : list) {
                    if (expected.equals(ComponentName.unflattenFromString(info.getId()))) {
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAccessibilitySwitch();
        refreshLabels();
        refreshRedPoints();
        if (!firstRunPending && needsOverlayPermission()) {
            showOverlayDialog();
        }
        // If the ball was hidden to the status bar, opening the app brings it back as well.
        Intent intent = new Intent(Events.SHOW_BUTTON_AGAIN);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private void showAccessibilityDialog(boolean open) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(open ? R.string.open_accserv : R.string.close_accserv)
                .setPositiveButton(R.string.goto_setting, (dialog, which) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    } catch (Exception ignored) {
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> refreshAccessibilitySwitch())
                .setOnCancelListener(dialog -> refreshAccessibilitySwitch())
                .show();
    }

    private void showFirstRunDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.use_tips)
                .setMessage(R.string.use_des)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    prefs.edit().putBoolean(Prefs.KEY_FIRST_RUN, false).apply();
                    firstRunPending = false;
                    if (needsOverlayPermission()) {
                        showOverlayDialog();
                    }
                })
                .setCancelable(false)
                .show();
    }

    /**
     * Accessibility overlay windows (the default "top level" mode) do not need the
     * "display over other apps" permission; it is only required when the user turns it off.
     */
    private boolean needsOverlayPermission() {
        return !prefs.getBoolean(Prefs.KEY_TOP_LEVEL_SHOW, true) && !Settings.canDrawOverlays(this);
    }

    private void showOverlayDialog() {
        String message = getString(R.string.drawoverlays_permission_not_granted);
        if ("xiaomi".equals(ResUtils.brand())) {
            message = message + getString(R.string.miui_tips);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(message)
                .setPositiveButton(R.string.goto_setting, (dialog, which) -> {
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        try {
                            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, which) -> finish())
                .show();
    }

    private void showHoldConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(R.string.hold_tips)
                .setPositiveButton(R.string.ok, (dialog, which) -> setHoldFunction(true))
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    updating = true;
                    swHold.setChecked(false);
                    updating = false;
                })
                .show();
    }

    private void showDoubleClickWarning() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(R.string.double_click_warning)
                .setPositiveButton(R.string.ok, (dialog, which) -> openActionPicker(1))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showAboutDialog() {
        String version = "";
        try {
            String name = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (name != null) {
                version = name;
            }
        } catch (Exception ignored) {
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.about)
                .setMessage(getString(R.string.about_content, version, getString(R.string.project_url)))
                .setPositiveButton(R.string.ok, null)
                .setNeutralButton(R.string.open_project, (dialog, which) -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.project_url))));
                    } catch (Exception ignored) {
                    }
                })
                .show();
    }

    private void openActionPicker(int index) {
        Intent intent = new Intent(this, ActionPickActivity.class);
        intent.putExtra("label_src", GESTURE_LABEL_RES[index]);
        intent.putExtra("key", GESTURE_KEYS[index]);
        intent.putExtra("cur_action", prefs.getString(GESTURE_KEYS[index], GESTURE_DEFAULTS[index]));
        startActivityForResult(intent, REQ_PICK_ACTION);
    }

    private void openPickerByRow(int id) {
        for (int i = 0; i < GESTURE_ROW_IDS.length; i++) {
            if (GESTURE_ROW_IDS[i] == id) {
                openActionPicker(i);
                return;
            }
        }
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.rl_keep_background) {
            startActivity(new Intent(this, BackgroundSettingActivity.class));
            if (!prefs.getBoolean("isKeepBackgroundSettingViewed", false)) {
                prefs.edit().putBoolean("isKeepBackgroundSettingViewed", true).apply();
                refreshRedPoints();
            }
        } else if (id == R.id.rl_ui_setting) {
            startActivity(new Intent(this, UIPositionSettingActivity.class));
            if (!prefs.getBoolean("isStyleUIViewed268", false)) {
                prefs.edit().putBoolean("isStyleUIViewed268", true).apply();
                refreshRedPoints();
            }
        } else if (id == R.id.rl_other_setting) {
            startActivity(new Intent(this, OtherSettingActivity.class));
            if (!prefs.getBoolean("isOtherSettingViewed271", false)) {
                prefs.edit().putBoolean("isOtherSettingViewed271", true).apply();
                refreshRedPoints();
            }
        } else if (id == R.id.rl_tips) {
            startActivity(new Intent(this, TipsActivity.class));
        } else if (id == R.id.rl_faq) {
            startActivity(new Intent(this, FaqActivity.class));
        } else if (id == R.id.ll_double_click) {
            showDoubleClickWarning();
        } else {
            openPickerByRow(id);
        }
    }

    @Override
    protected boolean showUpButton() {
        return false;
    }

    @Override
    protected int getMenuRes() {
        return R.menu.menu_main;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_about) {
            showAboutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}
