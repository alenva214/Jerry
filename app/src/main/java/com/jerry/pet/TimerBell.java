package com.jerry.pet;

import android.app.*;
import android.content.*;
import android.os.SystemClock;

public final class TimerBell extends BroadcastReceiver {
    private static final String CHANNEL="jerry-timers";
    private static PendingIntent pending(Context c){
        return PendingIntent.getBroadcast(c,52,new Intent(c,TimerBell.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void set(Context c,int secs,boolean focus){
        long target=SystemClock.elapsedRealtime()+secs*1000L;
        c.getSharedPreferences("pet",0).edit().putLong("timer_deadline",target).putBoolean("timer_focus",focus).apply();
        c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,target,pending(c));
    }
    static boolean active(Context c){return c.getSharedPreferences("pet",0).getLong("timer_deadline",0)>0;}
    static boolean cancel(Context c){
        boolean existed=active(c);
        c.getSystemService(AlarmManager.class).cancel(pending(c));
        c.getSharedPreferences("pet",0).edit().remove("timer_deadline").remove("timer_focus").apply();
        return existed;
    }
    static void fireIfDue(Context c){
        long target=c.getSharedPreferences("pet",0).getLong("timer_deadline",0);
        if(target==0||target>SystemClock.elapsedRealtime())return;
        boolean focus=c.getSharedPreferences("pet",0).getBoolean("timer_focus",false);
        cancel(c);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Jerry timers",NotificationManager.IMPORTANCE_HIGH));
        nm.notify(52,new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(focus?"Focus session complete":"Jerry’s timer is done").setContentText(focus?"Take a short break.":"Time’s up.").setAutoCancel(true).build());
    }
    @Override public void onReceive(Context c,Intent intent){fireIfDue(c);}
}
