package com.jerry.pet;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.provider.Settings;import android.widget.*;import android.view.*;import android.graphics.*;import android.graphics.drawable.*;
import com.jerry.pet.JerryMotion.Pose;
public class MainActivity extends androidx.appcompat.app.AppCompatActivity implements ProfileScope.Owner {
 static final String SECTION="com.jerry.pet.APP_SECTION";
 private ChatPalette palette;
 private int ink,surface,gold,white,muted;
 LinearLayout root; TextView status,checklistReadout,timerReadout,gemmaStatus,heroStatus,modelTile,wakeTile,wakeStatus;
 private ScrollView cockpit,config;
 private SectionNav nav;
 private int selected;
 private final java.util.ArrayList<Portrait> portraits=new java.util.ArrayList<>();
 private TextView homeLookTitle,homeLookSubtitle;
 private CompanionLook displayLook;
 @Override public CompanionLook profile(){return displayLook==null?ProfileScope.selected(this):displayLook;}
 private CompanionLook selectedLook(){return profile();}
 private SharedPreferences profilePrefs(){return ProfileScope.prefs(this);}
 private void updateFloatingVoice(boolean engine){
  PetService pet=PetService.active;
  if(pet!=null&&pet.profile()==profile()){if(engine)pet.reloadVoiceEngine();else pet.refreshVoice();}
 }

 private void updateLookPreviews(){
  boolean orb=selectedLook()==CompanionLook.JARVIS;
  if(homeLookTitle!=null)homeLookTitle.setText(orb?"Jarvis":"Friday");
  if(homeLookSubtitle!=null)homeLookSubtitle.setText(orb?"Amber energy core":"Your little desktop companion");
  for(Portrait p:portraits)p.refreshLook();
 }
 private void chooseLook(LinearLayout card){
  RadioGroup choices=new RadioGroup(this);
  choices.setOrientation(RadioGroup.VERTICAL);
  RadioButton robot=new RadioButton(this),orb=new RadioButton(this);
  robot.setId(View.generateViewId());orb.setId(View.generateViewId());
  robot.setText(CompanionLook.FRIDAY.label);orb.setText(CompanionLook.JARVIS.label);
  for(RadioButton option:new RadioButton[]{robot,orb}){
   option.setTextColor(white);option.setMinHeight(dp(48));
   option.setButtonTintList(android.content.res.ColorStateList.valueOf(gold));
   choices.addView(option,new RadioGroup.LayoutParams(-1,-2));
  }
  card.addView(choices,new LinearLayout.LayoutParams(-1,-2));
  choices.check(selectedLook()==CompanionLook.JARVIS?orb.getId():robot.getId());
  choices.setOnCheckedChangeListener((group,id)->{
   CompanionLook next=id==orb.getId()?CompanionLook.JARVIS:CompanionLook.FRIDAY;
   getSharedPreferences("pet",0).edit().putString(CompanionLook.KEY,next.value).apply();
   getIntent().putExtra(ProfileScope.EXTRA,next.value);
   recreate();
  });
 }

