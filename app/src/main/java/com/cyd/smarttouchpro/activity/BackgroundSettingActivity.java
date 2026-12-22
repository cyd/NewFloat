package com.cyd.smarttouchpro.activity;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;

public class BackgroundSettingActivity extends BaseActivity implements View.OnClickListener {

    private TextView tvAllowBackgroundTip;
    private ImageView ivAllowIndicator;
    private ImageView ivRecentIndicator;
    private ImageView ivBatteryIndicator;
    private ImageView dividerRecentTip;
    private ImageView dividerAllowTip;
    private ImageView dividerBatteryTip;
    private Button btnRecent;
    private Button btnAllow;
    private Button btnBattery;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_keep_background);
        setupActionBar();

        ivRecentIndicator = findViewById(R.id.iv_lock_in_recentapps_indicator);
        ivAllowIndicator = findViewById(R.id.iv_allow_background_task_indicator);
        ivBatteryIndicator = findViewById(R.id.iv_ignore_battery_optimization_indicator);
        dividerRecentTip = findViewById(R.id.divider_lock_in_recentapps_tip);
        dividerAllowTip = findViewById(R.id.divider_allow_background_task_tip);
        dividerBatteryTip = findViewById(R.id.divider_ignore_battery_optimization_tip);
        btnRecent = findViewById(R.id.btn_goto_recentapps_setting);
        btnAllow = findViewById(R.id.btn_goto_background_task_setting);
        btnBattery = findViewById(R.id.btn_goto_ignore_battery_optimization_setting);
        tvAllowBackgroundTip = findViewById(R.id.tv_allow_background_task_tip);
        tvAllowBackgroundTip.setText(brandBackgroundTip());

        findViewById(R.id.ll_lock_in_recentapps).setOnClickListener(this);
        findViewById(R.id.ll_allow_background_task).setOnClickListener(this);
        findViewById(R.id.ll_ignore_battery_optimization).setOnClickListener(this);
        btnRecent.setOnClickListener(this);
        btnAllow.setOnClickListener(this);
        btnBattery.setOnClickListener(this);
    }

    private int brandBackgroundTip() {
        switch (ResUtils.brand()) {
            case "huawei":
            case "honor":
                return R.string.allow_background_task_tip_huawei;
            case "xiaomi":
                return R.string.allow_background_task_tip_xiaomi;
            case "oppo":
            case "realme":
            case "oneplus":
                return R.string.allow_background_task_tip_oppo;
            case "vivo":
                return R.string.allow_background_task_tip_vivo;
            default:
                return R.string.allow_background_task_tip_common;
        }
    }

    private void toggleSection(View tip, View divider, View button, ImageView indicator) {
        boolean show = tip.getVisibility() != View.VISIBLE;
        tip.setVisibility(show ? View.VISIBLE : View.GONE);
        if (divider != null) {
            divider.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (button != null) {
            button.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (indicator != null) {
            indicator.setImageResource(show ? R.drawable.ic_fold : R.drawable.ic_expand);
        }
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.ll_lock_in_recentapps) {
            toggleSection(findViewById(R.id.tv_lock_in_recentapps_tip), dividerRecentTip, btnRecent, ivRecentIndicator);
        } else if (id == R.id.ll_allow_background_task) {
            toggleSection(tvAllowBackgroundTip, dividerAllowTip, btnAllow, ivAllowIndicator);
        } else if (id == R.id.ll_ignore_battery_optimization) {
            toggleSection(findViewById(R.id.tv_ignore_battery_optimization_tip), dividerBatteryTip, btnBattery, ivBatteryIndicator);
        } else if (id == R.id.btn_goto_recentapps_setting) {
            if (!MainActivity.isAccessibilityEnabled(this)) {
                Toast.makeText(this, R.string.manually_open_recentapps, Toast.LENGTH_SHORT).show();
            } else {
                Intent intent = new Intent(Events.LAUNCH_RECENT_APPS);
                intent.setPackage(getPackageName());
                sendBroadcast(intent);
            }
        } else if (id == R.id.btn_goto_background_task_setting) {
            openAutoStartSetting();
        } else if (id == R.id.btn_goto_ignore_battery_optimization_setting) {
            openBatterySetting();
        }
    }

    private void openAppDetails() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean startComponent(String pkg, String cls) {
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(pkg, cls));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void openAutoStartSetting() {
        switch (ResUtils.brand()) {
            case "huawei":
            case "honor":
                if (!startComponent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
                        && !startComponent("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.bootstart.BootStartActivity")) {
                    openAppDetails();
                }
                break;
            case "xiaomi":
                if (!startComponent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")) {
                    openAppDetails();
                }
                break;
            case "vivo":
                Intent intent = new Intent();
                intent.setClassName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity");
                intent.setAction("secure.intent.action.softPermissionDetail");
                intent.putExtra("packagename", getPackageName());
                try {
                    startActivity(intent);
                } catch (Exception e) {
                    if (!startComponent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.PurviewTabActivity")) {
                        openAppDetails();
                    }
                }
                break;
            default:
                openAppDetails();
                break;
        }
    }

    private void openBatterySetting() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Toast.makeText(this, R.string.ignore_battery_optimization_done, Toast.LENGTH_LONG).show();
                return;
            }
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.function_not_support, Toast.LENGTH_SHORT).show();
            openAppDetails();
        }
    }
}
