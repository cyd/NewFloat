package com.cyd.smarttouchpro.activity;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.cyd.smarttouchpro.R;

/**
 * Base activity that draws its own title bar and handles system bar insets explicitly.
 *
 * <p>Starting with Android 15, apps targeting API 35+ are forced edge-to-edge, and AppCompat's
 * built-in ActionBar decor does not offset its content on every OEM build (content can be drawn
 * underneath the status bar and the title bar). Building the chrome here keeps the layout correct
 * on every Android version from 9 to 17.</p>
 */
public abstract class BaseActivity extends AppCompatActivity {

    private static final int TOOLBAR_HEIGHT_DP = 56;
    private static final int TOUCH_TARGET_DP = 48;

    private LinearLayout rootLayout;
    private View statusBarSpacer;
    private TextView titleView;
    private ImageButton overflowButton;
    private FrameLayout contentContainer;
    private boolean chromeInstalled;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupEdgeToEdge();
        requestHighRefreshRate();
        buildChrome();
    }

    /**
     * Asks the window to run in the highest supported refresh rate mode (e.g. 120Hz) so that
     * scrolling the settings lists stays smooth. Some OEM skins otherwise keep ordinary apps at
     * 60Hz even on high refresh rate displays.
     */
    private void requestHighRefreshRate() {
        try {
            Display display = Build.VERSION.SDK_INT >= 30 ? getDisplay()
                    : getWindowManager().getDefaultDisplay();
            if (display == null) {
                return;
            }
            Display.Mode current = display.getMode();
            Display.Mode[] modes = display.getSupportedModes();
            if (modes == null || modes.length == 0) {
                return;
            }
            int width = current != null ? current.getPhysicalWidth() : 0;
            int height = current != null ? current.getPhysicalHeight() : 0;
            float bestRate = current != null ? current.getRefreshRate() : 0f;
            int bestId = current != null ? current.getModeId() : 0;
            for (Display.Mode mode : modes) {
                if (width > 0 && (mode.getPhysicalWidth() != width || mode.getPhysicalHeight() != height)) {
                    continue;
                }
                if (mode.getRefreshRate() > bestRate + 0.1f) {
                    bestRate = mode.getRefreshRate();
                    bestId = mode.getModeId();
                }
            }
            if (bestId != 0) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.preferredDisplayModeId = bestId;
                lp.preferredRefreshRate = bestRate;
                getWindow().setAttributes(lp);
            }
        } catch (Exception ignored) {
        }
    }

    /** Whether the title bar shows an up/back arrow. The launcher screen hides it. */
    protected boolean showUpButton() {
        return true;
    }

    /** Overflow menu resource shown in the title bar, or 0 for no overflow button. */
    protected int getMenuRes() {
        return 0;
    }

    /** Kept for readability at call sites; the title bar is created by this class. */
    protected void setupActionBar() {
        // No-op: see buildChrome().
    }

    private void setupEdgeToEdge() {
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        if (Build.VERSION.SDK_INT < 35) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 29) {
                window.setStatusBarContrastEnforced(false);
                window.setNavigationBarContrastEnforced(false);
            }
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }
        // AppCompat's sub-decor consumes system bar insets itself on some versions; disable it so
        // that the chrome below is the only place handling insets.
        View actionBarRoot = findViewById(androidx.appcompat.R.id.action_bar_root);
        if (actionBarRoot != null) {
            actionBarRoot.setFitsSystemWindows(false);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
    }

    private void buildChrome() {
        final float density = getResources().getDisplayMetrics().density;
        final int primary = ContextCompat.getColor(this, R.color.colorPrimary);
        final int background = ContextCompat.getColor(this, R.color.content_background);

        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(background);

        // Coloured strip behind the status bar so white status bar icons stay readable.
        statusBarSpacer = new View(this);
        statusBarSpacer.setBackgroundColor(primary);
        rootLayout.addView(statusBarSpacer,
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(primary);
        rootLayout.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(TOOLBAR_HEIGHT_DP * density)));

        boolean showUp = showUpButton();
        ImageButton backButton = new ImageButton(this);
        backButton.setImageResource(R.drawable.ic_arrow_back);
        backButton.setScaleType(ImageView.ScaleType.CENTER);
        backButton.setBackgroundResource(R.drawable.bg_toolbar_button);
        backButton.setContentDescription(getString(R.string.back));
        backButton.setOnClickListener(v -> finish());
        backButton.setVisibility(showUp ? View.VISIBLE : View.GONE);
        toolbar.addView(backButton, new LinearLayout.LayoutParams(
                Math.round(TOUCH_TARGET_DP * density), ViewGroup.LayoutParams.MATCH_PARENT));

        titleView = new TextView(this);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity(Gravity.CENTER_VERTICAL);
        titleView.setPadding(showUp ? 0 : Math.round(16 * density), 0, 0, 0);
        toolbar.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        overflowButton = new ImageButton(this);
        overflowButton.setImageResource(R.drawable.ic_more_vert);
        overflowButton.setScaleType(ImageView.ScaleType.CENTER);
        overflowButton.setBackgroundResource(R.drawable.bg_toolbar_button);
        overflowButton.setContentDescription(getString(R.string.more));
        overflowButton.setOnClickListener(v -> showOverflowMenu());
        overflowButton.setVisibility(getMenuRes() != 0 ? View.VISIBLE : View.GONE);
        toolbar.addView(overflowButton, new LinearLayout.LayoutParams(
                Math.round(TOUCH_TARGET_DP * density), ViewGroup.LayoutParams.MATCH_PARENT));

        contentContainer = new FrameLayout(this);
        rootLayout.addView(contentContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        super.setContentView(rootLayout);
        chromeInstalled = true;
        setTitle(getTitle());
        applyInsets();
    }

    private void applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            ViewGroup.LayoutParams lp = statusBarSpacer.getLayoutParams();
            if (lp.height != bars.top) {
                lp.height = bars.top;
                statusBarSpacer.setLayoutParams(lp);
            }
            if (v.getPaddingLeft() != bars.left || v.getPaddingRight() != bars.right) {
                v.setPadding(bars.left, 0, bars.right, 0);
            }
            if (contentContainer.getPaddingBottom() != bars.bottom) {
                contentContainer.setPadding(0, 0, 0, bars.bottom);
            }
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(rootLayout);
    }

    private void showOverflowMenu() {
        int menuRes = getMenuRes();
        if (menuRes == 0) {
            return;
        }
        PopupMenu popup = new PopupMenu(this, overflowButton);
        getMenuInflater().inflate(menuRes, popup.getMenu());
        popup.setOnMenuItemClickListener(this::onOptionsItemSelected);
        popup.show();
    }

    @Override
    public void setTitle(CharSequence title) {
        if (titleView != null) {
            titleView.setText(title);
        }
        super.setTitle(title);
    }

    @Override
    public void setTitle(int titleId) {
        setTitle(getText(titleId));
    }

    @Override
    public void setContentView(int layoutResID) {
        if (!chromeInstalled) {
            super.setContentView(layoutResID);
            return;
        }
        contentContainer.removeAllViews();
        getLayoutInflater().inflate(layoutResID, contentContainer, true);
    }

    @Override
    public void setContentView(View view) {
        if (!chromeInstalled) {
            super.setContentView(view);
            return;
        }
        contentContainer.removeAllViews();
        contentContainer.addView(view);
    }

    @Override
    public void setContentView(View view, ViewGroup.LayoutParams params) {
        if (!chromeInstalled) {
            super.setContentView(view, params);
            return;
        }
        contentContainer.removeAllViews();
        contentContainer.addView(view, params);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
