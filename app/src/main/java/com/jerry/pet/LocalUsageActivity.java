package com.jerry.pet;

import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.*;
import java.util.*;

/** Foreground-only manual read. Only launchable app labels and approximate minutes are rendered. */
public final class LocalUsageActivity extends Activity {
    private TextView status,output;
    private Button refresh;
    private boolean busy;
    static Intent launch(Context c){return new Intent(c,LocalUsageActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setPadding(24,24,24,24);
        status=new TextView(this);status.setText("Optional Android Usage Access. Tap Show app time for a local snapshot of the past 24 hours. No monitoring or sharing.");col.addView(status);
        Button access=new Button(this);access.setText("Open Android Usage Access settings");
        access.setOnClickListener(v->{
            try{startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
            catch(RuntimeException e){status.setText("This device does not expose Usage Access settings.");}
        });col.addView(access);
        refresh=new Button(this);refresh.setText("Show app time");refresh.setOnClickListener(v->refresh());col.addView(refresh);
        ScrollView scroll=new ScrollView(this);output=new TextView(this);scroll.addView(output);
        col.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(col);
    }
    private boolean allowed(){
        try {
            AppOpsManager manager=getSystemService(AppOpsManager.class);
            return manager!=null&&manager.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),getPackageName())==AppOpsManager.MODE_ALLOWED;
        }catch(RuntimeException e){return false;}
    }
    private void refresh(){
        if(busy)return;
        output.setText("");
        if(!allowed()){status.setText("Allow Usage Access for this app in Android settings first.");return;}
        busy=true;refresh.setEnabled(false);
        new Thread(()->{
            String snapshot=snapshot();
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                busy=false;refresh.setEnabled(true);
                boolean grant=allowed();
                status.setText(grant?"Approximate foreground time · past 24 hours":"Usage Access is off.");
                output.setText(!grant?"":snapshot);
            });
        },"Manual app time snapshot").start();
    }
    private String snapshot(){
        try{
            if(!allowed())return "";
            UsageStatsManager stats=getSystemService(UsageStatsManager.class);
            if(stats==null)return "Android usage statistics aren’t available.";
            long end=System.currentTimeMillis();
            Map<String,UsageStats> measured=stats.queryAndAggregateUsageStats(end-86_400_000L,end);
            if(measured==null)return "No data reported by Android.";
            List<UsageStats> rows=new ArrayList<>(measured.values());
            rows.sort((a,b)->Long.compare(b.getTotalTimeInForeground(),a.getTotalTimeInForeground()));
            List<String> lines=new ArrayList<>();
            PackageManager pm=getPackageManager();
            for(UsageStats stat:rows){
                if(lines.size()==12)break;
                long minutes=stat.getTotalTimeInForeground()/60_000L;
                String pkg=stat.getPackageName();
                if(minutes<1||minutes>1440||pkg==null||pm.getLaunchIntentForPackage(pkg)==null)continue;
                try{
                    String label=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString()
                        .replaceAll("[\\p{Cc}\\p{Cf}]"," ").trim();
                    if(label.length()>48)label=label.substring(0,48);
                    if(!label.isEmpty()&&!label.equals(pkg))lines.add(label+" · "+minutes+" min");
                }catch(PackageManager.NameNotFoundException ignored){}
            }
            return lines.isEmpty()?"No visible launchable apps have at least one minute reported.":String.join("\n",lines);
        }catch(RuntimeException e){return "Unable to read Android’s usage overview.";}
    }
}
