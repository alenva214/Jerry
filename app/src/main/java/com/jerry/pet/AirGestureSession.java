package com.jerry.pet;

import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Explicit, visible, one-shot session. Never starts while locked or without a proximity sensor. */
final class AirGestureSession implements SensorEventListener {
    static final long TIME_LIMIT_MS=45_000;
    private final Context c;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final BooleanSupplier eligible;
    private final Consumer<String> state;
    private SensorManager manager;
    private Sensor proximity;
    private AirGestureGate gate;
    private Runnable action;
    private long deadline;
    private final Runnable watchdog=new Runnable(){public void run(){
        if(gate==null)return;
        if(!safe()||SystemClock.elapsedRealtime()>=deadline){stop();state.accept("Air gestures off.");}
        else ui.postDelayed(this,250);
    }};
    AirGestureSession(Context c,BooleanSupplier eligible,Consumer<String> state){
        this.c=c;this.eligible=eligible;this.state=state;
    }
    private boolean safe(){
        KeyguardManager lock=c.getSystemService(KeyguardManager.class);
        PowerManager power=c.getSystemService(PowerManager.class);
        return eligible.getAsBoolean()&&lock!=null&&!lock.isKeyguardLocked()&&power!=null&&power.isInteractive();
    }
    boolean arm(AirGestureGate.Pattern pattern,Runnable effect){
        stop();
        if(!safe()){state.accept("Open this panel on your unlocked phone.");return false;}
        manager=c.getSystemService(SensorManager.class);
        proximity=manager==null?null:manager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if(proximity==null||!(proximity.getMaximumRange()>0)){
            stop();state.accept("Android didn’t report a usable proximity sensor.");return false;
        }
        gate=new AirGestureGate(pattern);action=effect;
        deadline=SystemClock.elapsedRealtime()+TIME_LIMIT_MS;
        try{if(!manager.registerListener(this,proximity,SensorManager.SENSOR_DELAY_NORMAL,ui)){
            stop();state.accept("Couldn’t start the proximity sensor.");return false;
        }}catch(RuntimeException invalid){stop();state.accept("Couldn’t start the proximity sensor.");return false;}
        state.accept("Armed for one gesture. Ends after 45 seconds.");
        ui.postDelayed(watchdog,250);return true;
    }
    void stop(){
        ui.removeCallbacks(watchdog);
        if(manager!=null)manager.unregisterListener(this);
        gate=null;action=null;proximity=null;manager=null;deadline=0;
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    @Override public void onSensorChanged(SensorEvent e){
        if(gate==null||e.sensor!=proximity||e.values.length==0)return;
        long now=SystemClock.elapsedRealtime();
        if(!safe()||now>=deadline){stop();state.accept("Air gestures off.");return;}
        float reading=e.values[0];if(!Float.isFinite(reading)||reading<0)return;
        if(!gate.sample(AirGestureGate.near(reading,proximity.getMaximumRange()),now))return;
        Runnable confirmed=action;
        stop(); // Disarm before any effect. One recognition cannot be repeated.
        if(safe()&&confirmed!=null)confirmed.run();else state.accept("Air gestures off.");
    }
    static String media(Context c,boolean next){
        AudioManager audio=c.getSystemService(AudioManager.class);
        if(audio==null)return "Android media controls are unavailable.";
        int key=next?KeyEvent.KEYCODE_MEDIA_NEXT:KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        try{
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
            return next?"Next-track request sent. Air gestures off.":"Play/pause request sent. Air gestures off.";
        }catch(RuntimeException denied){return "Android didn’t accept the media request.";}
    }
}
