package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;
import com.cyd.smarttouchpro.adapter.QuickPickAdapter;

public class QuickSettingPickActivity extends BaseActivity implements QuickPickAdapter.Listener {

    private SharedPreferences prefs;
    private String key;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_quicksetting_pick);
        setupActionBar();

        Intent intent = getIntent();
        setTitle(getString(intent.getIntExtra("label_src", R.string.qs_1)));
        key = intent.getStringExtra("key");
        if (key == null) {
            key = Prefs.KEY_QS_PREFIX + "1";
        }
        String current = intent.getStringExtra("cur_action");
        if (current == null) {
            current = Actions.NONE;
        }
        boolean hasWeixin = ResUtils.isInstalled(this, "com.tencent.mm");
        boolean hasAlipay = ResUtils.isInstalled(this, "com.eg.android.AlipayGphone");
        RecyclerView recyclerView = findViewById(R.id.rv_quicksettings);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new QuickPickAdapter(Actions.quickActionsForDevice(hasWeixin, hasAlipay), current, this));
    }

    @Override
    public void onQuickClick(String action) {
        prefs.edit().putString(key, action).apply();
        Intent intent = new Intent(Events.QUICK_SETTING_CHANGED);
        intent.setPackage(getPackageName());
        intent.putExtra("key_changed", key);
        intent.putExtra("key_new_value", action);
        sendBroadcast(intent);
        setResult(RESULT_OK);
        finish();
    }
}
