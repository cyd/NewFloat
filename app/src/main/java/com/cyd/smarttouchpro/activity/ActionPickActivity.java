package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.adapter.ActionPickAdapter;

import java.util.List;

public class ActionPickActivity extends BaseActivity implements ActionPickAdapter.Listener {

    private static final int REQ_PICK_APP_OR_SHORTCUT = 401;

    private SharedPreferences prefs;
    private String key;
    private List<String> actions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_function_pick);
        setupActionBar();

        Intent intent = getIntent();
        setTitle(getString(intent.getIntExtra("label_src", R.string.single_click)));
        key = intent.getStringExtra("key");
        if (key == null) {
            key = Prefs.KEY_SINGLE_CLICK;
        }
        String current = Actions.normalize(intent.getStringExtra("cur_action"));
        actions = Prefs.KEY_LONG_PRESS.equals(key) ? Actions.LONG_PRESS_ACTIONS : Actions.GESTURE_ACTIONS;

        RecyclerView recyclerView = findViewById(R.id.rv_functions);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new ActionPickAdapter(actions, current, this));
        int scrollTo = actions.indexOf(Actions.APP_OR_SHORTCUT);
        if ((current.startsWith("pkg:") || current.startsWith("sct:")) && scrollTo >= 0) {
            recyclerView.scrollToPosition(scrollTo);
        } else {
            int index = actions.indexOf(current);
            if (index >= 0) {
                recyclerView.scrollToPosition(index);
            }
        }
    }

    private void save(String action) {
        prefs.edit().putString(key, action).apply();
        Intent intent = new Intent(Events.GESTURE_CHANGED);
        intent.setPackage(getPackageName());
        intent.putExtra("key_changed", key);
        intent.putExtra("key_new_value", action);
        sendBroadcast(intent);
        setResult(RESULT_OK);
        finish();
    }

    @Override
    public void onActionClick(String action) {
        if (Actions.APP_OR_SHORTCUT.equals(action)) {
            Intent intent = new Intent(this, AppOrShortcutPickActivity.class);
            intent.putExtra("label_src", R.string.select_app_or_shortcut);
            startActivityForResult(intent, REQ_PICK_APP_OR_SHORTCUT);
        } else if (Actions.QUICK_SETTING.equals(action)) {
            showNoticeDialog(R.string.quick_setting_notice, QuickSettingActivity.class, action);
        } else if (Actions.APP_PANEL.equals(action)) {
            showNoticeDialog(R.string.app_panel_notice, AppPanelActivity.class, action);
        } else {
            save(action);
        }
    }

    private void showNoticeDialog(int messageRes, final Class<?> target, final String action) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title)
                .setMessage(messageRes)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    prefs.edit().putString(key, action).apply();
                    Intent broadcast = new Intent(Events.GESTURE_CHANGED);
                    broadcast.setPackage(getPackageName());
                    broadcast.putExtra("key_changed", key);
                    broadcast.putExtra("key_new_value", action);
                    sendBroadcast(broadcast);
                    setResult(RESULT_OK);
                    startActivity(new Intent(this, target));
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_APP_OR_SHORTCUT && resultCode == RESULT_OK && data != null) {
            String pkg = data.getStringExtra("cur_package");
            String pkgName = data.getStringExtra("cur_package_name");
            String shortcutName = data.getStringExtra("shortcut_name");
            String shortcutIntent = data.getStringExtra("shortcut_intent");
            String value;
            if (shortcutName != null) {
                if (Actions.WEIXIN_SCAN.equals(shortcutName) || Actions.ALIPAY_SCAN.equals(shortcutName)
                        || Actions.ALIPAY_QRCODE.equals(shortcutName)) {
                    value = shortcutName;
                } else {
                    value = "sct:" + shortcutName + "-" + shortcutIntent;
                }
            } else {
                value = "pkg:" + pkgName + "-" + pkg;
            }
            save(value);
        }
    }
}
