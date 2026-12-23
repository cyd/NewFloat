package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationManagerCompat;

import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;

public class OtherSettingActivity extends BaseActivity implements View.OnClickListener, SeekBar.OnSeekBarChangeListener {

    private SharedPreferences prefs;
    private TextView etLongPress;
    private TextView etTempMove;
    private TextView etTempHide;
    private TextView etIdleAlpha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_other_setting);
        setupActionBar();

        findViewById(R.id.ll_rm_notification).setOnClickListener(this);
        findViewById(R.id.ll_app_panel_setting).setOnClickListener(this);
        findViewById(R.id.ll_qs_panel_setting).setOnClickListener(this);
        findViewById(R.id.ll_app_panel_gesture_again_setting).setOnClickListener(this);
        findViewById(R.id.ll_qs_panel_gesture_again_setting).setOnClickListener(this);

        Switch swTopLevel = findViewById(R.id.sw_top_level_show);
        swTopLevel.setChecked(prefs.getBoolean(Prefs.KEY_TOP_LEVEL_SHOW, true));
        swTopLevel.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_TOP_LEVEL_SHOW, isChecked).apply();
            Intent intent = new Intent(Events.UI_SETTING_CHANGED);
            intent.setPackage(getPackageName());
            intent.putExtra("key_changed", Prefs.KEY_TOP_LEVEL_SHOW);
            intent.putExtra("key_new_value", isChecked);
            sendBroadcast(intent);
            if (!isChecked && !Settings.canDrawOverlays(this)) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.title)
                        .setMessage(R.string.top_level_off_need_overlay)
                        .setPositiveButton(R.string.goto_setting, (dialog, which) -> {
                            try {
                                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + getPackageName())));
                            } catch (Exception ignored) {
                            }
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });
        findViewById(R.id.ll_tip_top_level_show).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(R.string.top_level_show_note)
                .setPositiveButton(R.string.ok, null)
                .show());

        SeekBar skLongPress = findViewById(R.id.skbar_long_press_time);
        etLongPress = findViewById(R.id.et_long_press_time);
        int lp = prefs.getInt(Prefs.KEY_LONG_PRESS_TIME, 300);
        skLongPress.setProgress(Math.max(0, Math.min(13, (lp - 200) / 100)));
        etLongPress.setText(formatLongPress(lp));

        SeekBar skTempMove = findViewById(R.id.skbar_temp_move_time);
        etTempMove = findViewById(R.id.et_temp_move_time);
        int tm = prefs.getInt(Prefs.KEY_TEMP_MOVE_TIME, 2);
        skTempMove.setProgress(Math.max(0, tm - 1));
        etTempMove.setText(getString(R.string.seconds_value, tm));

        SeekBar skTempHide = findViewById(R.id.skbar_temp_hide_time);
        etTempHide = findViewById(R.id.et_temp_hide_time);
        int th = prefs.getInt(Prefs.KEY_TEMP_HIDE_TIME, 3);
        skTempHide.setProgress(Math.max(0, th - 1));
        etTempHide.setText(getString(R.string.seconds_value, th));

        SeekBar skIdleAlpha = findViewById(R.id.skbar_idle_alpha_time);
        etIdleAlpha = findViewById(R.id.et_idle_alpha_time);
        int ia = prefs.getInt(Prefs.KEY_IDLE_ALPHA_TIME, 5);
        skIdleAlpha.setProgress(Math.max(0, ia - 1));
        etIdleAlpha.setText(getString(R.string.seconds_value, ia));

        skLongPress.setOnSeekBarChangeListener(this);
        skTempMove.setOnSeekBarChangeListener(this);
        skTempHide.setOnSeekBarChangeListener(this);
        skIdleAlpha.setOnSeekBarChangeListener(this);
    }

    private String formatLongPress(int ms) {
        return (ms / 1000) + "." + ((ms % 1000) / 100) + "s";
    }

    private void saveInt(String key, int value) {
        prefs.edit().putInt(key, value).apply();
        Intent intent = new Intent(Events.TIME_SETTING_UPDATE);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.ll_app_panel_setting) {
            startActivity(new Intent(this, AppPanelActivity.class));
        } else if (id == R.id.ll_qs_panel_setting) {
            startActivity(new Intent(this, QuickSettingActivity.class));
        } else if (id == R.id.ll_app_panel_gesture_again_setting) {
            openActionPicker(R.string.app_panel_trigger_gesture_again, Prefs.KEY_APP_PANEL_AGAIN, "recents");
        } else if (id == R.id.ll_qs_panel_gesture_again_setting) {
            openActionPicker(R.string.qs_panel_trigger_gesture_again, Prefs.KEY_QS_PANEL_AGAIN, "notification");
        } else if (id == R.id.ll_rm_notification) {
            if (NotificationManagerCompat.getEnabledListenerPackages(this).contains(getPackageName())) {
                Toast.makeText(this, R.string.notification_access_enabled, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, R.string.handle_notification, Toast.LENGTH_LONG).show();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, 1500L);
        }
    }

    private void openActionPicker(int labelRes, String key, String def) {
        Intent intent = new Intent(this, ActionPickActivity.class);
        intent.putExtra("label_src", labelRes);
        intent.putExtra("key", key);
        intent.putExtra("cur_action", prefs.getString(key, def));
        startActivity(intent);
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        int id = seekBar.getId();
        if (id == R.id.skbar_long_press_time) {
            int ms = progress * 100 + 200;
            saveInt(Prefs.KEY_LONG_PRESS_TIME, ms);
            etLongPress.setText(formatLongPress(ms));
        } else if (id == R.id.skbar_temp_move_time) {
            int sec = progress + 1;
            saveInt(Prefs.KEY_TEMP_MOVE_TIME, sec);
            etTempMove.setText(getString(R.string.seconds_value, sec));
        } else if (id == R.id.skbar_temp_hide_time) {
            int sec = progress + 1;
            saveInt(Prefs.KEY_TEMP_HIDE_TIME, sec);
            etTempHide.setText(getString(R.string.seconds_value, sec));
        } else if (id == R.id.skbar_idle_alpha_time) {
            int sec = progress + 1;
            saveInt(Prefs.KEY_IDLE_ALPHA_TIME, sec);
            etIdleAlpha.setText(getString(R.string.seconds_value, sec));
        }
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
    }
}
