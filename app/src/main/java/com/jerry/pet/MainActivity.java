package com.jerry.pet;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.provider.Settings;import android.widget.*;import android.view.*;import android.graphics.*;import android.graphics.drawable.*;
import com.jerry.pet.JerryMotion.Pose;
public class MainActivity extends androidx.appcompat.app.AppCompatActivity {
 final int ink=0xff151419, surface=0xff24232b, gold=0xffffc47d, white=0xfffaf5ef, muted=0xffb8b1bc; LinearLayout root; TextView status; boolean pendingManual;
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(20),dp(20),dp(20));l.setBackground(bg(surface,24));root.addView(l,new LinearLayout.LayoutParams(-1,-2));space(root,14);return l;}
 void action(LinearLayout l,String name,boolean primary,Runnable run){com.google.android.material.button.MaterialButton b=new com.google.android.material.button.MaterialButton(this);b.setText(name);b.setAllCaps(false);b.setTextSize(15);b.setCornerRadius(dp(18));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?gold:0xff34323d));b.setTextColor(primary?ink:white);b.setOnClickListener(v->run.run());l.addView(b,new LinearLayout.LayoutParams(-1,dp(54)));}
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(ink);getWindow().setNavigationBarColor(ink);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(ink);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(22),dp(22),dp(28));scroll.addView(root);setContentView(scroll);
 root.addView(label("J E R R Y   /   C O M P A N I O N",11,gold,true));space(root,12);root.addView(label("Your little\nsidekick.",36,white,true));space(root,8);root.addView(label("A voice-only companion. Hidden until you tap or call.",15,muted,false));space(root,24);
 LinearLayout hero=card();hero.addView(label("●  OFFLINE VOICE",12,gold,true));space(hero,12);hero.addView(new Portrait(),new LinearLayout.LayoutParams(-1,dp(180)));status=label("",14,muted,false);hero.addView(status);space(hero,12);
 action(hero,"Wake Jerry now",true,()->startMode(true));
 action(hero,"Add Wake Jerry tile",false,this::addWakeTile);
 action(hero,"Arm Hey Jerry (optional)",false,this::arm);
 action(hero,"Pause listening",false,()->{stopService(new Intent(this,PetService.class));status.setText("Paused");});
 LinearLayout setup=card();
 setup.addView(label("Voice settings",22,white,true));space(setup,8);
 setup.addView(label("Tap to listen only while Jerry is out, or arm the optional wake word. No voice is uploaded.",13,muted,false));space(setup,12);
 action(setup,"Floating display permission",false,this::overlay);
 com.google.android.material.materialswitch.MaterialSwitch shortWake=new com.google.android.material.materialswitch.MaterialSwitch(this);
 shortWake.setText("Also wake on ‘Jerry’");shortWake.setTextColor(white);
 shortWake.setChecked(getSharedPreferences("pet",0).getBoolean("short_wake",false));
 setup.addView(shortWake);
 shortWake.setOnCheckedChangeListener((button,checked)->{
  getSharedPreferences("pet",0).edit().putBoolean("short_wake",checked).apply();
  Toast.makeText(this,"Pause and re-arm to apply.",Toast.LENGTH_SHORT).show();
 });
 action(setup,"Import optional offline model (.task)",false,()->{
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i,91);
 });
 action(setup,"Android voice settings",false,()->{
  try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(ActivityNotFoundException e){
   Toast.makeText(this,"Open Android Settings and search Text-to-speech.",Toast.LENGTH_LONG).show();}
 });
  addExpressionGallery();
 LinearLayout size=card();size.addView(label("Companion size",20,white,true));space(size,10);com.google.android.material.slider.Slider s=new com.google.android.material.slider.Slider(this);s.setValueFrom(0);s.setValueTo(100);s.setValue(getSharedPreferences("pet",0).getInt("size",45));s.setThumbTintList(android.content.res.ColorStateList.valueOf(gold));s.setTrackActiveTintList(android.content.res.ColorStateList.valueOf(gold));size.addView(s);s.addOnChangeListener((slider,value,user)->getSharedPreferences("pet",0).edit().putInt("size",(int)value).apply());
 root.addView(label("After waking Jerry, try: ‘Set a timer for five minutes’",12,muted,false));}
 final Handler settingsUi=new Handler(Looper.getMainLooper());
 final Runnable updateStatus=new Runnable(){
  public void run(){if(status!=null)status.setText(PetService.status);settingsUi.postDelayed(this,700);}
 };
 @Override protected void onResume(){super.onResume();settingsUi.removeCallbacks(updateStatus);settingsUi.post(updateStatus);}
 @Override protected void onPause(){settingsUi.removeCallbacks(updateStatus);super.onPause();}
 void addWakeTile(){
  if(Build.VERSION.SDK_INT>=33){
   try{
    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,WakeJerryTile.class),
      "Wake Jerry",Icon.createWithResource(this,R.drawable.ic_wake_jerry),getMainExecutor(),result->{
       if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
        Toast.makeText(this,"Wake Jerry is already in Quick Settings.",Toast.LENGTH_SHORT).show();
       else if(result!=StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)
        showTileHint();
      });
    return;
   }catch(RuntimeException ignored){}
  }
  showTileHint();
 }
 void showTileHint(){
  Toast.makeText(this,"Swipe down, tap Edit, and drag Wake Jerry into Quick Settings.",Toast.LENGTH_LONG).show();
 }
 void arm(){startMode(false);}
 void startMode(boolean manual){
  pendingManual=manual;
  if(!Settings.canDrawOverlays(this)){overlay();return;}
  if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},23);return;
  }
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},22);return;
  }
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
   Toast.makeText(this,"Turn on Jerry notifications to see the pause control.",Toast.LENGTH_LONG).show();return;
  }
  try{
   if(manual)startActivity(WakeJerryActivity.launch(this));
   else startForegroundService(new Intent(this,PetService.class));
  }catch(RuntimeException e){Toast.makeText(this,"Couldn’t start listening.",Toast.LENGTH_LONG).show();}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if((request==22||request==23)&&results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED){
   getWindow().getDecorView().postDelayed(()->startMode(pendingManual),200);
  }
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=91||result!=RESULT_OK||data==null||data.getData()==null)return;
  android.net.Uri uri=data.getData();
  Toast.makeText(this,"Importing model…",Toast.LENGTH_SHORT).show();
  new Thread(()->{
   java.io.File tmp=new java.io.File(getFilesDir(),"jerry.tmp");
   try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.OutputStream out=new java.io.FileOutputStream(tmp)){
    if(in==null)throw new java.io.IOException();
    byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
    if(tmp.length()==0||!tmp.renameTo(new java.io.File(getFilesDir(),"jerry.task")))throw new java.io.IOException();
    runOnUiThread(()->Toast.makeText(this,"Offline model imported.",Toast.LENGTH_SHORT).show());
   }catch(Exception e){tmp.delete();runOnUiThread(()->Toast.makeText(this,"Couldn’t import model.",Toast.LENGTH_LONG).show());}
  },"Jerry model import").start();
 }
 void overlay(){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
  void addExpressionGallery(){
  LinearLayout gallery=card();
  gallery.addView(label("Expression studio",21,white,true));
  gallery.addView(label("Try a pose. No model or microphone needed.",13,muted,false));
  space(gallery,10);
  Portrait stage=new Portrait();
  stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff342532,0xff1e262d}));
  ((GradientDrawable)stage.getBackground()).setCornerRadius(dp(18));
  gallery.addView(stage,new LinearLayout.LayoutParams(-1,dp(205)));
  TextView poseLabel=label("Idle",13,gold,true);poseLabel.setGravity(Gravity.CENTER);
  gallery.addView(poseLabel,new LinearLayout.LayoutParams(-1,dp(32)));
  HorizontalScrollView scroll=new HorizontalScrollView(this);
  scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout actions=new LinearLayout(this);scroll.addView(actions);gallery.addView(scroll);
  java.util.ArrayList<TextView> choices=new java.util.ArrayList<>();
  for(Pose pose:Pose.values()){
   TextView chip=label(pose.label,13,white,true);
   chip.setGravity(Gravity.CENTER);chip.setPadding(dp(13),0,dp(13),0);
   chip.setFocusable(true);chip.setSelected(pose==Pose.IDLE);
   chip.setBackground(bg(pose==Pose.IDLE?0xff704f57:0xff34323d,15));
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(46));
   params.rightMargin=dp(8);actions.addView(chip,params);choices.add(chip);
   chip.setOnClickListener(v->{
    for(TextView choice:choices){boolean selected=choice==chip;choice.setSelected(selected);
     choice.setBackground(bg(selected?0xff704f57:0xff34323d,15));}
    poseLabel.setText(pose.label);stage.select(pose);
   });
  }
 }
 class Portrait extends View {
  JerryArt art=new JerryArt();
  Pose pose=Pose.IDLE;
  Portrait(){super(MainActivity.this);setContentDescription("Jerry character preview");}
  void select(Pose next){pose=next;art=new JerryArt();setContentDescription("Jerry: "+next.label);invalidate();}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);
   long now=SystemClock.uptimeMillis();
   art.draw(c,getWidth(),getHeight(),now,pose,1,-1);
   if(isShown()&&getWindowVisibility()==View.VISIBLE)postInvalidateDelayed(33);
  }
 }
}
