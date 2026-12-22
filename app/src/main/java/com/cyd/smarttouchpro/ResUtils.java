package com.cyd.smarttouchpro;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Small helpers shared by activities and the floating service. */
public final class ResUtils {
    public static final String CUSTOM_ICON_FILE = "float_icon_custom.png";

    private static final String[] IME_PACKAGES = {
            "com.iflytek.inputmethod", "com.google.android.inputmethod.pinyin", "com.baidu.input",
            "com.xinshuru.inputmethod", "com.sohu.inputmethod.sogou", "com.suihan.version3",
            "com.tencent.qqpinyin", "com.cootek.smartinputv5", "com.emoji.keyboard.touchpal",
            "com.baidu.input_huawei", "com.baidu.input_yijia", "com.adamrocker.android.input.simeji",
            "com.bingime.ime", "com.komoxo.octopusime", "com.google.android.inputmethod.latin",
            "com.touchtype.swiftkey", "com.google.android.inputmethod.jse", "com.baidu.input_mi",
            "com.iflytek.inputmethod.smartisan", "com.iflytek.inputmethod.google",
            "com.sohu.inputmethod.sogou.xiaomi", "com.sohu.inputmethod.sogou.chuizi",
            "com.emoji.keyboard.touchpal.oem"
    };

    private ResUtils() {
    }

    public static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static int defaultIconRes(String name) {
        if ("icon1".equals(name)) {
            return R.drawable.float_icon_transparent_1;
        }
        if ("icon2".equals(name)) {
            return R.drawable.float_icon_transparent_2;
        }
        if ("icon3".equals(name)) {
            return R.drawable.float_icon_transparent_3;
        }
        return R.drawable.float_icon_transparent;
    }

