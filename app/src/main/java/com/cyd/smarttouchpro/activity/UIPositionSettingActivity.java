package com.cyd.smarttouchpro.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.cyd.smarttouchpro.Events;
import com.cyd.smarttouchpro.Prefs;
import com.cyd.smarttouchpro.R;
import com.cyd.smarttouchpro.ResUtils;

public class UIPositionSettingActivity extends BaseActivity implements View.OnClickListener, SeekBar.OnSeekBarChangeListener {

    private static final int REQ_PICK_IMAGE = 169;

    private SharedPreferences prefs;
    private ImageView currentStyle;
    private LinearLayout longpressVibrateRow;
    private ImageView longpressVibrateDivider;
    private SeekBar skbarSize;
    private SeekBar skbarAlpha;
    private SeekBar skbarAlphaIdle;
    private SeekBar skbarVibrate;
    private CheckBox sizeDefault;
    private CheckBox alphaDefault;
    private CheckBox roundPic;
    private Switch hapticFeedback;
    private Switch longpressVibrate;
    private Switch autoHide;
    private Switch manualHide;
    private Switch antiScreenBurn;
    private Switch tempMove;
    private Switch coverByInput;
    private Switch idleAlpha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = Prefs.get(this);
        setContentView(R.layout.activity_uiposition_setting);
        setupActionBar();

        currentStyle = findViewById(R.id.iv_current_style);
        currentStyle.setImageDrawable(ResUtils.loadBallIcon(this, prefs));
        longpressVibrateRow = findViewById(R.id.ll_longpress_vibrate);
        longpressVibrateDivider = findViewById(R.id.iv_divider_longpress_vibrate);

        int[] styleIds = {R.id.iv_style0, R.id.iv_style1, R.id.iv_style2, R.id.iv_style3};
        for (int id : styleIds) {
            findViewById(id).setOnClickListener(this);
        }
        findViewById(R.id.ll_customize).setOnClickListener(this);
        findViewById(R.id.ll_app_hide).setOnClickListener(this);

        skbarVibrate = findViewById(R.id.skbar_vibrate);
        skbarSize = findViewById(R.id.skbar_size);
        skbarAlpha = findViewById(R.id.skbar_alpha);
        skbarAlphaIdle = findViewById(R.id.skbar_alpha_idle);
        sizeDefault = findViewById(R.id.size_default);
        alphaDefault = findViewById(R.id.alpha_default);
        roundPic = findViewById(R.id.cb_round_pic);

        hapticFeedback = findViewById(R.id.haptic_feedback);
        longpressVibrate = findViewById(R.id.longpress_vibrate);
        autoHide = findViewById(R.id.auto_hide);
        manualHide = findViewById(R.id.manual_hide);
        antiScreenBurn = findViewById(R.id.anti_screen_burn);
        tempMove = findViewById(R.id.temp_move);
        coverByInput = findViewById(R.id.cover_by_inputmethod);
        idleAlpha = findViewById(R.id.idle_alpha);

        skbarVibrate.setProgress(prefs.getInt(Prefs.KEY_VIBRATE_LENGTH, 30));
        skbarSize.setProgress(prefs.getInt(Prefs.KEY_BUTTON_SIZE, 25));
        skbarAlpha.setProgress(prefs.getInt(Prefs.KEY_BUTTON_ALPHA, 255));
        skbarAlphaIdle.setProgress(prefs.getInt(Prefs.KEY_BUTTON_ALPHA_IDLE, 128));

        sizeDefault.setChecked(prefs.getBoolean(Prefs.KEY_DEFAULT_SIZE, true));
        alphaDefault.setChecked(prefs.getBoolean(Prefs.KEY_DEFAULT_ALPHA, true));
        roundPic.setChecked(prefs.getBoolean(Prefs.KEY_ROUND_PIC, true));

