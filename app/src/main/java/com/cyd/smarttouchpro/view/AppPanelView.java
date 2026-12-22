package com.cyd.smarttouchpro.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;

import java.util.ArrayList;
import java.util.List;

/** The 8 slot app launch panel that pops up around the floating ball. */
public class AppPanelView extends LinearLayout implements View.OnClickListener, View.OnLongClickListener, View.OnTouchListener {

    public interface Listener {
        void onAppPanelLaunch(String value);

        void onAppPanelEdit();

        void onAppPanelDismiss();

        void onAppPanelInteraction();
    }

    private static final int[] IDS = {
            R.id.iv_app1, R.id.iv_app2, R.id.iv_app3, R.id.iv_app4,
            R.id.iv_app5, R.id.iv_app6, R.id.iv_app7, R.id.iv_app8
    };

    private final ImageView[] icons = new ImageView[8];
    private final List<String> values = new ArrayList<>();
    private Listener listener;

    public AppPanelView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.layout_app_launch_panel, this, true);
        for (int i = 0; i < 8; i++) {
            icons[i] = findViewById(IDS[i]);
            icons[i].setOnClickListener(this);
            icons[i].setOnLongClickListener(this);
            values.add("");
        }
        setOnTouchListener(this);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setValues(List<String> list) {
        values.clear();
        for (int i = 0; i < 8; i++) {
            values.add(list != null && i < list.size() && list.get(i) != null ? list.get(i) : "");
        }
    }

    public void refresh() {
        for (int i = 0; i < 8; i++) {
            icons[i].setImageDrawable(ResUtils.drawableForAppValue(getContext(), values.get(i)));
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
            listener.onAppPanelLaunch(values.get(index));
        }
    }

    @Override
    public boolean onLongClick(View view) {
        if (listener != null) {
            listener.onAppPanelEdit();
        }
        return true;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_OUTSIDE) {
            if (listener != null) {
                listener.onAppPanelDismiss();
            }
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_DOWN && listener != null) {
            listener.onAppPanelInteraction();
        }
        return false;
    }
}