 private boolean launcherWakePending;
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 void addRipple(View v){android.util.TypedValue a=new android.util.TypedValue();if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,a,true)&&a.resourceId!=0)v.setForeground(getDrawable(a.resourceId));}
 GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(15),dp(16),dp(15));GradientDrawable panel=bg(surface,18);panel.setStroke(dp(1),palette.border);l.setBackground(panel);root.addView(l,new LinearLayout.LayoutParams(-1,-2));space(root,12);return l;}
 void action(LinearLayout l,String name,boolean primary,Runnable run){com.google.android.material.button.MaterialButton b=new com.google.android.material.button.MaterialButton(this);b.setText(name);b.setAllCaps(false);b.setTextSize(15);b.setCornerRadius(dp(18));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?gold:palette.raised));b.setTextColor(primary?ink:white);b.setOnClickListener(v->run.run());l.addView(b,new LinearLayout.LayoutParams(-1,dp(54)));}
 public void onCreate(Bundle b){
 super.onCreate(b);displayLook=ProfileScope.from(this,getIntent());palette=ChatPalette.of(this);
 ink=palette.canvas;surface=palette.surface;gold=palette.accent;white=palette.text;muted=palette.muted;getWindow().setStatusBarColor(ink);getWindow().setNavigationBarColor(ink);
 LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(ink);
 nav=new SectionNav(this,SectionNav.HOME,()->selectSection(SectionNav.HOME),
    ()->startActivity(ChatActivity.launch(this)),()->selectSection(SectionNav.DASHBOARD));
 shell.addView(nav,new LinearLayout.LayoutParams(-1,-2));
 View separator=new View(this);separator.setBackgroundColor(palette.border);
 shell.addView(separator,new LinearLayout.LayoutParams(-1,dp(1)));
 FrameLayout body=new FrameLayout(this);shell.addView(body,new LinearLayout.LayoutParams(-1,0,1));
 cockpit=buildCockpit();body.addView(cockpit,new FrameLayout.LayoutParams(-1,-1));
 config=new ScrollView(this);config.setFillViewport(true);config.setVerticalScrollBarEnabled(false);
 root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(21),dp(20),dp(28));
 config.addView(root);body.addView(config,new FrameLayout.LayoutParams(-1,-1));
 setContentView(shell);
 TextView eyebrow=label("ASSISTANT SETTINGS",11,gold,true);eyebrow.setLetterSpacing(.12f);root.addView(eyebrow);space(root,4);
 root.addView(label(profile().nameForUser()+" dashboard",29,white,true));space(root,6);
 root.addView(label("Each assistant has its own chats, voice, settings and routines.",14,muted,false));space(root,15);
 LinearLayout profiles=card();profiles.addView(label("Assistant profile",21,white,true));chooseLook(profiles);
 Portrait preview=new Portrait();
 GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff211b41,0xff131b33,0xff0b1020});
 backdrop.setCornerRadius(dp(23));preview.setBackground(backdrop);
 LinearLayout tiles=new LinearLayout(this);tiles.setOrientation(1);
 LinearLayout first=new LinearLayout(this);first.setOrientation(0);
 modelTile=dashboardTile(first,"MODEL","Gemma 4 E2B","",()->focusSetting("gemma"));
 dashboardTile(first,"VOICE","Offline voice","Spoken replies",()->focusSetting("voice"));
 tiles.addView(first);space(tiles,8);
 LinearLayout second=new LinearLayout(this);second.setOrientation(0);
 dashboardTile(second,"SCREENSHOTS","Share or drop","Review first",()->startActivity(SharedImageActivity.launchDrop(this)));
 wakeTile=dashboardTile(second,"WAKE WORD","Friday & Jarvis","Off",()->focusSetting("wake_test"));
 tiles.addView(second);space(tiles,8);
 LinearLayout access=new LinearLayout(this);access.setOrientation(0);
 dashboardTile(access,"TOOLS","Toolbox","Images, phone & offline tools",()->startActivity(ToolkitActivity.launch(this)));
 dashboardTile(access,"MODELS","Cloud settings","Optional OpenRouter",()->focusSetting("cloud_models"));
 tiles.addView(access);root.addView(tiles);space(root,14);
 LinearLayout toolkit=card();
 toolkit.addView(label("Toolbox",22,white,true));
 toolkit.addView(label("Air gestures, diagnostics, offline translation, notes export and permission status.",13,muted,false));
 action(toolkit,"Open toolbox",true,()->startActivity(ToolkitActivity.launch(this)));
 LinearLayout remote=card();remote.setTag("cloud_models");
 remote.addView(label("OpenRouter Free (optional)",22,white,true));
 remote.addView(label("Local Gemma is the default and stays on-device. Only eligible current text can go to OpenRouter. The app uses listed free text models with zero-price caps. No paid fallback.",13,muted,false));
 addCloudKeyControls(remote);
 action(remote,"Check last text model route",false,()->new androidx.appcompat.app.AlertDialog.Builder(this)
   .setTitle("Last completed text model reply").setMessage(CompanionConsultation.lastRoute(this))
   .setPositiveButton("Close",null).show());
 Switch cloudOffers=new Switch(this);
 cloudOffers.setText("Automatically use OpenRouter for eligible hard requests");
 cloudOffers.setTextColor(white);cloudOffers.setMinHeight(dp(48));
 cloudOffers.setChecked(profilePrefs().getBoolean(CloudKeyVault.AUTOMATIC,false));
 remote.addView(cloudOffers);
 cloudOffers.setOnCheckedChangeListener((v,on)->{
  if(!on){profilePrefs().edit().putBoolean(CloudKeyVault.AUTOMATIC,false).apply();return;}
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Enable automatic free cloud replies?")
   .setMessage("Gemma can ask OpenRouter for a draft when a text request is hard, then write the final answer locally. Only the current text goes to OpenRouter without asking each time. Audio, screenshots and chat history stay on this phone. You can turn this off here.")
   .setNegativeButton("Keep local",(d,w)->cloudOffers.setChecked(false))
   .setOnCancelListener(d->cloudOffers.setChecked(false))
   .setPositiveButton("Enable",(d,w)->profilePrefs().edit().putBoolean(CloudKeyVault.AUTOMATIC,true).apply()).show();
 });
 remote.addView(label("Off by default. Starting a message with Ask OpenRouter: explicitly sends eligible text to the free route, even when automatic mode is off.",13,muted,false));
 LinearLayout sleep=card();sleep.addView(label("Auto-sleep",22,white,true));space(sleep,5);
 sleep.addView(label("How long Friday stays after your last interaction. Recording and replies don’t count as idle.",13,muted,false));space(sleep,8);
 idleSlider(sleep);
 LinearLayout shortcuts=card();shortcuts.addView(label("Floating assistant",20,white,true));
 action(shortcuts,"Add Wake Friday tile",false,this::addWakeTile);
 action(shortcuts,"Dismiss Friday",false,()->{stopService(new Intent(this,PetService.class));status.setText("Tucked away");});
 status=label("",13,muted,false);shortcuts.addView(status);
 LinearLayout wake=card();wake.setTag("wake_test");
 wake.addView(label("Hey Friday & Hey Jarvis",21,white,true));space(wake,6);
 wake.addView(label("“Hey Friday” brings up the white robot. “Hey Jarvis” brings up the amber orb. Your Appearance setting is still the default when you summon manually.",13,muted,false));space(wake,7);
 wakeStatus=label("Off",13,gold,true);wake.addView(wakeStatus);
 action(wake,"Test both wake phrases for 5 minutes",true,()->Toast.makeText(this,HeyJarvisService.activateBoth(this,false),Toast.LENGTH_LONG).show());
 wake.addView(label("Both detectors share one mic. Background listening is opt-in, works offline, and pauses while the assistant is open. It can use more battery and may require unlocking your phone. Friday wake detection is experimental.",13,muted,false));
 action(wake,"Start background listening for both",false,()->Toast.makeText(this,HeyJarvisService.activateBoth(this,true),Toast.LENGTH_LONG).show());
 action(wake,"Test “Hey Friday” for 5 minutes",false,()->Toast.makeText(this,HeyJarvisService.activateFriday(this,false),Toast.LENGTH_LONG).show());
 action(wake,"Start background “Hey Friday”",false,()->Toast.makeText(this,HeyJarvisService.activateFriday(this,true),Toast.LENGTH_LONG).show());
 action(wake,"Test legacy “Hey Jarvis”",false,()->Toast.makeText(this,HeyJarvisService.activate(this),Toast.LENGTH_LONG).show());
 action(wake,"Start legacy wake listening",false,()->Toast.makeText(this,HeyJarvisService.activate(this,true),Toast.LENGTH_LONG).show());
 action(wake,"Stop wake listening",false,()->{HeyJarvisService.stop(this);Toast.makeText(this,"Wake listening stopped.",Toast.LENGTH_SHORT).show();});
 LinearLayout summon=card();
 summon.addView(label("Summon without a listening mic",21,white,true));space(summon,6);
 summon.addView(label("Keep Google and say “Hey Google, open Friday,” or long-press the Friday app icon for Wake Friday and Open Dashboard. Android may ask you to unlock first.",13,muted,false));
 Switch autoWake=new Switch(this);autoWake.setText("Show the robot when I open Friday");autoWake.setTextColor(white);
 autoWake.setMinHeight(dp(50));autoWake.setChecked(profilePrefs().getBoolean(LauncherWake.PREF,false));
 summon.addView(autoWake);
 autoWake.setOnCheckedChangeListener((v,on)->profilePrefs().edit().putBoolean(LauncherWake.PREF,on).apply());
 if(android.os.Build.VERSION.SDK_INT>=29){
  action(summon,"Open digital assistant settings",false,this::chooseAssistantShortcut);
  summon.addView(label("Choose Friday in Android to replace Google for the assistant button or gesture. If needed: Settings → Apps → Default apps → Digital assistant app. Voice wake is separate.",13,muted,false));
 }
 LinearLayout setup=card();setup.setTag("voice");
 setup.addView(label("Voice settings",22,white,true));space(setup,8);
 Switch typedSpeech=new Switch(this);
 typedSpeech.setText("Read typed replies aloud");typedSpeech.setTextColor(white);typedSpeech.setMinHeight(dp(48));
 typedSpeech.setChecked(TypedReplySpeech.enabled(this));
 typedSpeech.setOnCheckedChangeListener((v,value)->TypedReplySpeech.set(this,value));setup.addView(typedSpeech);
 setup.addView(label("Use an installed offline voice for new replies in this profile. This doesn’t turn on the microphone.",13,muted,false));space(setup,8);
 setup.addView(label("Tap once to open the adjustable mini chat. Drag its title to move and its bottom handle to resize. Hold Friday to record; let go to finish. Double-tap to lock, then tap once to finish. The microphone is off in idle mode. Clips are capped at 28 seconds.",13,muted,false));space(setup,12);
 action(setup,"Floating display permission",false,this::overlay);
 action(setup,"Choose screenshot or image",false,()->{
  try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),92);}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No image picker is available.",Toast.LENGTH_SHORT).show();}
 });
 action(setup,"Drop a screenshot or photo",false,()->startActivity(SharedImageActivity.launchDrop(this)));
 setup.addView(label("Use Share → Friday from your screenshot preview or gallery. For drag and drop, open the drop screen beside a compatible app in split screen. Or use Capture & mark screen from the floating robot’s tools.",13,muted,false));space(setup,8);
 action(setup,"Clear selected image",false,()->{ImageHold.clear(this);Toast.makeText(this,"Selected image cleared.",Toast.LENGTH_SHORT).show();});
 action(setup,"Set up the British male voice",false,()->{
  if(VoiceEngineChoice.installed(this,VoiceEngineChoice.SHERPA)){
   VoiceEngineChoice.save(this,VoiceEngineChoice.SHERPA);
   updateFloatingVoice(true);
   Toast.makeText(this,"Next-gen Kaldi selected for Friday.",Toast.LENGTH_LONG).show();
   return;
  }
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("British male voice")
   .setMessage("This opens the official sherpa-onnx download for the free Northern English Male engine. After you install it, come back and tap Set up the British male voice again to select Next-gen Kaldi. This does not change the phone’s default TTS engine.")
   .setPositiveButton("Open official download",(d,w)->{
    try{startActivity(new Intent(Intent.ACTION_VIEW,VoiceEngineChoice.downloadLink()));}
    catch(ActivityNotFoundException e){Toast.makeText(this,"No browser is available.",Toast.LENGTH_SHORT).show();}
   }).setNegativeButton("Cancel",null).show();
 });
 action(setup,"Choose spoken reply engine",false,this::chooseEngine);
 action(setup,"Preview and choose an offline voice",false,this::chooseVoice);
 action(setup,"Android voice settings",false,()->{
  try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(ActivityNotFoundException e){
   Toast.makeText(this,"Open Android Settings and search Text-to-speech.",Toast.LENGTH_LONG).show();}
 });
 LinearLayout guide=card();guide.addView(label("Guide me on screen",21,white,true));space(guide,6);
 guide.addView(label("On the screen you need help with, say or type “Guide me to Wi-Fi” to the floating orb. Android will ask to share the screen once. Friday looks for the next visible control and draws an amber pointer. You do the tapping. Ask again after you reach a new screen.",13,muted,false));
 LinearLayout device=card();device.addView(label("Phone controls",22,white,true));
 device.addView(label("Type or say “Call [name]” to review the number before placing a call, or “Tap at 300 500” to review one tap in your approved app.",13,muted,false));space(device,8);
 action(device,"Exact-point tap setup",false,()->startActivity(PointTapSetupActivity.launch(this)));
 LinearLayout model=card();model.setTag("gemma");
 model.addView(label("Gemma 4 E2B",22,white,true));space(model,6);
 gemmaStatus=label("",14,gold,true);model.addView(gemmaStatus);refreshGemma();
 model.addView(label("One 2.59 GB Gemma model for voice commands, typed chat, and selected screenshots. Use Wi-Fi to download it. Import needs another 2.8 GB free while the download is still on your phone.",13,muted,false));space(model,8);
 action(model,"Download Gemma model",false,()->{
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(GemmaModel.URL)));}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No browser found. Use the download link in the README.",Toast.LENGTH_LONG).show();}
 });
 action(model,"Import Gemma (.litertlm)",true,()->{
  if(GemmaModel.importing.get()){Toast.makeText(this,"A Gemma import is already running.",Toast.LENGTH_SHORT).show();return;}
  try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),93);}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No file picker was found.",Toast.LENGTH_SHORT).show();}
 });
 LinearLayout look=card();look.addView(label("Appearance",22,white,true));
 look.addView(label("These controls only affect "+profile().nameForUser()+".",13,muted,false));space(look,8);
 slider(look,"Opacity","pet_opacity",25,100,88,preview);
 slider(look,"Size","size",0,100,45,preview);
 if(profile()==CompanionLook.JARVIS)slider(look,"Speech movement",ProfileScope.SPEECH_MOTION,0,100,OrbVoiceMotion.DEFAULT_STRENGTH,preview);
 toggle(look,"Cloud captions","cloud_captions",true,preview);
 toggle(look,"Reduce motion","reduced_motion",false,preview);
 look.addView(preview,new LinearLayout.LayoutParams(-1,dp(158)));
 LinearLayout media=card();media.addView(label("Chat storage",22,white,true));space(media,6);
 media.addView(label("Keep original recordings and captured screenshots with the chat. Saved media stays on this phone and is not backed up. Off by default. Turning it off stops future saves; delete a chat to remove its existing media.",13,muted,false));space(media,7);
 Switch keepOriginals=new Switch(this);keepOriginals.setText("Save original media with chats");keepOriginals.setTextColor(white);
 keepOriginals.setMinHeight(dp(49));keepOriginals.setChecked(LocalChatMedia.enabled(this));media.addView(keepOriginals);
 keepOriginals.setOnCheckedChangeListener((v,on)->profilePrefs().edit().putBoolean(LocalChatMedia.KEY,on).apply());
 media.addView(label("Maximum: 512 MB for saved media, 32 MB per image.",12,muted,false));
 LinearLayout workshop=card();workshop.addView(label("Friday workshop",22,white,true));space(workshop,6);
 workshop.addView(label("Select part of an image, teach Friday a routine, or manage the facts you explicitly asked it to remember.",13,muted,false));
 action(workshop,"Circle & Ask",false,()->startActivity(CircleAskActivity.launch(this)));
 action(workshop,"Teach or run a routine",false,()->startActivity(RoutineActivity.launch(this,null)));
 action(workshop,"Set a phone alarm",false,()->startActivity(NativeClockActivity.launch(this,"phone alarm")));
 workshop.addView(label("Pin a routine from its card. From another app, share plain text and choose Review text in Friday. Try “Phone timer for five minutes” to use Android’s Clock.",13,muted,false));
 action(workshop,"Manage saved memory",false,()->ControlledMemory.show(this));
 LinearLayout skills=card();skills.addView(label("Try saying",22,white,true));space(skills,8);
 skills.addView(label("“Start a focus timer”  ·  “How much battery do I have?”\n“Please add milk to my checklist”  ·  “Please check off milk”",14,muted,false));
 space(skills,12);skills.addView(label("Your checklist",16,gold,true));
 checklistReadout=label("",14,white,false);skills.addView(checklistReadout);
 LinearLayout timers=card();timers.addView(label("Timers and reminders",22,white,true));
 timers.addView(label("“Set a pasta timer for five minutes.”\n“Remind me in ten minutes to check the oven.”",13,muted,false));space(timers,9);
 timerReadout=label("",14,white,false);timers.addView(timerReadout);
 LinearLayout handoff=card();handoff.addView(label("Dot handoff",22,white,true));space(handoff,5);
 handoff.addView(label("Dictate a task, review it here, then paste and send it in your own ChatGPT Dot.",13,muted,false));
 action(handoff,"Open Dot handoff",false,()->startActivity(new Intent(this,DotHandoffActivity.class).putExtra(ProfileScope.EXTRA,profile().value)));
 addJournalCard();
 addExpressionGallery();
 root.addView(label("Wake with the tile. Tap the floating robot to type or hold to talk.",12,muted,false));
 updateLookPreviews();
 if(b==null)routeLaunch(getIntent());else selectSection(b.getInt(SECTION,SectionNav.HOME));
 }
 private ScrollView buildCockpit(){
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  LinearLayout front=new LinearLayout(this);front.setOrientation(1);front.setGravity(Gravity.CENTER_HORIZONTAL);
  front.setPadding(dp(18),dp(16),dp(18),dp(18));scroll.addView(front,new ScrollView.LayoutParams(-1,-1));
  heroStatus=label("●  OFFLINE  /  STANDBY",11,gold,true);heroStatus.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
  front.addView(heroStatus,new LinearLayout.LayoutParams(-1,-2));
  Portrait nucleus=new Portrait();nucleus.home=true;
  nucleus.setContentDescription("Animated Friday desk robot. Tap to summon the walking companion.");
  GradientDrawable nest=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff211b41,0xff131b33,0xff0b1020});
  nest.setCornerRadius(dp(28));nucleus.setBackground(nest);
  nucleus.setOnClickListener(v->showJerry());
  int size=Math.max(dp(235),Math.min(dp(430),getResources().getDisplayMetrics().widthPixels-dp(18)));
  front.addView(nucleus,new LinearLayout.LayoutParams(-1,size));
  homeLookTitle=label("Friday",34,white,true);homeLookTitle.setLetterSpacing(.24f);homeLookTitle.setGravity(Gravity.CENTER);front.addView(homeLookTitle);
  homeLookSubtitle=label("Your little desktop companion",14,muted,false);homeLookSubtitle.setGravity(Gravity.CENTER);front.addView(homeLookSubtitle);space(front,9);
  LinearLayout launch=new LinearLayout(this);launch.setOrientation(1);
  front.addView(launch,new LinearLayout.LayoutParams(dp(224),-2));
  action(launch,"Wake "+profile().nameForUser(),true,this::showJerry);
  return scroll;
 }
 private TextView dashboardTile(LinearLayout row,String category,String title,String description,Runnable tap){
  LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(12),dp(12),dp(10),dp(11));
  GradientDrawable bg=bg(surface,16);bg.setStroke(dp(1),0xff465286);tile.setBackground(bg);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),0,dp(3),0);
  tile.addView(label(category,11,gold,true));space(tile,5);tile.addView(label(title,16,white,true));
  TextView info=label(description,12,muted,false);tile.addView(info);row.addView(tile,p);
  addRipple(tile);tile.setFocusable(true);tile.setOnClickListener(v->tap.run());return info;
 }
 private void focusSetting(String tag){
  View target=root.findViewWithTag(tag);
  if(target!=null)config.post(()->config.smoothScrollTo(0,target.getTop()));
 }
 private void selectSection(int section){
  selected=section==SectionNav.DASHBOARD?SectionNav.DASHBOARD:SectionNav.HOME;
  nav.select(selected);cockpit.setVisibility(selected==SectionNav.HOME?View.VISIBLE:View.GONE);
  config.setVisibility(selected==SectionNav.DASHBOARD?View.VISIBLE:View.GONE);
 }
 @Override protected void onSaveInstanceState(Bundle state){state.putInt(SECTION,selected);super.onSaveInstanceState(state);}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(ProfileScope.from(this,i)!=profile()){selected=i.getIntExtra(SECTION,selected);recreate();return;}routeLaunch(i);}
 private void routeLaunch(Intent i){
  if(i==null)return;
  if(LauncherWake.DASHBOARD.equals(i.getAction())){launcherWakePending=false;selectSection(SectionNav.DASHBOARD);return;}
  selectSection(i.getIntExtra(SECTION,SectionNav.HOME));
  launcherWakePending=LauncherWake.shouldWake(i.getAction(),i.hasCategory(Intent.CATEGORY_LAUNCHER),
    profilePrefs().getBoolean(LauncherWake.PREF,false),isScreenLocked());
  deliverLauncherWake();
 }
 private boolean isScreenLocked(){
  KeyguardManager keyguard=getSystemService(KeyguardManager.class);
  return keyguard==null||keyguard.isKeyguardLocked();
 }
 private void deliverLauncherWake(){
  if(!launcherWakePending||!hasWindowFocus())return;
  launcherWakePending=false;
  if(!isScreenLocked())startActivity(WakeJerryActivity.launch(this));
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)deliverLauncherWake();}
 private void chooseAssistantShortcut(){
  // Open an Android settings screen, not a role request that the system can silently reject.
  for(String action:new String[]{Settings.ACTION_VOICE_INPUT_SETTINGS,Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,Settings.ACTION_SETTINGS}){
   try{
    startActivity(new Intent(action));
    Toast.makeText(this,"In Android Settings, choose Digital assistant app → Friday.",Toast.LENGTH_LONG).show();
    return;
   }catch(ActivityNotFoundException|SecurityException unavailable){/* Try the next settings screen. */}
  }
  Toast.makeText(this,"Open Android Settings → Apps → Default apps → Digital assistant app.",Toast.LENGTH_LONG).show();
 }
 @Override public void onBackPressed(){if(selected==SectionNav.DASHBOARD)selectSection(SectionNav.HOME);else super.onBackPressed();}

 final Handler settingsUi=new Handler(Looper.getMainLooper());
 final Runnable updateStatus=new Runnable(){
  public void run(){
   if(status!=null)status.setText(PetService.status);
   if(heroStatus!=null)heroStatus.setText(PetService.activeChatId()!=null?"●  OFFLINE  /  LIVE SESSION":"●  OFFLINE  /  STANDBY");
   if(modelTile!=null)modelTile.setText(GemmaModel.installed(MainActivity.this)?"Ready · Text, audio, images":"Tap to set up");
   if(wakeTile!=null)wakeTile.setText(HeyJarvisService.status());
   if(wakeStatus!=null)wakeStatus.setText(HeyJarvisService.status());
   if(checklistReadout!=null){
    StringBuilder items=new StringBuilder();
    try{
     org.json.JSONArray checklist=new org.json.JSONArray(profilePrefs().getString("checklist","[]"));
     for(int i=0;i<checklist.length()&&i<25;i++){if(i>0)items.append('\n');items.append("•  ").append(checklist.optString(i));}
    }catch(org.json.JSONException ignored){}
    String text=items.length()==0?"Nothing on your list yet.":items.toString();
    if(!text.contentEquals(checklistReadout.getText()))checklistReadout.setText(text);
   }
   if(timerReadout!=null){
    StringBuilder timers=new StringBuilder();long now=SystemClock.elapsedRealtime();
    for(TimerBook.Entry e:TimerBell.read(MainActivity.this)){
     if(e.due<=now)continue;
     if(timers.length()>0)timers.append('\n');
     timers.append(e.title).append("  ·  ").append(TimerBook.remaining(e.due-now));
    }
    String line=timers.length()==0?"No active timers.":timers.toString();
    if(!line.contentEquals(timerReadout.getText()))timerReadout.setText(line);
   }
   refreshGemma();settingsUi.postDelayed(this,850);
  }
 };
 @Override protected void onResume(){super.onResume();refreshGemma();settingsUi.removeCallbacks(updateStatus);settingsUi.post(updateStatus);}
 @Override protected void onPause(){settingsUi.removeCallbacks(updateStatus);super.onPause();}
 void addJournalCard(){
  LinearLayout journal=card();
  journal.addView(label("Voice journal",22,white,true));space(journal,5);
  journal.addView(label("“Take a note: pick up the printed report.” To find it, say “Find my notes about report.”",13,muted,false));
  action(journal,"View saved notes",false,this::showNotes);
 }
 void showNotes(){
  java.util.List<VoiceJournal.Note> notes=JournalStore.read(this);
  if(notes.isEmpty()){new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Voice journal").setMessage("No saved notes yet. Hold Friday and say Take a note.").setPositiveButton("Close",null).show();return;}
  String[] choices=new String[notes.size()];
  for(int i=0;i<notes.size();i++)choices[i]=VoiceJournal.cap(notes.get(i).text,90);
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Saved notes").setItems(choices,(d,which)->{
   VoiceJournal.Note entry=notes.get(which);
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(entry.saved==0?"Saved note":java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.saved)))
     .setMessage(entry.text).setPositiveButton("Close",null).setNeutralButton("Delete…",(x,y)->
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Delete this note?").setNegativeButton("Keep",null)
          .setPositiveButton("Delete",(a,b)->{
            if(!JournalStore.remove(this,entry))Toast.makeText(this,"Couldn’t delete that note.",Toast.LENGTH_SHORT).show();
          }).show()).show();
  }).setNegativeButton("Close",null).show();
 }
 void idleSlider(LinearLayout box){
  SharedPreferences prefs=profilePrefs();
  int seconds=IdleTimeout.clamp(prefs.getInt(IdleTimeout.KEY,IdleTimeout.DEFAULT));
  TextView summary=label(seconds+" seconds",15,gold,true);box.addView(summary);
  SeekBar seek=new SeekBar(this);seek.setMax(IdleTimeout.MAX-IdleTimeout.MIN);
  seek.setProgress(seconds-IdleTimeout.MIN);seek.setKeyProgressIncrement(1);seek.setContentDescription("Friday auto-sleep timeout, 5 to 60 seconds");
  box.addView(seek,new LinearLayout.LayoutParams(-1,dp(48)));
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   @Override public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
    int value=IdleTimeout.MIN+progress;summary.setText(value+" seconds");
    if(android.os.Build.VERSION.SDK_INT>=30)bar.setStateDescription(value+" seconds");
    if(fromUser)prefs.edit().putInt(IdleTimeout.KEY,value).apply();
   }
   @Override public void onStartTrackingTouch(SeekBar bar){}
   @Override public void onStopTrackingTouch(SeekBar bar){}
  });
  if(android.os.Build.VERSION.SDK_INT>=30)seek.setStateDescription(seconds+" seconds");
 }
 void slider(LinearLayout box,String title,String key,int min,int max,int def,Portrait preview){
  SharedPreferences prefs=profilePrefs();
  int initial=Math.max(min,Math.min(max,prefs.getInt(key,def)));
  TextView value=label(title+"  ·  "+initial+"%",14,white,true);box.addView(value);
  com.google.android.material.slider.Slider slider=new com.google.android.material.slider.Slider(this);
  slider.setContentDescription(title);slider.setValueFrom(min);slider.setValueTo(max);slider.setStepSize(1);slider.setValue(initial);
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(gold));
  slider.setTrackActiveTintList(android.content.res.ColorStateList.valueOf(0xff8ad9c2));
  box.addView(slider);
  slider.addOnChangeListener((control,amount,user)->{
   value.setText(title+"  ·  "+(int)amount+"%");
   prefs.edit().putInt(key,(int)amount).apply();preview.invalidate();
  });
 }
 void toggle(LinearLayout box,String label,String key,boolean initial,Portrait preview){
  SharedPreferences prefs=profilePrefs();
  com.google.android.material.materialswitch.MaterialSwitch v=new com.google.android.material.materialswitch.MaterialSwitch(this);
  v.setText(label);v.setTextColor(white);v.setChecked(prefs.getBoolean(key,initial));box.addView(v);
  v.setOnCheckedChangeListener((button,checked)->{prefs.edit().putBoolean(key,checked).apply();preview.invalidate();});
 }
 void addWakeTile(){
  if(Build.VERSION.SDK_INT>=33){
   try{
    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,WakeJerryTile.class),
      "Wake Friday",Icon.createWithResource(this,R.drawable.ic_wake_emo),getMainExecutor(),result->{
       if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
        Toast.makeText(this,"Wake Friday is already in Quick Settings.",Toast.LENGTH_SHORT).show();
       else if(result!=StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)
        showTileHint();
      });
    return;
   }catch(RuntimeException ignored){}
  }
  showTileHint();
 }
 void showTileHint(){
  Toast.makeText(this,"Swipe down, tap Edit, and drag Wake Friday into Quick Settings.",Toast.LENGTH_LONG).show();
 }
 void showJerry(){
  if(!Settings.canDrawOverlays(this)){overlay();return;}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},22);return;
  }
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
   Toast.makeText(this,"Turn on Friday notifications to see the pause control.",Toast.LENGTH_LONG).show();return;
  }
  try{
   startActivity(WakeJerryActivity.launch(this).putExtra(WakeJerryActivity.EXTRA_LOOK,profile().value));
  }catch(RuntimeException e){Toast.makeText(this,"Couldn’t start listening.",Toast.LENGTH_LONG).show();}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==22&&results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED){
   getWindow().getDecorView().postDelayed(this::showJerry,200);
  }
 }
 private android.speech.tts.TextToSpeech demoVoice;
 private void stopPreview(){
  if(demoVoice!=null){demoVoice.stop();demoVoice.shutdown();demoVoice=null;}
 }
 private void chooseEngine(){
  stopPreview();
  demoVoice=new android.speech.tts.TextToSpeech(this,code->settingsUi.post(()->{
   if(demoVoice==null||isFinishing()||isDestroyed())return;
   if(code!=android.speech.tts.TextToSpeech.SUCCESS){stopPreview();Toast.makeText(this,"Android couldn’t list speech engines.",Toast.LENGTH_LONG).show();return;}
   java.util.List<android.speech.tts.TextToSpeech.EngineInfo> engines=VoiceEngineChoice.installed(demoVoice);
   String selected=VoiceEngineChoice.selected(this);
   String[] labels=new String[engines.size()+1];labels[0]="Phone’s default engine";int previous=0;
   for(int i=0;i<engines.size();i++){
    android.speech.tts.TextToSpeech.EngineInfo item=engines.get(i);
    labels[i+1]=item.label==null?item.name:item.label;
    if(item.name.equals(selected))previous=i+1;
   }
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Voice engine for "+profile().nameForUser())
     .setSingleChoiceItems(labels,previous,(dialog,index)->{
      VoiceEngineChoice.save(this,index==0?null:engines.get(index-1).name);
      updateFloatingVoice(true);
      dialog.dismiss();
      Toast.makeText(this,"Voice engine saved for "+profile().nameForUser()+".",Toast.LENGTH_SHORT).show();
     }).setNegativeButton("Cancel",null).setOnDismissListener(d->stopPreview()).show();
  }));
 }
 private void chooseVoice(){
  stopPreview();
  demoVoice=new android.speech.tts.TextToSpeech(this,code->settingsUi.post(()->{
   if(demoVoice==null||isFinishing()||isDestroyed())return;
   if(code!=android.speech.tts.TextToSpeech.SUCCESS){stopPreview();Toast.makeText(this,"Android’s offline voices are unavailable.",Toast.LENGTH_LONG).show();return;}
   java.util.List<android.speech.tts.Voice> items=DeviceVoice.available(demoVoice);
   if(items.isEmpty()){stopPreview();Toast.makeText(this,"Download an offline voice in Android voice settings first.",Toast.LENGTH_LONG).show();return;}
   int count=Math.min(60,items.size());
   CharSequence[] labels=new CharSequence[count];String saved=profilePrefs().getString(DeviceVoice.KEY,"");
   int[] selected={0};
   for(int i=0;i<count;i++){
    android.speech.tts.Voice v=items.get(i);
    labels[i]=v.getLocale().getDisplayName()+"  ·  "+v.getName();
    if(v.getName().equals(saved))selected[0]=i;
   }
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Choose an offline voice")
    .setSingleChoiceItems(labels,selected[0],(d,index)->{
     selected[0]=index;
     if(demoVoice!=null&&DeviceVoice.prepare(this,demoVoice,items.get(index)))
      demoVoice.speak("Hi! I’m "+profile().nameForUser()+". How can I help?",android.speech.tts.TextToSpeech.QUEUE_FLUSH,null,"voice-preview");
    }).setPositiveButton("Use this voice",(d,w)->{
     profilePrefs().edit().putString(DeviceVoice.KEY,items.get(selected[0]).getName()).apply();
     updateFloatingVoice(false);
    }).setNegativeButton("Cancel",null).setOnDismissListener(d->stopPreview()).show();
  }),VoiceEngineChoice.selected(this));
 }
 @Override protected void onDestroy(){stopPreview();super.onDestroy();}
 private boolean cloudTestRunning;
 private void addCloudKeyControls(LinearLayout card){
  String name="OpenRouter";
  TextView state=label(name+(CloudKeyVault.has(this)?" key: saved on this device":" key: not set"),13,gold,true);
  card.addView(state);
  action(card,"Set or replace "+name+" key",false,()->editCloudKey(state));
  action(card,"Test "+name+" connection",false,()->testCloudKey(state));
  action(card,"Remove "+name+" key",false,()->{
   boolean removed=CloudKeyVault.clear(this);
   state.setText(removed?name+" key: removed on this device":"Couldn’t remove the saved key.");
  });
  if(CloudKeyVault.hasLegacyKey(this))action(card,"Remove old Gemini and Groq keys from this phone",false,()->
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Remove inactive local keys?")
    .setMessage("This does not revoke provider keys or delete chats.")
    .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{
     Toast.makeText(this,CloudKeyVault.clearLegacy(this)?"Old local keys removed.":"Couldn’t remove all old keys.",Toast.LENGTH_SHORT).show();
     recreate();
    }).show());
 }
 private void editCloudKey(TextView status){
  EditText field=new EditText(this);
  field.setSingleLine(true);field.setSaveEnabled(false);
  field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
  field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
  field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(200)});
  field.setHint("Paste a fresh personal OpenRouter key");
  androidx.appcompat.app.AlertDialog dialog=new androidx.appcompat.app.AlertDialog.Builder(this)
   .setTitle( "OpenRouter API key · "+profile().nameForUser())
   .setMessage("The key stays encrypted in this profile on this phone. Use a key you haven’t shared.")
   .setView(field).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dialog.setOnDismissListener(d->field.setText(""));
  if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  dialog.show();
  if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
   String value=field.getText().toString().trim();
   if(!OpenRouterCloud.validKey(value)){field.setError("Enter an OpenRouter key.");return;}
   if(!CloudKeyVault.save(this,value)){field.setError("Couldn’t encrypt the key. It was not saved.");return;}
   status.setText("OpenRouter key: saved · not yet tested");dialog.dismiss();
  });
 }
 private void testCloudKey(TextView status){
  if(cloudTestRunning)return;
  if(!CloudKeyVault.has(this)){status.setText("Save an OpenRouter key first.");return;}
  Context scope=ProfileScope.pin(this);
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Test "+OpenRouterCloud.LABEL+"?")
   .setMessage("Send only the test prompt “Reply exactly OK” to OpenRouter. No chats or files are included.")
   .setNegativeButton("Cancel",null).setPositiveButton("Send test",(d,w)->{
    if(cloudTestRunning)return;
    cloudTestRunning=true;status.setText("Testing "+OpenRouterCloud.LABEL+"…");
    new Thread(()->{
     OpenRouterCloud.Result result=OpenRouterCloud.send(CloudKeyVault.load(scope),OpenRouterCloud.TEST,true);
     runOnUiThread(()->{
      cloudTestRunning=false;if(isDestroyed()||isFinishing())return;
      status.setText(result.ok()?result.model+" replied. "+result.catalogCount+" free text models found.":result.error);
     });
    },"Cloud connection test").start();
   }).show();
 }
 private void refreshGemma(){
  if(gemmaStatus==null)return;
  if(GemmaModel.importing.get())gemmaStatus.setText("Verifying and importing… keep Friday open");
  else gemmaStatus.setText(GemmaModel.installed(this)?"Ready · Gemma handles speech, text, and images":"Not installed · import Gemma to use voice and chat");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  android.net.Uri uri=data.getData();
  if(request==92){
   new Thread(()->{
    try{
      Bitmap bitmap=ImageHold.decode(this,uri);
      runOnUiThread(()->{ImageHold.supply(this,bitmap);Toast.makeText(this,"Image ready. Hold Friday and say Describe this image.",Toast.LENGTH_LONG).show();});
    }catch(Exception|OutOfMemoryError e){runOnUiThread(()->Toast.makeText(this,"Couldn’t open that image.",Toast.LENGTH_LONG).show());}
   },"Friday image selection").start();
   return;
  }
  if(request==93){
   if(!GemmaModel.importing.compareAndSet(false,true))return;
   refreshGemma();
   Context app=getApplicationContext();
   new Thread(()->{
    String resultText;
    try{GemmaModel.install(app,uri);resultText="Gemma is ready for voice commands, typed chat, and screenshots.";}
    catch(java.io.IOException e){
     String detail=e.getMessage();
     resultText=detail!=null&&(detail.startsWith("Free ")||detail.startsWith("Choose ")||detail.startsWith("That isn’t")||detail.startsWith("This file "))?detail:"Couldn’t import Gemma. Check free space and try again.";
    }catch(Exception e){resultText="Couldn’t verify the model.";}
    finally{GemmaModel.importing.set(false);}
    String message=resultText;
    runOnUiThread(()->{refreshGemma();Toast.makeText(app,message,Toast.LENGTH_LONG).show();});
   },"Friday Gemma import").start();
   return;
  }
 }
 void overlay(){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
  void addExpressionGallery(){
  LinearLayout gallery=card();
  gallery.addView(label("Meet Friday’s expressions",21,white,true));
  gallery.addView(label("Preview Friday’s expressions, walk and voice reactions. No model or microphone needed.",13,muted,false));
  space(gallery,10);
  Portrait stage=new Portrait();
  stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff282047,0xff131c37}));
  ((GradientDrawable)stage.getBackground()).setCornerRadius(dp(18));
  gallery.addView(stage,new LinearLayout.LayoutParams(-1,dp(205)));
  TextView poseLabel=label("Idle",13,gold,true);poseLabel.setGravity(Gravity.CENTER);
  gallery.addView(poseLabel,new LinearLayout.LayoutParams(-1,dp(32)));
  HorizontalScrollView scroll=new HorizontalScrollView(this);
  scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout actions=new LinearLayout(this);scroll.addView(actions);gallery.addView(scroll);
  java.util.ArrayList<TextView> choices=new java.util.ArrayList<>();
  Pose[] modes={Pose.IDLE,Pose.LISTEN,Pose.THINK,Pose.TALK,Pose.PROUD,Pose.WAVE,Pose.SURPRISE,Pose.CONCERN,Pose.LAUGH,Pose.CURIOUS,Pose.SLEEP,Pose.WALK};
  String[] modeLabels={"Standby","Listening","Working","Speaking","Success","Greeting","Attention","Concern","Amused","Focus","Sleepy","Walking"};
  for(int i=0;i<modes.length;i++){
   Pose pose=modes[i];String modeLabel=modeLabels[i];
   TextView chip=label(modeLabel,13,white,true);
   chip.setGravity(Gravity.CENTER);chip.setPadding(dp(13),0,dp(13),0);
   chip.setFocusable(true);chip.setSelected(pose==Pose.IDLE);
   chip.setBackground(bg(pose==Pose.IDLE?0xff5e4f93:0xff2e3657,15));
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(46));
   params.rightMargin=dp(8);actions.addView(chip,params);choices.add(chip);
   chip.setOnClickListener(v->{
    for(TextView choice:choices){boolean selected=choice==chip;choice.setSelected(selected);
     choice.setBackground(bg(selected?0xff5e4f93:0xff2e3657,15));}
    poseLabel.setText(modeLabel);stage.select(pose);
   });
  }
 }
 class Portrait extends View {
  EmoArt art=new EmoArt();
  JarvisCore core=new JarvisCore();
  Pose pose=Pose.IDLE;boolean home;
  CompanionLook appearance=CompanionLook.FRIDAY;
  Portrait(){super(MainActivity.this);portraits.add(this);}
  void refreshLook(){
   CompanionLook next=selectedLook();
   if(appearance!=next){
    appearance=next;art=new EmoArt();core=new JarvisCore();
    if(home){
     int[] stops=appearance==CompanionLook.JARVIS?new int[]{0xff352015,0xff241713,0xff110e15}
          :new int[]{0xff211b41,0xff131b33,0xff0b1020};
     GradientDrawable nest=new GradientDrawable(GradientDrawable.Orientation.TL_BR,stops);
     nest.setCornerRadius(dp(28));setBackground(nest);
    }
   }
   setContentDescription(appearance.label+": "+pose.label+(home?". Tap to summon.":" preview."));
   invalidate();
  }
  void select(Pose next){pose=next;art=new EmoArt();core=new JarvisCore();refreshLook();}
  void paintLook(Canvas c,int width,int height,long now,boolean reduced){
   if(appearance==CompanionLook.JARVIS){
    // Silent demo only. The floating orb uses metrics from actual TTS playback.
    LipTrack.Frame demo=null;
    if(pose==Pose.TALK&&!reduced){
     float phase=(now%2600L)*.019f;
     float syllable=Math.max(0f,(float)Math.sin(phase));
     demo=new LipTrack.Frame(LipTrack.Shape.OPEN,.17f+.73f*syllable,140f+80f*syllable,true);
    }
    core.setSpeechMotionStrength(profilePrefs().getInt(ProfileScope.SPEECH_MOTION,OrbVoiceMotion.DEFAULT_STRENGTH));
    core.drawEnergy(c,width,height,now,pose,1,demo,reduced);
   }else art.drawEnergy(c,width,height,now,pose,1,null,reduced);
  }
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);
   long now=SystemClock.uptimeMillis();
   SharedPreferences prefs=profilePrefs();
   boolean reduced=prefs.getBoolean("reduced_motion",false);
   if(!home&&getBackground()!=null&&pose==Pose.IDLE){
    int w=getWidth(),h=getHeight();
    float factor=.66f+prefs.getInt("size",45)*.0034f;
    int step=c.saveLayerAlpha(0,0,w,h,Math.max(64,Math.min(255,Math.round(prefs.getInt("pet_opacity",88)*2.55f))));
    c.scale(factor,factor,w/2f,h/2f);
    paintLook(c,w,h,now,reduced);c.restoreToCount(step);
   }else paintLook(c,getWidth(),getHeight(),now,reduced);
   if(isShown()&&getWindowVisibility()==View.VISIBLE){if(reduced)postInvalidateDelayed(100);else postInvalidateOnAnimation();}
  }
 }
}
