package com.cyd.smarttouchpro.adapter;

import android.graphics.drawable.Drawable;

/** A simple app entry used by the pickers and the hidden app list. */
public class AppEntry {
    public final Drawable icon;
    public final String name;
    public final String pkg;
    /** Activity class name, only used for shortcut entries. */
    public final String activity;

    public AppEntry(Drawable icon, String name, String pkg) {
        this(icon, name, pkg, null);
    }

    public AppEntry(Drawable icon, String name, String pkg, String activity) {
        this.icon = icon;
        this.name = name;
        this.pkg = pkg;
        this.activity = activity;
    }
}
