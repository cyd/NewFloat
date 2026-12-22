package com.cyd.smarttouchpro.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioManager;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.cyd.smarttouchpro.ActionLabels;
import com.cyd.smarttouchpro.Actions;
import com.cyd.smarttouchpro.QuickActions;
import com.cyd.smarttouchpro.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The 8 slot quick setting panel that pops up around the floating ball. */
public class QuickPanelView extends LinearLayout implements View.OnClickListener, View.OnLongClickListener, View.OnTouchListener {

    public interface Listener {
        void onQuickAction(String action, boolean longClick);

        void onQuickPanelDismiss();

        void onQuickPanelInteraction();

        boolean isKeepScreenOn();

        boolean isTorchOn();
    }

    private static final int[] IDS = {
            R.id.iv_qs1, R.id.iv_qs2, R.id.iv_qs3, R.id.iv_qs4,
            R.id.iv_qs5, R.id.iv_qs6, R.id.iv_qs7, R.id.iv_qs8
    };

    private final ImageView[] icons = new ImageView[8];
    private final List<String> actions = new ArrayList<>(Arrays.asList(
            Actions.NONE, Actions.NONE, Actions.NONE, Actions.NONE,
            Actions.NONE, Actions.NONE, Actions.NONE, Actions.NONE));
    private Listener listener;

    public QuickPanelView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.layout_quick_settings, this, true);
        for (int i = 0; i < 8; i++) {
            icons[i] = findViewById(IDS[i]);
            icons[i].setOnClickListener(this);
            icons[i].setOnLongClickListener(this);
        }
        setOnTouchListener(this);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setActions(List<String> list) {
        actions.clear();
        for (int i = 0; i < 8; i++) {
            actions.add(list != null && i < list.size() && list.get(i) != null ? list.get(i) : Actions.NONE);
        }
    }

    public void refresh() {
        for (int i = 0; i < 8; i++) {
            icons[i].setImageResource(iconFor(actions.get(i)));
        }
    }

    private int iconFor(String action) {
        switch (action) {
            case Actions.WIFI:
                return QuickActions.isWifiEnabled(getContext()) ? R.drawable.ic_qs_wifi_on : R.drawable.ic_qs_wifi_off;
            case Actions.BLUETOOTH:
                return QuickActions.isBluetoothEnabled(getContext()) ? R.drawable.ic_qs_bluetooth_on : R.drawable.ic_qs_bluetooth_off;
            case Actions.MUTE:
                int mode = QuickActions.getRingerMode(getContext());
                if (mode == AudioManager.RINGER_MODE_SILENT) {
                    return R.drawable.ic_qs_ringmode_silent;
                }
                if (mode == AudioManager.RINGER_MODE_VIBRATE) {
                    return R.drawable.ic_qs_ringmode_vibrate;
                }
                return R.drawable.ic_qs_ringmode_normal;
            case Actions.ROTATION:
                return QuickActions.isAutoRotateEnabled(getContext()) ? R.drawable.ic_qs_rotation_on : R.drawable.ic_qs_rotation_locked;
            case Actions.SCREEN_ON:
                return listener != null && listener.isKeepScreenOn()
                        ? R.drawable.ic_qs_screen_always_on : R.drawable.ic_qs_screen_always_on_off;
            case Actions.FLASH_LIGHT:
                return listener != null && listener.isTorchOn()
                        ? R.drawable.ic_qs_flashlight_on : R.drawable.ic_qs_flashlight_off;
            default:
                return ActionLabels.staticQuickIcon(action);
        }
    }

    private int indexOf(View view) {
        for (int i = 0; i < 8; i++) {
            if (icons[i] == view) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void onClick(View view) {
        int index = indexOf(view);
        if (index >= 0 && listener != null) {
            listener.onQuickAction(actions.get(index), false);
        }
    }

    @Override
    public boolean onLongClick(View view) {
        int index = indexOf(view);
        if (index >= 0 && listener != null) {
            listener.onQuickAction(actions.get(index), true);
        }
        return true;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
            if (listener != null) {
                listener.onQuickPanelDismiss();
            }
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_DOWN && listener != null) {
            listener.onQuickPanelInteraction();
        }
        return false;
    }
}
