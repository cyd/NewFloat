package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.cyd.smarttouchpro.ActionLabels;
import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;

public class QuickSettingActivity extends BaseActivity implements View.OnClickListener {

    private static final int[] ROW_IDS = {
            R.id.ll_quick1, R.id.ll_quick2, R.id.ll_quick3, R.id.ll_quick4,
            R.id.ll_quick5, R.id.ll_quick6, R.id.ll_quick7, R.id.ll_quick8
    };
    private static final int[] NAME_IDS = {
            R.id.tv_quick1, R.id.tv_quick2, R.id.tv_quick3, R.id.tv_quick4,
            R.id.tv_quick5, R.id.tv_quick6, R.id.tv_quick7, R.id.tv_quick8
    };
    private static final int[] ICON_IDS = {
            R.id.iv_qs1, R.id.iv_qs2, R.id.iv_qs3, R.id.iv_qs4,
            R.id.iv_qs5, R.id.iv_qs6, R.id.iv_qs7, R.id.iv_qs8
    };
    private static final int[] LABEL_RES = {
            R.string.qs_1, R.string.qs_2, R.string.qs_3, R.string.qs_4,
            R.string.qs_5, R.string.qs_6, R.string.qs_7, R.string.qs_8
    };

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_quicksetting);
        setupActionBar();
        for (int id : ROW_IDS) {
            findViewById(id).setOnClickListener(this);
        }
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < 8; i++) {
            String action = prefs.getString(Prefs.KEY_QS_PREFIX + (i + 1), Actions.NONE);
            TextView name = findViewById(NAME_IDS[i]);
            ImageView icon = findViewById(ICON_IDS[i]);
            name.setText(ActionLabels.quickLabelRes(action));
            icon.setImageResource(ActionLabels.staticQuickIcon(action));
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
                Intent intent = new Intent(this, QuickSettingPickActivity.class);
                intent.putExtra("label_src", LABEL_RES[i]);
                intent.putExtra("key", Prefs.KEY_QS_PREFIX + (i + 1));
                intent.putExtra("cur_action", prefs.getString(Prefs.KEY_QS_PREFIX + (i + 1), Actions.NONE));
                startActivityForResult(intent, 401 + i);
                return;
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            refresh();
        }
    }
}
