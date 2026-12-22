package com.cyd.smarttouchpro.activity;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;
import com.cyd.smarttouchpro.adapter.AppEntry;
import com.cyd.smarttouchpro.adapter.AppListAdapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AppOrShortcutPickActivity extends BaseActivity implements View.OnClickListener {

    private static final int REQ_CREATE_SHORTCUT = 123;

    private ViewPager pager;
    private TextView tvApp;
    private TextView tvShortcut;
    private AppListAdapter appAdapter;
    private AppListAdapter shortcutAdapter;
    private final List<AppEntry> appEntries = new ArrayList<>();
    private final List<AppEntry> shortcutEntries = new ArrayList<>();
    private boolean appOnly;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_apporshortcutpick);
        setupActionBar();

        LinearLayout titleBar = findViewById(R.id.ll_title);
        String title = getString(getIntent().getIntExtra("label_src", R.string.select_app_or_shortcut));
        setTitle(title);
        appOnly = title.equals(getString(R.string.select_app));
        if (appOnly) {
            titleBar.setVisibility(View.GONE);
        }

        appAdapter = new AppListAdapter(appEntries, false, new AppListAdapter.Listener() {
            @Override
            public void onAppClick(int position, AppEntry entry) {
                returnApp(entry);
            }

            @Override
            public void onAppRemove(int position, AppEntry entry) {
            }
        });
        shortcutAdapter = new AppListAdapter(shortcutEntries, false, new AppListAdapter.Listener() {
            @Override
            public void onAppClick(int position, AppEntry entry) {
                returnShortcut(entry);
            }

            @Override
            public void onAppRemove(int position, AppEntry entry) {
            }
        });

        pager = findViewById(R.id.pager);
        pager.setAdapter(new PickPagerAdapter());
        tvApp = findViewById(R.id.tv_app);
        tvShortcut = findViewById(R.id.tv_shortcut);
        tvApp.setOnClickListener(this);
        tvShortcut.setOnClickListener(this);
        updateTabs();
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                updateTabs();
            }
        });

        loadApps();
        if (!appOnly) {
            loadShortcuts();
        }
    }

    private void updateTabs() {
        boolean apps = pager.getCurrentItem() == 0;
        tvApp.setTextColor(apps ? 0xFFFFFFFF : 0xFFCCCCCC);
        tvShortcut.setTextColor(apps ? 0xFFCCCCCC : 0xFFFFFFFF);
    }

    private void loadApps() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppEntry> result = new ArrayList<>();
                try {
                    PackageManager pm = getPackageManager();
                    Intent intent = new Intent(Intent.ACTION_MAIN, null);
                    intent.addCategory(Intent.CATEGORY_LAUNCHER);
                    List<ResolveInfo> list = pm.queryIntentActivities(intent, 0);
                    Collections.sort(list, new ResolveInfo.DisplayNameComparator(pm));
                    for (ResolveInfo ri : list) {
                        if (ri.activityInfo == null) {
                            continue;
                        }
                        try {
                            Drawable icon = ri.loadIcon(pm);
                            String label = ri.loadLabel(pm).toString();
                            result.add(new AppEntry(icon, label, ri.activityInfo.packageName));
                        } catch (Exception ignored) {
                        }
                    }
                } catch (Exception ignored) {
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        appEntries.clear();
                        appEntries.addAll(result);
                        appAdapter.notifyDataSetChanged();
                    }
                });
            }
        }).start();
    }

    private void loadShortcuts() {
        final List<AppEntry> special = new ArrayList<>();
        if (ResUtils.isInstalled(this, "com.tencent.mm")) {
            special.add(new AppEntry(getResources().getDrawable(R.drawable.ic_wx_scan, getTheme()),
                    getString(R.string.action_wx_scan), "weixin_scan"));
        }
        if (ResUtils.isInstalled(this, "com.eg.android.AlipayGphone")) {
            special.add(new AppEntry(getResources().getDrawable(R.drawable.ic_alipay_scan, getTheme()),
                    getString(R.string.action_alipay_scan), "alipay_scan"));
            special.add(new AppEntry(getResources().getDrawable(R.drawable.ic_alipay_qrcode, getTheme()),
                    getString(R.string.action_alipay_qrcode), "alipay_qrcode"));
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppEntry> result = new ArrayList<>(special);
                try {
                    PackageManager pm = getPackageManager();
                    List<ResolveInfo> list = pm.queryIntentActivities(new Intent(Intent.ACTION_CREATE_SHORTCUT), 0);
                    Collections.sort(list, new ResolveInfo.DisplayNameComparator(pm));
                    for (ResolveInfo ri : list) {
                        if (ri.activityInfo == null) {
                            continue;
                        }
                        try {
                            Drawable icon = ri.loadIcon(pm);
                            String label = ri.loadLabel(pm).toString();
                            result.add(new AppEntry(icon, label, ri.activityInfo.packageName, ri.activityInfo.name));
                        } catch (Exception ignored) {
                        }
                    }
                } catch (Exception ignored) {
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        shortcutEntries.clear();
                        shortcutEntries.addAll(result);
                        shortcutAdapter.notifyDataSetChanged();
                    }
                });
            }
        }).start();
    }

    private void returnApp(AppEntry entry) {
        Intent data = new Intent();
        data.putExtra("cur_package", entry.pkg);
        data.putExtra("cur_package_name", entry.name);
        setResult(RESULT_OK, data);
        finish();
    }

    private void returnShortcut(AppEntry entry) {
        if (entry.activity == null) {
            Intent data = new Intent();
            data.putExtra("shortcut_name", entry.pkg);
            data.putExtra("shortcut_intent", entry.pkg);
            setResult(RESULT_OK, data);
            finish();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_SHORTCUT);
            intent.setComponent(new ComponentName(entry.pkg, entry.activity));
            startActivityForResult(intent, REQ_CREATE_SHORTCUT);
        } catch (Exception e) {
            Toast.makeText(this, R.string.shortcut_fail, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_CREATE_SHORTCUT) {
            return;
        }
        if (resultCode != RESULT_OK || data == null) {
            Toast.makeText(this, R.string.shortcut_uncomplete, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent shortcutIntent = data.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT);
        String name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME);
        if (shortcutIntent == null) {
            Toast.makeText(this, R.string.shortcut_fail, Toast.LENGTH_SHORT).show();
            return;
        }
        String uri = shortcutIntent.toUri(Intent.URI_INTENT_SCHEME);
        Intent result = new Intent();
        result.putExtra("shortcut_name", name != null ? name : "");
        result.putExtra("shortcut_intent", uri);
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.tv_app) {
            pager.setCurrentItem(0);
        } else if (id == R.id.tv_shortcut) {
            pager.setCurrentItem(1);
        }
        updateTabs();
    }

    private class PickPagerAdapter extends PagerAdapter {
        @Override
        public int getCount() {
            return appOnly ? 1 : 2;
        }

        @Override
        public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
            return view == object;
        }

        @NonNull
        @Override
        public Object instantiateItem(@NonNull ViewGroup container, int position) {
            boolean shortcuts = !appOnly && position == 1;
            int layout = shortcuts ? R.layout.activity_shortcut_pick : R.layout.activity_app_pick;
            View view = LayoutInflater.from(AppOrShortcutPickActivity.this).inflate(layout, container, false);
            RecyclerView rv = view.findViewById(shortcuts ? R.id.rv_shortcuts : R.id.rv_allapps);
            rv.setLayoutManager(new LinearLayoutManager(AppOrShortcutPickActivity.this));
            rv.setAdapter(shortcuts ? shortcutAdapter : appAdapter);
            container.addView(view);
            return view;
        }

        @Override
        public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
            container.removeView((View) object);
        }
    }
}
