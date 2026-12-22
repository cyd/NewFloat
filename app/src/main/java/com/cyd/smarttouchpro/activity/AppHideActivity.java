package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;
import com.cyd.smarttouchpro.adapter.AppEntry;
import com.cyd.smarttouchpro.adapter.AppListAdapter;

import java.util.ArrayList;
import java.util.List;

public class AppHideActivity extends BaseActivity implements AppListAdapter.Listener {

    private static final int REQ_PICK_APP = 601;

    private SharedPreferences prefs;
    private TextView tvNoData;
    private AppListAdapter adapter;
    private final List<AppEntry> entries = new ArrayList<>();
    private String rawValue = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_app_hide);
        setupActionBar();
        tvNoData = findViewById(R.id.tv_nodata);
        RecyclerView recyclerView = findViewById(R.id.rv_hide_apps);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AppListAdapter(entries, true, this);
        recyclerView.setAdapter(adapter);
        reload();
    }

    private void reload() {
        rawValue = prefs.getString(Prefs.KEY_HIDDEN_APPS, "");
        entries.clear();
        if (!rawValue.isEmpty()) {
            PackageManager pm = getPackageManager();
            for (String pkg : rawValue.split(";")) {
                if (pkg.isEmpty()) {
                    continue;
                }
                try {
                    ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                    entries.add(new AppEntry(info.loadIcon(pm), info.loadLabel(pm).toString(), pkg));
                } catch (Exception ignored) {
                }
            }
        }
        adapter.notifyDataSetChanged();
        tvNoData.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void broadcastChanged() {
        Intent intent = new Intent(Events.HIDDEN_APPS_CHANGED);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    @Override
    public void onAppClick(int position, AppEntry entry) {
    }

    @Override
    public void onAppRemove(int position, AppEntry entry) {
        String updated = rawValue.replace(entry.pkg + ";", "");
        prefs.edit().putString(Prefs.KEY_HIDDEN_APPS, updated).apply();
        broadcastChanged();
        reload();
    }

    @Override
    protected int getMenuRes() {
        return R.menu.menu_app_hide;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_add) {
            Intent intent = new Intent(this, AppOrShortcutPickActivity.class);
            intent.putExtra("label_src", R.string.select_app);
            startActivityForResult(intent, REQ_PICK_APP);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_APP && resultCode == RESULT_OK && data != null) {
            String pkg = data.getStringExtra("cur_package");
            if (pkg == null) {
                return;
            }
            if (pkg.equals(getPackageName()) || ResUtils.isIme(pkg)) {
                Toast.makeText(this, R.string.cannot_hide_in_this_app, Toast.LENGTH_SHORT).show();
                return;
            }
            if (rawValue.contains(pkg + ";")) {
                return;
            }
            prefs.edit().putString(Prefs.KEY_HIDDEN_APPS, rawValue + pkg + ";").apply();
            broadcastChanged();
            reload();
        }
    }
}
