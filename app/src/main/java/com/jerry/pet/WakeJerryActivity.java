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
    static final String EXTRA_LISTEN="com.jerry.pet.LISTEN_NOW";
    static final String EXTRA_SESSION="com.jerry.pet.MIC_REQUEST";
    static final String EXTRA_LOOK = "com.jerry.pet.WAKE_LOOK";
    static final String EXTRA_REPLY = "com.jerry.pet.WAKE_REPLY";
    static Intent launch(Context context) {
        return new Intent(context, WakeJerryActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> fail("Friday is taking too long to start. Try again from the app.");
    private boolean requested, askingPermission;
    private boolean wantsMic(){return getIntent().getBooleanExtra(EXTRA_LISTEN,false);}

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if(wantsMic()){
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            setContentView(new android.view.View(this));return;
        }
        TextView loading = new TextView(this);
        CompanionLook look=WakeMode.overrideLook(getIntent().getStringExtra(EXTRA_LOOK));
        loading.setText(look==CompanionLook.JARVIS?"Here comes Jarvis…":"Here comes Friday…");
        loading.setTextColor(0xfffaf5ef);
        loading.setTextSize(17);
        loading.setGravity(Gravity.CENTER);
        loading.setBackgroundColor(0xca191820);
        setContentView(loading);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || requested || askingPermission || isFinishing()) return;
        if(wantsMic()&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            if(PetService.active!=null)PetService.active.cancelPendingMic(getIntent().getIntExtra(EXTRA_SESSION,0));
            askingPermission=true;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},71);
            return;
        }
        requested = true;
        if (!Settings.canDrawOverlays(this)
                || !getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            Toast.makeText(this, "Open Wake Friday now in the app to finish permissions.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
            return;
        }
        ResultReceiver response = new ResultReceiver(ui) {
            @Override protected void onReceiveResult(int resultCode, Bundle data) {
                if (isFinishing() || isDestroyed()) return;
                if (resultCode == RESULT_OK) finish();
                else fail(data == null ? "Friday couldn’t start listening." : data.getString("message", "Friday couldn’t start listening."));
            }
        };
        try {
            if(wantsMic()){
                PetService overlay=PetService.active;
                if(overlay==null){fail("Wake Friday first, then double-tap him.");return;}
                overlay.beginListening(this,response,getIntent().getIntExtra(EXTRA_SESSION,0));
            }else{
                startForegroundService(new Intent(this, PetService.class)
                    .setAction(ACTION_WAKE).putExtra(EXTRA_REPLY, response)
                    .putExtra(EXTRA_LOOK,getIntent().getStringExtra(EXTRA_LOOK)));
            }
            ui.postDelayed(timeout, 30_000);
        } catch (RuntimeException e) {
            fail("Android couldn’t start the microphone. Try Wake Friday now in the app.");
        }
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=71)return;
        askingPermission=false;
        if(results.length==0||results[0]!=PackageManager.PERMISSION_GRANTED)fail("Microphone permission is needed only for voice commands.");
        else {Toast.makeText(this,"Microphone ready. Hold or double-tap Friday again.",Toast.LENGTH_LONG).show();finish();}
    }

    private void fail(String message) {
        if(wantsMic()&&PetService.active!=null)PetService.active.cancelPendingMic(getIntent().getIntExtra(EXTRA_SESSION,0));
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    @Override protected void onDestroy() {
        ui.removeCallbacks(timeout);
        super.onDestroy();
    }
}
