package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;

public class AppPanelActivity extends BaseActivity implements View.OnClickListener {

    private static final int[] ROW_IDS = {
            R.id.ll_app1, R.id.ll_app2, R.id.ll_app3, R.id.ll_app4,
            R.id.ll_app5, R.id.ll_app6, R.id.ll_app7, R.id.ll_app8
    };
    private static final int[] NAME_IDS = {
            R.id.tv_app1, R.id.tv_app2, R.id.tv_app3, R.id.tv_app4,
            R.id.tv_app5, R.id.tv_app6, R.id.tv_app7, R.id.tv_app8
    };
    private static final int[] ICON_IDS = {
            R.id.iv_app1, R.id.iv_app2, R.id.iv_app3, R.id.iv_app4,
            R.id.iv_app5, R.id.iv_app6, R.id.iv_app7, R.id.iv_app8
    };
    private static final int[] LABEL_RES = {
            R.string.app_1, R.string.app_2, R.string.app_3, R.string.app_4,
            R.string.app_5, R.string.app_6, R.string.app_7, R.string.app_8
    };

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_app_panel);
        setupActionBar();
        for (int id : ROW_IDS) {
            findViewById(id).setOnClickListener(this);
        }
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < 8; i++) {
            String slot = Prefs.KEY_APP_PREFIX + (i + 1);
            String value = prefs.getString(slot, "");
            String name = prefs.getString(slot + "_name", "");
            TextView tv = findViewById(NAME_IDS[i]);
            ImageView iv = findViewById(ICON_IDS[i]);
            if (value.isEmpty()) {
                tv.setText(R.string.qs_none);
            } else if (!name.isEmpty()) {
                tv.setText(name);
            } else {
                tv.setText(ResUtils.nameForAppValue(this, value));
            }
            iv.setImageDrawable(ResUtils.drawableForAppValue(this, value));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        for (int i = 0; i < 8; i++) {
            if (ROW_IDS[i] == id) {
                Intent intent = new Intent(this, AppOrShortcutPickActivity.class);
                intent.putExtra("label_src", LABEL_RES[i]);
                startActivityForResult(intent, 301 + i);
                return;
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || requestCode < 301 || requestCode > 308) {
            return;
        }
        int index = requestCode - 301;
        String pkg = data.getStringExtra("cur_package");
        String pkgName = data.getStringExtra("cur_package_name");
        String shortcutIntent = data.getStringExtra("shortcut_intent");
        String shortcutName = data.getStringExtra("shortcut_name");
        String value;
        String name;
        if (pkg == null) {
            value = shortcutIntent;
            if (Actions.WEIXIN_SCAN.equals(shortcutIntent)) {
                name = getString(R.string.action_wx_scan);
            } else if (Actions.ALIPAY_SCAN.equals(shortcutIntent)) {
                name = getString(R.string.action_alipay_scan);
            } else if (Actions.ALIPAY_QRCODE.equals(shortcutIntent)) {
                name = getString(R.string.action_alipay_qrcode);
            } else {
                name = shortcutName != null ? shortcutName : "";
            }
        } else {
            value = pkg;
            name = pkgName != null ? pkgName : ResUtils.appLabel(this, pkg);
        }
        String slot = Prefs.KEY_APP_PREFIX + (index + 1);
        prefs.edit().putString(slot, value).putString(slot + "_name", name).apply();
        Intent broadcast = new Intent(Events.PANEL_APP_CHANGED);
        broadcast.setPackage(getPackageName());
        sendBroadcast(broadcast);
        refresh();
    }
}
