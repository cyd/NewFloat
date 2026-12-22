package com.cyd.smarttouchpro;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;

/** Non-root implementations of the quick setting panel actions. */
public final class QuickActions {
    private QuickActions() {
    }

    public static boolean isWifiEnabled(Context context) {
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isBluetoothEnabled(Context context) {
        try {
            if (Build.VERSION.SDK_INT >= 31
                    && context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            return adapter != null && adapter.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    public static int getRingerMode(Context context) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? AudioManager.RINGER_MODE_NORMAL : am.getRingerMode();
    }

    public static boolean isAutoRotateEnabled(Context context) {
        return Settings.System.getInt(context.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
    }

    public static void openWifiPanel(Context context) {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= 29) {
                intent = new Intent(Settings.Panel.ACTION_WIFI);
            } else {
                intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                Intent intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception ignored) {
            }
        }
    }

    /** On Android 9 the Wi-Fi state can still be toggled directly. */
    public static void toggleWifiLegacy(Context context) {
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                wm.setWifiEnabled(!wm.isWifiEnabled());
            }
        } catch (Exception ignored) {
        }
    }

    public static void openBluetoothPanel(Context context) {
        // Non-system apps can no longer toggle Bluetooth silently; open the system Bluetooth screen.
        openBluetoothSettings(context);
    }

    public static void openWifiSettings(Context context) {
        startSettings(context, new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    public static void openBluetoothSettings(Context context) {
        startSettings(context, new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    public static void openSoundSettings(Context context) {
        startSettings(context, new Intent(Settings.ACTION_SOUND_SETTINGS));
    }

    public static void openNotificationPolicySettings(Context context) {
        startSettings(context, new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
    }

    public static void openWriteSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + context.getPackageName()));
        startSettings(context, intent);
    }

    private static void startSettings(Context context, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    /** Cycles normal -> silent -> normal; returns the new ringer mode. */
    public static int toggleRinger(Context context) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) {
            return AudioManager.RINGER_MODE_NORMAL;
        }
        int mode = am.getRingerMode();
        if (mode == AudioManager.RINGER_MODE_SILENT) {
            am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        } else {
            am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        }
        return am.getRingerMode();
    }

    public static void volumeUp(Context context) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
        }
    }

    /** Returns the toast string resource for the new state, or 0 when the toggle was not performed. */
    public static int toggleAutoRotate(Context context) {
        if (!Settings.System.canWrite(context)) {
            return 0;
        }
        boolean enabled = isAutoRotateEnabled(context);
        Settings.System.putInt(context.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, enabled ? 0 : 1);
        return enabled ? R.string.auto_rotation_disabled : R.string.auto_rotation_enabled;
    }
}
