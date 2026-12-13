package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ResultReceiver;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

/** A visible bridge lets Android grant the microphone to a user-initiated service. */
public final class WakeJerryActivity extends Activity {
    static final String ACTION_WAKE = "com.jerry.pet.WAKE_NOW";
    static final String EXTRA_REPLY = "com.jerry.pet.WAKE_REPLY";
    static Intent launch(Context context) {
        return new Intent(context, WakeJerryActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> fail("Jerry is taking too long to start. Try again from the app.");
    private boolean requested;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView loading = new TextView(this);
        loading.setText("Getting Jerry ready…");
        loading.setTextColor(0xfffaf5ef);
        loading.setTextSize(17);
        loading.setGravity(Gravity.CENTER);
        loading.setBackgroundColor(0xca191820);
        setContentView(loading);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || requested || isFinishing()) return;
        requested = true;
        if (!Settings.canDrawOverlays(this)
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                || !getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            Toast.makeText(this, "Open Wake Jerry now in the app to finish permissions.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
            return;
        }
        ResultReceiver response = new ResultReceiver(ui) {
            @Override protected void onReceiveResult(int resultCode, Bundle data) {
                if (isFinishing() || isDestroyed()) return;
                if (resultCode == RESULT_OK) finish();
                else fail(data == null ? "Jerry couldn’t start listening." : data.getString("message", "Jerry couldn’t start listening."));
            }
        };
        try {
            startForegroundService(new Intent(this, PetService.class)
                    .setAction(ACTION_WAKE).putExtra(EXTRA_REPLY, response));
            ui.postDelayed(timeout, 30_000);
        } catch (RuntimeException e) {
            fail("Android couldn’t start the microphone. Try Wake Jerry now in the app.");
        }
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override protected void onDestroy() {
        ui.removeCallbacks(timeout);
        super.onDestroy();
    }
}
