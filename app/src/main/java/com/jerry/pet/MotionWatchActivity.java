package com.jerry.pet;

import android.app.*;
import android.content.*;
import android.hardware.*;
import android.media.*;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;

/** Visible, user-started motion alert. No camera, location, microphone, or message access. */
public final class MotionWatchActivity extends Activity implements SensorEventListener {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable limit=()->stop("Motion watch expired.");
    private SensorManager sensors;
    private android.hardware.Sensor sensor;
    private TextView state;
    private ToneGenerator tone;
    private long armed,previous;
    private float x,y,z;
    private int hits;
    private boolean active,foreground;
    static Intent launch(Context c){return new Intent(c,MotionWatchActivity.class);}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setPadding(24,24,24,24);setContentView(col);
        TextView title=new TextView(this);title.setTextSize(24);title.setText("Motion watch");col.addView(title);
        state=new TextView(this);state.setText("Set the phone down and arm it. A local 45-second watch sounds one short alert if the phone moves. Keep this screen visible.");col.addView(state);
        Button start=new Button(this);start.setText("Arm for 45 seconds");start.setAllCaps(false);start.setOnClickListener(v->arm());col.addView(start);
        Button stop=new Button(this);stop.setText("Disarm");stop.setAllCaps(false);stop.setOnClickListener(v->stop("Motion watch off."));col.addView(stop);
    }
    @Override protected void onResume(){super.onResume();foreground=true;}
    @Override protected void onPause(){foreground=false;stop("Motion watch off.");super.onPause();}
    private boolean unlocked(){
        KeyguardManager k=getSystemService(KeyguardManager.class);
        return k!=null&&!k.isKeyguardLocked();
    }
    private void arm(){
        stop(null);if(!foreground||!unlocked()){state.setText("Unlock this phone first.");return;}
        sensors=getSystemService(SensorManager.class);
        sensor=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        boolean registered=false;
        try{registered=sensor!=null&&sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_UI);}
        catch(RuntimeException ignored){}
        if(!registered){stop("No usable accelerometer.");return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        active=true;armed=SystemClock.elapsedRealtime();previous=0;hits=0;state.setText("Armed. Hold still for the first second.");
        ui.postDelayed(limit,45_000);
    }
    private void stop(String message){
        active=false;ui.removeCallbacks(limit);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(sensors!=null)sensors.unregisterListener(this);
        sensors=null;sensor=null;
        if(tone!=null){tone.release();tone=null;}
        if(message!=null&&state!=null)state.setText(message);
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){}
    @Override public void onSensorChanged(SensorEvent e){
        if(!active||e.sensor!=sensor||e.values.length<3)return;
        if(!foreground||!unlocked()){stop("Motion watch off.");return;}
        long now=SystemClock.elapsedRealtime();
        float a=e.values[0],b=e.values[1],c=e.values[2];
        if(!Float.isFinite(a)||!Float.isFinite(b)||!Float.isFinite(c))return;
        float d=(float)Math.sqrt((a-x)*(a-x)+(b-y)*(b-y)+(c-z)*(c-z));
        x=a;y=b;z=c;
        if(previous==0||now-previous>300||now-armed<1050){previous=now;hits=0;return;}
        previous=now;
        hits=d>2.6?hits+1:0;
        if(hits>=2){
            stop("Motion detected. Watch disarmed. No recording was made.");
            try{tone=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,45);tone.startTone(ToneGenerator.TONE_PROP_BEEP2,420);
                ui.postDelayed(()->{if(tone!=null){tone.release();tone=null;}},550);}
            catch(RuntimeException ignored){}
        }
    }
}
