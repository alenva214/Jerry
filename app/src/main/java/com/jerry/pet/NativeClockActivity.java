package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.text.format.DateFormat;
import android.widget.Toast;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.Map;

/** A private, reviewed bridge to the phone's system Clock app. */
public final class NativeClockActivity extends Activity {
    private static final String EXTRA="com.jerry.pet.explicit_clock_request";
    private static final String ROUTINE_MINUTES="com.jerry.pet.reviewed_routine_minutes";
    static Intent routineTimer(Context c,int minutes){
        if(minutes<1||minutes>120)throw new IllegalArgumentException("Invalid routine timer");
        return new Intent(c,NativeClockActivity.class).putExtra(ROUTINE_MINUTES,minutes).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    static Intent launch(Context c,String raw){return new Intent(c,NativeClockActivity.class).putExtra(EXTRA,raw).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(getIntent().hasExtra(ROUTINE_MINUTES)){
            int minutes=getIntent().getIntExtra(ROUTINE_MINUTES,0);
            if(state!=null||minutes<1||minutes>120){finish();return;}
            sendToClock(timerRequest(minutes*60));return;
        }
        String text=getIntent().getStringExtra(EXTRA);
        NativeClockCommand cmd=NativeClockCommand.parse(text);
        if(cmd==null||cmd.kind==NativeClockCommand.Kind.PICK){
            TimePickerDialog picker=new TimePickerDialog(this,(view,h,m)->alarm(h,m),7,0,DateFormat.is24HourFormat(this));
            picker.setOnCancelListener(d->finish());picker.show();
        }else if(cmd.kind==NativeClockCommand.Kind.SHOW)sendToClock(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        else if(cmd.kind==NativeClockCommand.Kind.ALARM)alarm(cmd.hour,cmd.minute);
        else if(cmd.kind==NativeClockCommand.Kind.TIMER){
            review("Request a phone timer?",TimerBook.remaining(cmd.seconds*1000L),timerRequest(cmd.seconds));
        }else{
            new AlertDialog.Builder(this).setTitle("Phone Clock")
                .setMessage("Say “Phone alarm at 7:30 am” or “Phone timer for 5 minutes.” Use AM/PM or a 24-hour time with minutes.")
                .setPositiveButton("Close",(d,w)->finish()).setOnCancelListener(d->finish()).show();
        }
    }
    private static Intent timerRequest(int seconds){
        return new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH,seconds)
            .putExtra(AlarmClock.EXTRA_SKIP_UI,false);
    }
    private void alarm(int h,int m){
        Calendar time=Calendar.getInstance();time.set(Calendar.HOUR_OF_DAY,h);time.set(Calendar.MINUTE,m);
        Intent alarm=new Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR,h).putExtra(AlarmClock.EXTRA_MINUTES,m)
            .putExtra(AlarmClock.EXTRA_SKIP_UI,false);
        review("Set a phone alarm?",DateFormat.getTimeFormat(this).format(time.getTime())+" · next occurrence",alarm);
    }
    private void review(String title,String value,Intent request){
        new AlertDialog.Builder(this).setTitle(title)
            .setMessage(value+"\n\n"+(AlarmClock.ACTION_SET_TIMER.equals(request.getAction())?
                "Friday will send this exact duration to Clock. Check the countdown there; if Clock displays a draft, tap Start.":
                "Continuing lets your phone’s Clock set it. Friday won’t set a separate alarm."))
            .setPositiveButton("Continue to Clock",(d,w)->sendToClock(request))
            .setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
    private void sendToClock(Intent request){
        PackageManager packages=getPackageManager();
        Map<String,String> system=new LinkedHashMap<>();
        try{
            for(ResolveInfo found:packages.queryIntentActivities(request,PackageManager.MATCH_DEFAULT_ONLY)){
                if(found.activityInfo==null||found.activityInfo.applicationInfo==null)continue;
                if((found.activityInfo.applicationInfo.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0)continue;
                system.putIfAbsent(found.activityInfo.packageName,String.valueOf(found.loadLabel(packages)));
            }
        }catch(RuntimeException ignored){}
        if(system.isEmpty()){unavailable(request);return;}
        ResolveInfo def=packages.resolveActivity(request,PackageManager.MATCH_DEFAULT_ONLY);
        if(def!=null&&def.activityInfo!=null&&system.containsKey(def.activityInfo.packageName)){
            launchClock(request,def.activityInfo.packageName);return;
        }
        String[] names=system.keySet().toArray(new String[0]);
        if(names.length==1){launchClock(request,names[0]);return;}
        new AlertDialog.Builder(this).setTitle("Choose your phone’s Clock")
            .setItems(system.values().toArray(new String[0]),(d,i)->launchClock(request,names[i]))
            .setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
    private void launchClock(Intent request,String name){
        try{
            startActivity(new Intent(request).setPackage(name));
            if(AlarmClock.ACTION_SET_TIMER.equals(request.getAction()))
                Toast.makeText(this,"Timer requested. Check for a running countdown in Clock.",Toast.LENGTH_LONG).show();
            finish();
        }catch(RuntimeException e){unavailable(request);}
    }
    private void unavailable(Intent request){
        if(AlarmClock.ACTION_SET_TIMER.equals(request.getAction())){
            String length=TimerBook.remaining(request.getIntExtra(AlarmClock.EXTRA_LENGTH,0)*1000L);
            new AlertDialog.Builder(this).setTitle("Clock didn’t receive the timer")
                .setMessage("Open your Clock app, switch to Timer, enter "+length+", then tap Start and check the countdown. Friday hasn’t started a timer.")
                .setPositiveButton("Done",(d,w)->finish()).setOnCancelListener(d->finish()).show();
        }else{
            Toast.makeText(this,"No compatible built-in Clock app was available.",Toast.LENGTH_LONG).show();finish();
        }
    }
}
