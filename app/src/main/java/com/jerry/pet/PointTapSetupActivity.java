package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.regex.Pattern;

/** Private, user-operated one-app allowlist and disclosure. */
public final class PointTapSetupActivity extends Activity {
    private static final String PREF="point_tap_approved_package";
    private static final Pattern BLOCK=Pattern.compile("(?i)bank|wallet|authenticat|password|credential|biometric|packageinstaller|permissioncontroller|dialer|contacts|messag|launcher|vpn|payment|payments|paypal|paytm|phonepe|gpay|revolut|venmo|signal|telegram|whatsapp|\\bpay\\b");
    private TextView selected;
    static Intent launch(Context c){return new Intent(c,PointTapSetupActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    static String allowed(Context c){return c.getSharedPreferences("pet",0).getString(PREF,"");}
    static void allow(Context c,String pkg){c.getSharedPreferences("pet",0).edit().putString(PREF,pkg).apply();}
    static boolean eligible(Context c,String pkg){
        if(pkg==null||pkg.isEmpty()||pkg.equals(c.getPackageName())||pkg.startsWith("com.android.")||pkg.startsWith("com.google.android.")||pkg.equals("android"))return false;
        if(BLOCK.matcher(pkg).find())return false;
        try{
            PackageManager pm=c.getPackageManager();
            ApplicationInfo app=pm.getApplicationInfo(pkg,0);
            return (app.flags & (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0
                &&pm.getLaunchIntentForPackage(pkg)!=null&&!BLOCK.matcher(app.loadLabel(pm)).find();
        }catch(RuntimeException|PackageManager.NameNotFoundException e){return false;}
    }
    static String name(Context c,String pkg){
        try{
            PackageManager pm=c.getPackageManager();
            String label=pm.getApplicationInfo(pkg,0).loadLabel(pm).toString().replaceAll("\\p{C}"," ").trim();
            return label.isEmpty()?pkg:label.substring(0,Math.min(70,label.length()));
        }catch(RuntimeException|PackageManager.NameNotFoundException e){return pkg;}
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(22),dp(23),dp(22),dp(24));
        scroll.addView(panel);setContentView(scroll);
        TextView title=new TextView(this);title.setTextSize(24);title.setText("Optional exact-point taps");panel.addView(title);
        TextView body=new TextView(this);body.setTextSize(16);
        body.setText("Friday can place one tap at coordinates you enter. You must select one eligible app here and approve each marked point before it taps. Android’s Accessibility permission can see screen content; Friday uses only app/window identity, focus and touchable bounds, and does not read text or save a window history. Friday cannot plan actions from screenshots or tap in the background. Don’t enable this for purchases, account changes, or anything sensitive.");
        body.setPadding(0,dp(10),0,dp(20));panel.addView(body);
        selected=new TextView(this);panel.addView(selected);
        Button choose=new Button(this);choose.setText("Choose one app");choose.setOnClickListener(v->pick());panel.addView(choose);
        Button settings=new Button(this);settings.setText("Open Android Accessibility settings");
        settings.setEnabled(Build.VERSION.SDK_INT>=30);
        settings.setOnClickListener(v->{
            new AlertDialog.Builder(this).setTitle("Enable optional tap access?")
                .setMessage("You can leave it off. If you continue, select Friday exact-point taps in Android settings. You can turn it off there anytime.")
                .setPositiveButton("Continue to settings",(d,w)->{
                    try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
                    catch(RuntimeException ex){Toast.makeText(this,"Open Accessibility in Android settings.",Toast.LENGTH_LONG).show();}
                }).setNegativeButton("Cancel",null).show();
        });panel.addView(settings);
        Button clear=new Button(this);clear.setText("Remove selected app");clear.setOnClickListener(v->{allow(this,"");refresh();});panel.addView(clear);
        if(Build.VERSION.SDK_INT<30){TextView older=new TextView(this);older.setText("Exact-point taps require Android 11 or newer.");panel.addView(older);choose.setEnabled(false);}
        refresh();
    }
    @Override protected void onResume(){super.onResume();refresh();}
    private void refresh(){
        if(selected==null)return;String pkg=allowed(this);
        selected.setText(pkg.isEmpty()?"No approved app":"Approved app: "+name(this,pkg)+" ("+pkg+")");
    }
    private void pick(){
        PackageManager pm=getPackageManager();Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        TreeSet<String> appSet=new TreeSet<>();
        for(ResolveInfo r:pm.queryIntentActivities(launcher,0))if(r.activityInfo!=null&&eligible(this,r.activityInfo.packageName))appSet.add(r.activityInfo.packageName);
        if(appSet.isEmpty()){Toast.makeText(this,"No eligible third-party apps found.",Toast.LENGTH_LONG).show();return;}
        ArrayList<String> packages=new ArrayList<>(appSet);
        packages.sort(Comparator.comparing(pkg->name(this,pkg),String.CASE_INSENSITIVE_ORDER));
        CharSequence[] labels=new CharSequence[packages.size()];
        for(int i=0;i<labels.length;i++)labels[i]=name(this,packages.get(i))+" ("+packages.get(i)+")";
        new AlertDialog.Builder(this).setTitle("Allow taps in one app")
            .setItems(labels,(d,which)->{allow(this,packages.get(which));refresh();})
            .setNegativeButton("Cancel",null).show();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
