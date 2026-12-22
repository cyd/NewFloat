package com.cyd.smarttouchpro.service;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Locale;

/**
 * Removes the system notification that says "新悬浮 is displaying over other apps"
 * so the user is not bothered by it. Optional; requires notification access
 * (其它设置 -> 去除"正在应用上层显示"通知).
 */
public class NotificationListener extends NotificationListenerService {

    private static final long SNOOZE_MS = 999999999999L;

    private static void append(StringBuilder sb, CharSequence cs) {
        if (cs != null) {
            sb.append(cs).append('\n');
        }
    }

    private static boolean isSystemPackage(String pkg) {
        if (pkg == null) {
            return false;
        }
        return "android".equals(pkg)
                || pkg.startsWith("com.android.")
                || pkg.startsWith("com.coloros")
                || pkg.startsWith("com.oplus")
                || pkg.startsWith("com.oppo")
                || pkg.startsWith("com.heytap")
                || pkg.startsWith("com.realme");
    }

    /**
     * The wording of the overlay notice differs between Android versions and OEMs:
     * older builds put the app name in the title and the explanation in the text, while newer
     * builds put the whole sentence ("新悬浮 正在其他应用的上层显示") in the title and use the
     * text for something else. So check all text fields together instead of title/text separately.
     */
    private static boolean isOverlayNotice(StatusBarNotification sbn) {
        if (sbn == null || !isSystemPackage(sbn.getPackageName())) {
            return false;
        }
        Notification notification = sbn.getNotification();
        if (notification == null) {
            return false;
        }
        StringBuilder sb = new StringBuilder();
        Bundle extras = notification.extras;
        if (extras != null) {
            append(sb, extras.getCharSequence(Notification.EXTRA_TITLE));
            append(sb, extras.getCharSequence(Notification.EXTRA_TITLE_BIG));
            append(sb, extras.getCharSequence(Notification.EXTRA_TEXT));
            append(sb, extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
            append(sb, extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
            append(sb, extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT));
        }
        append(sb, notification.tickerText);
        String content = sb.toString();
        if (content.isEmpty()) {
            return false;
        }
        String lower = content.toLowerCase(Locale.ROOT);
        boolean nameMatch = content.contains("新悬浮");
        if (!nameMatch) {
            return false;
        }
        return content.contains("上层") || content.contains("上層")
                || content.contains("显示内容") || content.contains("顯示內容")
                || lower.contains("over other apps") || lower.contains("displaying over")
                || lower.contains("draw over") || lower.contains("overlay");
    }

    private void suppress(StatusBarNotification sbn) {
        String key = sbn.getKey();
        if (key == null) {
            return;
        }
        try {
            cancelNotification(key);
        } catch (Exception ignored) {
        }
        try {
            snoozeNotification(key, SNOOZE_MS);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active == null) {
                return;
            }
            for (StatusBarNotification sbn : active) {
                if (isOverlayNotice(sbn)) {
                    suppress(sbn);
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (isOverlayNotice(sbn)) {
            suppress(sbn);
        }
    }
}
