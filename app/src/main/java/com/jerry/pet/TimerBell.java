package com.jerry.pet;

import android.app.*;
import android.content.*;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.*;
import org.json.*;

public final class TimerBell extends BroadcastReceiver {
    private static final String CHANNEL="jerry-timers";
    private static SharedPreferences prefs(Context c){return ProfileScope.prefs(c);}
    private static PendingIntent pending(Context c){
        CompanionLook look=ProfileScope.of(c);
        return PendingIntent.getBroadcast(c,look==CompanionLook.JARVIS?53:52,new Intent(c,TimerBell.class)
            .putExtra(ProfileScope.EXTRA,look.value),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static int boot(Context c){
        try{return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
        catch(RuntimeException e){return -1;}
    }
    static List<TimerBook.Entry> read(Context c){
        SharedPreferences p=prefs(c);int thisBoot=boot(c);
        ArrayList<TimerBook.Entry> result=new ArrayList<>();
        String stored=p.getString("timer_book",null);
        if(stored==null){
            long legacy=p.getLong("timer_deadline",0);
            if(legacy>SystemClock.elapsedRealtime()&&legacy-SystemClock.elapsedRealtime()<=86_400_000){
                boolean focus=p.getBoolean("timer_focus",false);
                result.add(new TimerBook.Entry(focus?"Focus":"Timer",legacy,focus,false));
            }
            return result;
        }
        if(thisBoot>=0&&p.getInt("timer_boot",thisBoot)!=thisBoot)return result;
        try{
            JSONArray rows=new JSONArray(stored);
            for(int i=0;i<Math.min(TimerBook.MAX,rows.length());i++){
                JSONObject row=rows.optJSONObject(i);
                if(row!=null&&row.optLong("due")>0&&!TimerBook.key(row.optString("title")).isEmpty())
                    result.add(new TimerBook.Entry(row.optString("title"),row.optLong("due"),row.optBoolean("focus"),row.optBoolean("reminder")));
            }
        }catch(JSONException ignored){}
        return result;
    }
    private static boolean commit(Context c,List<TimerBook.Entry> entries){
        JSONArray rows=new JSONArray();
        try{
            for(TimerBook.Entry e:entries)rows.put(new JSONObject().put("title",e.title).put("due",e.due).put("focus",e.focus).put("reminder",e.reminder));
            return prefs(c).edit().putString("timer_book",rows.toString()).putInt("timer_boot",boot(c))
                .remove("timer_deadline").remove("timer_focus").commit();
        }catch(JSONException e){return false;}
    }
    private static void arm(Context c,List<TimerBook.Entry> entries){
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        long next=TimerBook.next(entries);
        if(next==Long.MAX_VALUE)alarms.cancel(pending(c));
        else alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,next,pending(c));
    }
    static boolean set(Context c,String title,int secs,boolean focus,boolean reminder){
        fireIfDue(c);
        List<TimerBook.Entry> entries=read(c);
        if(secs<=0||secs>86400||entries.size()>=TimerBook.MAX||TimerBook.key(title).isEmpty()||TimerBook.lookup(entries,title)!=null)return false;
        entries.add(new TimerBook.Entry(title,SystemClock.elapsedRealtime()+secs*1000L,focus,reminder));
        if(!commit(c,entries))return false;
        arm(c,entries);return true;
    }
    static boolean cancel(Context c,String title){
        List<TimerBook.Entry> entries=read(c);
        TimerBook.Entry match=TimerBook.lookup(entries,title);
        if(match==null)return false;
        entries.remove(match);
        if(!commit(c,entries))return false;
        arm(c,entries);return true;
    }
    static void fireIfDue(Context c){
        List<TimerBook.Entry> entries=read(c);
        List<TimerBook.Entry> due=TimerBook.due(entries,SystemClock.elapsedRealtime());
        if(!due.isEmpty()){
            entries.removeAll(due);
            if(!commit(c,entries))return;
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            CompanionLook look=ProfileScope.of(c);
            String channel=look.storageName(CHANNEL);
            nm.createNotificationChannel(new NotificationChannel(channel,look.nameForUser()+" timers and reminders",NotificationManager.IMPORTANCE_HIGH));
            for(TimerBook.Entry e:due){
                String title=e.focus?"Focus session complete":e.reminder?look.nameForUser()+" reminder":e.title+" timer finished";
                String message=e.focus?"Take a short break.":e.reminder?e.title:"Time’s up.";
                nm.notify(look.value+":"+e.title+"@"+e.due,52,new Notification.Builder(c,channel).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(title).setContentText(message).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build());
            }
        }
        arm(c,entries);
    }
    @Override public void onReceive(Context c,Intent intent){
        // Pre-upgrade timer broadcasts have no profile and belong to Friday.
        String value=intent==null?null:intent.getStringExtra(ProfileScope.EXTRA);
        fireIfDue(ProfileScope.pin(c,CompanionLook.parse(value)));
    }
}