        hapticFeedback.setChecked(prefs.getBoolean(Prefs.KEY_VIBRATE, false));
        longpressVibrate.setChecked(prefs.getBoolean(Prefs.KEY_LONGPRESS_VIBRATE, false));
        autoHide.setChecked(prefs.getBoolean(Prefs.KEY_AUTO_HIDE, false));
        manualHide.setChecked(prefs.getBoolean(Prefs.KEY_MANUAL_HIDE, true));
        antiScreenBurn.setChecked(prefs.getBoolean(Prefs.KEY_ANTI_BURN, false));
        tempMove.setChecked(prefs.getBoolean(Prefs.KEY_TEMP_MOVE, false));
        coverByInput.setChecked(prefs.getBoolean(Prefs.KEY_COVER_BY_INPUT, false));
        idleAlpha.setChecked(prefs.getBoolean(Prefs.KEY_IDLE_ALPHA, false));

        applyEnabledStates();

        sizeDefault.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(Prefs.KEY_DEFAULT_SIZE, isChecked).apply();
                skbarSize.setEnabled(!isChecked);
                if (isChecked) {
                    skbarSize.setProgress(25);
                    saveInt(Prefs.KEY_BUTTON_SIZE, 25);
                    broadcastSizeAlpha(Prefs.KEY_BUTTON_SIZE, 25);
                }
            }
        });
        alphaDefault.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(Prefs.KEY_DEFAULT_ALPHA, isChecked).apply();
                skbarAlpha.setEnabled(!isChecked);
                if (isChecked) {
                    skbarAlpha.setProgress(255);
                    saveInt(Prefs.KEY_BUTTON_ALPHA, 255);
                    broadcastSizeAlpha(Prefs.KEY_BUTTON_ALPHA, 255);
                }
            }
        });
        roundPic.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(Prefs.KEY_ROUND_PIC, isChecked).apply();
            }
        });

        hapticFeedback.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_VIBRATE, isChecked).apply();
            broadcastUi(Prefs.KEY_VIBRATE, isChecked);
            applyEnabledStates();
        });
        longpressVibrate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_LONGPRESS_VIBRATE, isChecked).apply();
            broadcastUi(Prefs.KEY_LONGPRESS_VIBRATE, isChecked);
        });
        autoHide.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_AUTO_HIDE, isChecked).apply();
            broadcastUi(Prefs.KEY_AUTO_HIDE, isChecked);
        });
        manualHide.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_MANUAL_HIDE, isChecked).apply();
            broadcastUi(Prefs.KEY_MANUAL_HIDE, isChecked);
        });
        antiScreenBurn.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_ANTI_BURN, isChecked).apply();
            broadcastUi(Prefs.KEY_ANTI_BURN, isChecked);
        });
        tempMove.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_TEMP_MOVE, isChecked).apply();
            broadcastUi(Prefs.KEY_TEMP_MOVE, isChecked);
        });
        coverByInput.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_COVER_BY_INPUT, isChecked).apply();
            broadcastUi(Prefs.KEY_COVER_BY_INPUT, isChecked);
        });
        idleAlpha.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(Prefs.KEY_IDLE_ALPHA, isChecked).apply();
            broadcastUi(Prefs.KEY_IDLE_ALPHA, isChecked);
            applyEnabledStates();
        });

        findViewById(R.id.tip_idle_alpha).setOnClickListener(this);
        findViewById(R.id.tip_auto_hide).setOnClickListener(this);
        findViewById(R.id.tip_manual_hide).setOnClickListener(this);
        findViewById(R.id.tip_anti_screen_burn).setOnClickListener(this);
        findViewById(R.id.tip_temp_move).setOnClickListener(this);
        findViewById(R.id.tip_cover_by_input).setOnClickListener(this);

        skbarVibrate.setOnSeekBarChangeListener(this);
        skbarSize.setOnSeekBarChangeListener(this);
        skbarAlpha.setOnSeekBarChangeListener(this);
        skbarAlphaIdle.setOnSeekBarChangeListener(this);
    }

    private void applyEnabledStates() {
        skbarSize.setEnabled(!sizeDefault.isChecked());
        skbarAlpha.setEnabled(!alphaDefault.isChecked());
        skbarAlphaIdle.setEnabled(idleAlpha.isChecked());
        skbarVibrate.setEnabled(hapticFeedback.isChecked());
        int visibility = hapticFeedback.isChecked() ? View.GONE : View.VISIBLE;
        longpressVibrateRow.setVisibility(visibility);
        longpressVibrateDivider.setVisibility(visibility);
    }

    private void saveInt(String key, int value) {
        prefs.edit().putInt(key, value).apply();
    }

    private void broadcastSizeAlpha(String key, int value) {
        Intent intent = new Intent(Events.SIZE_ALPHA_CHANGED);
        intent.setPackage(getPackageName());
        intent.putExtra("key_changed", key);
        intent.putExtra("key_new_value", value);
        sendBroadcast(intent);
    }

    private void broadcastUi(String key, boolean value) {
        Intent intent = new Intent(Events.UI_SETTING_CHANGED);
        intent.setPackage(getPackageName());
        intent.putExtra("key_changed", key);
        intent.putExtra("key_new_value", value);
        sendBroadcast(intent);
    }

    private void broadcastIconUpdate() {
        Intent intent = new Intent(Events.UPDATE_ICON);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private void selectDefaultStyle(int index) {
        String name = "icon" + index;
        currentStyle.setImageResource(ResUtils.defaultIconRes(name));
        prefs.edit().putString(Prefs.KEY_CUR_DEF_ICON, name)
                .putBoolean(Prefs.KEY_CUSTOM_ICON_USED, false).apply();
        broadcastIconUpdate();
    }

    private void showTip(int titleRes, int messageRes) {
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setMessage(messageRes)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.ll_app_hide) {
            startActivity(new Intent(this, AppHideActivity.class));
        } else if (id == R.id.ll_customize) {
            try {
                Intent intent = new Intent(Intent.ACTION_PICK);
                intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
                startActivityForResult(intent, REQ_PICK_IMAGE);
            } catch (Exception e) {
                Toast.makeText(this, e.toString(), Toast.LENGTH_SHORT).show();
            }
        } else if (id == R.id.iv_style0) {
            selectDefaultStyle(0);
        } else if (id == R.id.iv_style1) {
            selectDefaultStyle(1);
        } else if (id == R.id.iv_style2) {
            selectDefaultStyle(2);
        } else if (id == R.id.iv_style3) {
            selectDefaultStyle(3);
        } else if (id == R.id.tip_idle_alpha) {
            showTip(R.string.button_alpha_idle, R.string.idle_alpha_tip);
        } else if (id == R.id.tip_auto_hide) {
            showTip(R.string.landscape_hide, R.string.auto_hide_tip);
        } else if (id == R.id.tip_manual_hide) {
            showTip(R.string.manual_hide, R.string.manual_hide_tip);
        } else if (id == R.id.tip_anti_screen_burn) {
            showTip(R.string.anti_screen_burn, R.string.anti_screen_burn_tip);
        } else if (id == R.id.tip_temp_move) {
            showTip(R.string.temp_move, R.string.temp_move_tip);
        } else if (id == R.id.tip_cover_by_input) {
            showTip(R.string.input_hide, R.string.cover_by_input_tip);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            boolean ok = ResUtils.saveCustomIcon(this, uri, roundPic.isChecked());
            if (ok) {
                currentStyle.setImageDrawable(ResUtils.loadCustomIcon(this));
                prefs.edit().putBoolean(Prefs.KEY_CUSTOM_ICON_USED, true).apply();
                broadcastIconUpdate();
            } else {
                Toast.makeText(this, R.string.image_processing, Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        int id = seekBar.getId();
        String key;
        if (id == R.id.skbar_size) {
            key = Prefs.KEY_BUTTON_SIZE;
        } else if (id == R.id.skbar_alpha) {
            key = Prefs.KEY_BUTTON_ALPHA;
        } else if (id == R.id.skbar_alpha_idle) {
            key = Prefs.KEY_BUTTON_ALPHA_IDLE;
        } else if (id == R.id.skbar_vibrate) {
            key = Prefs.KEY_VIBRATE_LENGTH;
        } else {
            return;
        }
        saveInt(key, progress);
        broadcastSizeAlpha(key, progress);
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        if (seekBar == skbarVibrate) {
            Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                try {
                    vibrator.vibrate(VibrationEffect.createOneShot(Math.max(1, skbarVibrate.getProgress()), VibrationEffect.DEFAULT_AMPLITUDE));
                } catch (Exception ignored) {
                }
            }
        }
    }
}
