package com.jerry.pet;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.StatFs;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One on-demand Android snapshot. No listeners, history, identifiers, or remote calls. */
final class PhoneStatus {
    static String read(Context c){
        List<String> rows=new ArrayList<>();
        rows.add(Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE);
        try{
            ActivityManager manager=c.getSystemService(ActivityManager.class);
            if(manager!=null){
                ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();manager.getMemoryInfo(m);
                if(m.totalMem>0)rows.add(String.format(Locale.ROOT,"Memory: %.1f of %.1f GiB available%s",gib(m.availMem),gib(m.totalMem),m.lowMemory?" (low memory)":""));
            }
        }catch(RuntimeException ignored){}
        try{
            StatFs fs=new StatFs(c.getFilesDir().getAbsolutePath());
            rows.add(String.format(Locale.ROOT,"Internal storage: %.1f of %.1f GiB available",gib(fs.getAvailableBytes()),gib(fs.getTotalBytes())));
        }catch(RuntimeException ignored){}
        try{
            Intent battery=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(battery!=null){
                int level=battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1), scale=battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
                int state=battery.getIntExtra(BatteryManager.EXTRA_STATUS,-1);
                int temp=battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
                int volts=battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);
                if(level>=0&&scale>0&&level<=scale)rows.add("Battery: "+Math.round(100f*level/scale)+"%"+(state==BatteryManager.BATTERY_STATUS_CHARGING?" · charging":state==BatteryManager.BATTERY_STATUS_FULL?" · full":""));
                if(temp>=-400&&temp<=1200)rows.add(String.format(Locale.ROOT,"Battery temperature: %.1f °C",temp/10f));
                if(volts>=1000&&volts<=25000)rows.add(String.format(Locale.ROOT,"Battery voltage: %.2f V",volts/1000f));
            }
        }catch(RuntimeException ignored){}
        try{
            PowerManager power=c.getSystemService(PowerManager.class);
            if(power!=null&&Build.VERSION.SDK_INT>=29){String state=thermal(power.getCurrentThermalStatus());if(state!=null)rows.add("System thermal state: "+state);}
        }catch(RuntimeException ignored){}
        if(rows.size()==1)rows.add("Android didn’t report any live diagnostics.");
        return String.join("\n",rows);
    }
    private static double gib(long value){return value/1073741824d;}
    private static String thermal(int status){
        switch(status){case 0:return "normal";case 1:return "light";case 2:return "moderate";case 3:return "severe";
            case 4:return "critical";case 5:return "emergency";case 6:return "shutdown";default:return null;}
    }
    private PhoneStatus(){}
}