    public static Drawable loadCustomIcon(Context context) {
        File file = new File(context.getFilesDir(), CUSTOM_ICON_FILE);
        if (!file.exists()) {
            return null;
        }
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bitmap == null) {
            return null;
        }
        return new BitmapDrawable(context.getResources(), bitmap);
    }

    public static Drawable loadBallIcon(Context context, SharedPreferences prefs) {
        if (prefs.getBoolean(Prefs.KEY_CUSTOM_ICON_USED, false)) {
            Drawable custom = loadCustomIcon(context);
            if (custom != null) {
                return custom;
            }
        }
        return context.getResources().getDrawable(
                defaultIconRes(prefs.getString(Prefs.KEY_CUR_DEF_ICON, "icon0")), context.getTheme());
    }

    /** Reads an image from a content uri, crops it to a circle when requested and stores it internally. */
    public static boolean saveCustomIcon(Context context, Uri uri, boolean round) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return false;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return false;
            }
            int sample = 1;
            while (bounds.outWidth / sample > 200 || bounds.outHeight / sample > 200) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap src;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return false;
                }
                src = BitmapFactory.decodeStream(in, null, opts);
            }
            if (src == null) {
                return false;
            }
            Bitmap out = round ? circleCrop(src) : src;
            File file = new File(context.getFilesDir(), CUSTOM_ICON_FILE);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                out.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static Bitmap circleCrop(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int size = Math.min(w, h);
        int left = (w - size) / 2;
        int top = (h - size) / 2;
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = size / 2f;
        canvas.drawCircle(r, r, r, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(src, new Rect(left, top, left + size, top + size),
                new Rect(0, 0, size, size), paint);
        return out;
    }

    public static boolean isIme(String pkg) {
        if (pkg == null) {
            return false;
        }
        for (String s : IME_PACKAGES) {
            if (pkg.equals(s) || pkg.contains(s)) {
                return true;
            }
        }
        return pkg.contains("com.baidu.input") || pkg.contains("com.google.android.inputmethod")
                || pkg.contains("com.android.inputmethod") || pkg.contains("com.sohu.inputmethod")
                || pkg.contains("com.iflytek.inputmethod");
    }

    public static String brand() {
        String brand = Build.BRAND;
        if (brand == null) {
            return "others";
        }
        String b = brand.toLowerCase(java.util.Locale.ROOT);
        switch (b) {
            case "xiaomi":
            case "redmi":
            case "poco":
                return "xiaomi";
            case "huawei":
                return "huawei";
            case "honor":
                return "honor";
            case "oppo":
                return "oppo";
            case "realme":
                return "realme";
            case "oneplus":
                return "oneplus";
            case "vivo":
            case "iqoo":
                return "vivo";
            case "samsung":
                return "samsung";
            case "smartisan":
                return "smartisan";
            default:
                return "others";
        }
    }

    public static boolean isInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String appLabel(Context context, String pkg) {
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    public static Drawable appIcon(Context context, String pkg) {
        try {
            return context.getPackageManager().getApplicationIcon(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    public static void launchWeixinScan(Context context) {
        if (!isInstalled(context, "com.tencent.mm")) {
            return;
        }
        try {
            Intent i = context.getPackageManager().getLaunchIntentForPackage("com.tencent.mm");
            if (i == null) {
                return;
            }
            i.putExtra("LauncherUI.From.Scaner.Shortcut", true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(i);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void launchAlipayScan(Context context) {
        if (!isInstalled(context, "com.eg.android.AlipayGphone")) {
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("alipayqr://platformapi/startapp?saId=10000007&source=shortcut"));
            i.setComponent(new ComponentName("com.eg.android.AlipayGphone",
                    "com.alipay.mobile.quinox.LauncherActivity.alias"));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(i);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void launchAlipayQrcode(Context context) {
        if (!isInstalled(context, "com.eg.android.AlipayGphone")) {
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("alipayqr://platformapi/startapp?saId=20000056"));
            i.setComponent(new ComponentName("com.eg.android.AlipayGphone",
                    "com.alipay.mobile.quinox.LauncherActivity.alias"));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** "pkg:" + label + "-" + packageName ; package names never contain '-'. */
    public static String makePkgAction(String label, String pkg) {
        return "pkg:" + label + "-" + pkg;
    }

    public static String makeShortcutAction(String name, String uri) {
        return "sct:" + name + "-" + uri;
    }

    public static String pkgFromAction(String action) {
        if (action == null || !action.startsWith("pkg:")) {
            return "";
        }
        int idx = action.lastIndexOf('-');
        return idx >= 0 ? action.substring(idx + 1) : "";
    }

    public static String shortcutUriFromAction(String action) {
        if (action == null || !action.startsWith("sct:")) {
            return "";
        }
        int idx = shortcutSeparator(action);
        return idx >= 0 ? action.substring(idx + 1) : "";
    }

    /** Index of the '-' that separates the shortcut name from its intent uri. */
    private static int shortcutSeparator(String action) {
        int idx = action.indexOf("-intent:", 4);
        if (idx > 0) {
            return idx;
        }
        return action.indexOf('-', 4);
    }

    /** Resolves the icon for an app panel slot value: "", special action id, "intent:..." uri or package name. */
    public static Drawable drawableForAppValue(Context context, String value) {
        if (value == null || value.isEmpty()) {
            return context.getResources().getDrawable(R.drawable.ic_noapp, context.getTheme());
        }
        try {
            if (Actions.WEIXIN_SCAN.equals(value)) {
                return context.getResources().getDrawable(R.drawable.ic_wx_scan, context.getTheme());
            }
            if (Actions.ALIPAY_SCAN.equals(value)) {
                return context.getResources().getDrawable(R.drawable.ic_alipay_scan, context.getTheme());
            }
            if (Actions.ALIPAY_QRCODE.equals(value)) {
                return context.getResources().getDrawable(R.drawable.ic_alipay_qrcode, context.getTheme());
            }
            if (value.startsWith("intent:")) {
                Intent intent = Intent.parseUri(value, Intent.URI_INTENT_SCHEME);
                Drawable icon = context.getPackageManager().getActivityIcon(intent);
                if (icon != null) {
                    return icon;
                }
            } else {
                Drawable icon = appIcon(context, value);
                if (icon != null) {
                    return icon;
                }
            }
        } catch (Exception ignored) {
        }
        return context.getResources().getDrawable(R.drawable.ic_noapp, context.getTheme());
    }

    /** Display name for an app panel slot value. */
    public static String nameForAppValue(Context context, String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        if (Actions.WEIXIN_SCAN.equals(value)) {
            return context.getString(R.string.action_wx_scan);
        }
        if (Actions.ALIPAY_SCAN.equals(value)) {
            return context.getString(R.string.action_alipay_scan);
        }
        if (Actions.ALIPAY_QRCODE.equals(value)) {
            return context.getString(R.string.action_alipay_qrcode);
        }
        if (value.startsWith("intent:")) {
            return value;
        }
        return appLabel(context, value);
    }

    /** Display name embedded in pkg:/sct: actions, or null when not such an action. */
    public static String embeddedName(String action) {
        if (action == null) {
            return null;
        }
        if (action.startsWith("pkg:")) {
            int end = action.lastIndexOf('-');
            if (end > 4) {
                return action.substring(4, end);
            }
            return "";
        }
        if (action.startsWith("sct:")) {
            int end = shortcutSeparator(action);
            if (end > 4) {
                return action.substring(4, end);
            }
            return "";
        }
        return null;
    }
}
