package com.jerry.pet;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.*;
import android.provider.Settings;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Explicit foreground software hotword. Never restarts itself after process death or records commands. */
public final class HeyJarvisService extends Service {
    static final long TRIAL_MS = 5 * 60 * 1000L;
    private static final String CHANNEL = "jarvis_wake_trial";
    private static final String ACTION_ARM = "com.jerry.pet.arm_livekit_trial";
    private static final String ACTION_ARM_BACKGROUND = "com.jerry.pet.arm_background_wake";
    private static final String EXTRA_MODE = "wake_phrase_mode";
    private static final String ACTION_STOP = "com.jerry.pet.stop_livekit_trial";
    private static final String MODEL = "voice/wake/hey_jarvis.onnx";
    private static final int MODEL_BYTES = 7406177;
    private static final int LISTENING_NOTICE = 820, RESULT_NOTICE = 821;
    private static volatile HeyJarvisService active;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object micLock = new Object();
    private volatile boolean cancelled, listening;
    private boolean receiverRegistered, handoff, background, worker;
    private WakeMode mode=WakeMode.JARVIS;
    private CompanionLook pendingLook;
    private volatile int generation;
    private final WakeLatch lockedHit = new WakeLatch();
    private final Runnable resume = this::maybeListen;
    private final Runnable unlockExpired = this::checkPending;
    private final Runnable checkNotice = new Runnable(){
        @Override public void run(){
            if(cancelled)return;
            NotificationManager manager=getSystemService(NotificationManager.class);
            if(manager==null||!notifAllowed(manager)||!Settings.canDrawOverlays(HeyJarvisService.this)
                ||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
                terminate();return;
            }
            main.postDelayed(this,3000);
        }
    };
    private AudioRecord mic;
    private PowerManager.WakeLock cpu;
    private long deadline;
    private final Runnable expire = this::terminate;
    private CompanionLook handoffLook;
    private final Runnable handoffTimeout = () -> finishHandoff(false,handoffLook);
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())&&!background)terminate();
            else if(Intent.ACTION_USER_PRESENT.equals(intent.getAction())&&background)checkPending();
        }
    };

    /** Only call this after a visible, explicit Activity click. Permission grants don't arm the mic. */
    static String activate(Activity activity) {return activate(activity,false);}
    static String activate(Activity activity,boolean background) {return activate(activity,background,WakeMode.JARVIS);}
    static String activateFriday(Activity activity,boolean background) {return activate(activity,background,WakeMode.FRIDAY);}
    static String activateBoth(Activity activity,boolean background) {return activate(activity,background,WakeMode.BOTH);}
    private static String activate(Activity activity,boolean background,WakeMode mode) {
        if (activity.isFinishing() || activity.isDestroyed() || !activity.hasWindowFocus())
            return "Open Friday and tap Start while the app is visible.";
        if(active!=null)return "Wake listening is already on. Stop it first to switch modes.";
        if(MicSessionService.active!=null)return "Finish the current recording before starting wake listening.";
        if (!Settings.canDrawOverlays(activity)) return "Allow Friday to display over other apps in Settings first.";
        if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 822);
            return "Grant microphone permission, then tap Start again.";
        }
        NotificationManager nm = activity.getSystemService(NotificationManager.class);
        if (nm == null) return "Friday couldn’t check notification permission.";
        if (Build.VERSION.SDK_INT >= 33 &&
                activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 823);
            return "Allow notifications, then tap Start again.";
        }
        try {
            createChannel(nm);
            if (!notifAllowed(nm)) return "Allow Friday’s wake notifications in Android settings first.";
            activity.startForegroundService(new Intent(activity,HeyJarvisService.class).setAction(background?ACTION_ARM_BACKGROUND:ACTION_ARM).putExtra(EXTRA_MODE,mode.name()));
            return background?"Background wake is starting. Look for the listening notification.":"Starting the five-minute wake trial. Wait for the Listening notification.";
        } catch (RuntimeException ex) {
            return "Android blocked wake listening. Keep Friday open and tap Start again.";
        }
    }

    static boolean isArmed() {
        HeyJarvisService service = active;
        return service != null && !service.cancelled && service.listening;
    }

    static String status(){
        HeyJarvisService service=active;
        if(service==null)return "Off · No wake microphone";
        if(service.lockedHit.pending())return "Wake detected · Unlock your phone";
        if(service.listening)return (service.background?"Background · ":"Test mode · ")+service.mode.label;
        return service.background?"Background · Mic paused":"Test mode · Starting";
    }

    static void orbOpened(){
        HeyJarvisService service=active;
        if(service!=null){
            if(service.background)service.pauseForOrb();
            else if(!service.handoff)service.terminate();
        }
    }

    static void orbClosed(){
        HeyJarvisService service=active;
        if(service!=null&&service.background&&!service.cancelled)service.main.postDelayed(service.resume,900);
    }

    static void beforeManualMic(Context context){
        HeyJarvisService service=active;
        if(service!=null&&service.background)service.pauseForOrb();
        else stop(context);
    }

    private void pauseForOrb(){
        if(cancelled)return;
        generation++;listening=false;
        lockedHit.clear();pendingLook=null;main.removeCallbacks(unlockExpired);
        main.removeCallbacks(resume);releaseMic();releaseCpu();
        showStatus("Paused while the orb is open • wake mic off");
    }

    /** Also call synchronously before a separately authorized manual mic session. */
    static void stop(Context context) {
        HeyJarvisService service = active;
        if (service != null) service.terminate();
        else try { context.stopService(new Intent(context,HeyJarvisService.class)); }
        catch (RuntimeException ignored) {}
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if(intent==null||(!ACTION_ARM.equals(intent.getAction())&&!ACTION_ARM_BACKGROUND.equals(intent.getAction()))){
            terminate();
            return START_NOT_STICKY;
        }
        if (cancelled) { stopSelf(startId); return START_NOT_STICKY; }
        if (active == this) return START_NOT_STICKY;
        if (active != null || MicSessionService.active != null || !unlocked() ||
                !Settings.canDrawOverlays(this) ||
                checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            terminate();
            return START_NOT_STICKY;
        }
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) { terminate(); return START_NOT_STICKY; }
        try {
            createChannel(nm);
            if (!notifAllowed(nm)) { terminate(); return START_NOT_STICKY; }
            background=ACTION_ARM_BACKGROUND.equals(intent.getAction());
            String requested=intent.getStringExtra(EXTRA_MODE);
            mode=requested==null?WakeMode.JARVIS:WakeMode.valueOf(requested);
            Notification start = ongoing("Starting the offline wake detector…");
            if (Build.VERSION.SDK_INT >= 30)
                startForeground(LISTENING_NOTICE, start, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(LISTENING_NOTICE, start);
            active=this;
            deadline=background?Long.MAX_VALUE:SystemClock.elapsedRealtime()+TRIAL_MS;
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if(background)filter.addAction(Intent.ACTION_USER_PRESENT);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenOff, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenOff, filter);
            receiverRegistered = true;
            if(!background)main.postDelayed(expire,TRIAL_MS);
            main.post(checkNotice);
            nm.cancel(RESULT_NOTICE);
            maybeListen();
        } catch (RuntimeException ex) {
            report("Wake trial couldn’t start", "Open Friday and try from its visible settings.");
            terminate();
        }
        return START_NOT_STICKY;
    }

    private void showStatus(String text){
        NotificationManager manager=getSystemService(NotificationManager.class);
        if(manager==null||!notifAllowed(manager)){terminate();return;}
        try{manager.notify(LISTENING_NOTICE,ongoing(text));}catch(RuntimeException e){terminate();}
    }

    private void maybeListen(){
        if(cancelled||worker||handoff||lockedHit.pending())return;
        if(PetService.active!=null||MicSessionService.active!=null){
            if(!background){report("Close the robot to test voice wake","Dismiss Friday, then start the test again.");terminate();return;}
            releaseCpu();showStatus("Paused while the orb is open • wake mic off");
            if(!cancelled){main.removeCallbacks(resume);main.postDelayed(resume,1500);}
            return;
        }
        if(background&&!holdCpu()){terminate();return;}
        worker=true;
        int token=++generation;
        new Thread(()->listen(token),"FridayWake").start();
    }

    private boolean current(int token){return !cancelled&&generation==token;}

    private void listen(int token){
        CompanionLook hit=null;
        boolean failed=false;
        short[] pcm=new short[mode.jarvis?LiveKitWakeword.SAMPLES:1600];
        try(FridayWakeword keyword=mode.friday?new FridayWakeword(this,()->current(token)):null;
            LiveKitWakeword legacy=mode.jarvis?new LiveKitWakeword(readModel()):null){
            if(!current(token)||(!background&&!unlocked())||SystemClock.elapsedRealtime()>=deadline)return;
            AudioRecord recorder=openMic(token);
            if(recorder==null)return;
            main.post(()->{
                if(current(token)){
                    showStatus(background?"Listening offline for "+mode.label:mode.label+" • 5-minute limit");
                    if(!cancelled)listening=true;
                }
            });
            LiveKitWakeGate gate=new LiveKitWakeGate();
            int have=0;
            while(current(token)&&SystemClock.elapsedRealtime()<deadline){
                int n=recorder.read(pcm,have,pcm.length-have,AudioRecord.READ_BLOCKING);
                if(!current(token))break;
                if(n<0)throw new IOException("Cannot read microphone");
                have+=n;
                if(have==pcm.length){
                    boolean jarvisHit=legacy!=null&&gate.add(legacy.accept(pcm));
                    boolean fridayHit=keyword!=null&&keyword.accept(pcm);
                    hit=mode.match(jarvisHit,fridayHit);
                    if(hit!=null)break;
                    have=0;
                }
            }
        }catch(Exception|LinkageError|OutOfMemoryError e){failed=current(token);}
        finally{
            java.util.Arrays.fill(pcm,(short)0);
            releaseMic();
            final CompanionLook detected=hit;
            final boolean error=failed;
            main.post(()->{
                worker=false;
                if(cancelled)return;
                if(!current(token)){
                    if(background)maybeListen();else terminate();
                    return;
                }
                listening=false;
                if(detected!=null&&SystemClock.elapsedRealtime()<=deadline){
                    if(unlocked()){summon(detected);return;}
                    if(background){
                        pendingLook=detected;
                        lockedHit.set(SystemClock.elapsedRealtime());
                        showStatus("Wake detected • unlock within 30 seconds to show the orb");
                        if(!cancelled)main.postDelayed(unlockExpired,WakeLatch.WAIT_MS);
                        return;
                    }
                }
                if(error)report("Wake listening ended","Android or the microphone stopped the detector. Open Friday to start again.");
                terminate();
            });
        }
    }

    private void checkPending(){
        if(cancelled||!lockedHit.pending())return;
        WakeLatch.Result result=lockedHit.check(SystemClock.elapsedRealtime(),unlocked());
        if(result==WakeLatch.Result.WAIT)return;
        main.removeCallbacks(unlockExpired);
        CompanionLook look=pendingLook;pendingLook=null;
        if(result==WakeLatch.Result.SUMMON&&look!=null)summon(look);else maybeListen();
    }

    private boolean holdCpu(){
        try{
            PowerManager power=getSystemService(PowerManager.class);
            if(power==null)return false;
            if(cpu==null){cpu=power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Jarvis:OptInWake");cpu.setReferenceCounted(false);}
            if(!cpu.isHeld())cpu.acquire();
            return true;
        }catch(RuntimeException denied){return false;}
    }

    private void releaseCpu(){
        if(cpu!=null)try{if(cpu.isHeld())cpu.release();}catch(RuntimeException ignored){}
    }

    private byte[] readModel() throws IOException {
        try (InputStream in = getAssets().open(MODEL)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(MODEL_BYTES);
            byte[] packet = new byte[32768];
            for (int n; (n=in.read(packet)) != -1;) {
                if (out.size() + n > MODEL_BYTES) throw new IOException("Unexpected model size");
                out.write(packet,0,n);
            }
            if (out.size()!=MODEL_BYTES) throw new IOException("Wake model is incomplete");
            return out.toByteArray();
        }
    }

    private AudioRecord openMic(int token) throws IOException {
        synchronized (micLock) {
            if(!current(token))return null;
            int min = AudioRecord.getMinBufferSize(LiveKitWakeword.RATE,
                AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) throw new IOException("Microphone format unavailable");
            mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, LiveKitWakeword.RATE,
                AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,12800));
            if (mic.getState()!=AudioRecord.STATE_INITIALIZED) throw new IOException("Microphone unavailable");
            mic.startRecording();
            if (mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING) throw new IOException("Microphone blocked");
            return mic;
        }
    }

    private void releaseMic() {
        synchronized (micLock) {
            AudioRecord old = mic;
            mic = null;
            if (old != null) {
                try { old.stop(); } catch (RuntimeException ignored) {}
                try { old.release(); } catch (RuntimeException ignored) {}
            }
        }
    }

    private boolean unlocked() {
        PowerManager power = getSystemService(PowerManager.class);
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        return power != null && power.isInteractive() && keyguard != null && !keyguard.isKeyguardLocked();
    }

    /** The normal tile path only summons the orb. No secondary recorder/voice session is requested. */
    private void summon(CompanionLook look) {
        listening = false;
        main.removeCallbacks(expire);
        handoff = true;handoffLook=look;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null)
                nm.notify(LISTENING_NOTICE, ongoing("Wake phrase detected • microphone off"));
            if (!Settings.canDrawOverlays(this) || !unlocked()) {
                finishHandoff(false,look);
                return;
            }
            ResultReceiver reply = new ResultReceiver(main) {
                @Override protected void onReceiveResult(int resultCode, Bundle data) {
                    finishHandoff(resultCode == Activity.RESULT_OK,look);
                }
            };
            startForegroundService(new Intent(this,PetService.class)
                .setAction(WakeJerryActivity.ACTION_WAKE).putExtra(WakeJerryActivity.EXTRA_REPLY,reply)
                .putExtra(WakeJerryActivity.EXTRA_LOOK,look.value));
            main.postDelayed(handoffTimeout,3000);
        } catch (RuntimeException ex) { finishHandoff(false,look); }
    }

    private void finishHandoff(boolean shown,CompanionLook look) {
        if (!handoff || cancelled) return;
        handoff=false;handoffLook=null;main.removeCallbacks(handoffTimeout);
        if(!shown&&look!=null)report(look.label+" wake detected","Android didn’t open it automatically. Tap here to show the matching appearance.",look);
        if(!background){terminate();return;}
        if(shown)pauseForOrb();
        else showStatus("Orb didn’t open • restarting wake listening");
        if(!cancelled){main.removeCallbacks(resume);main.postDelayed(resume,1500);}
    }

    private void terminate() {
        cancelled = true;
        listening = false;
        handoff = false;handoffLook=null;pendingLook=null;
        lockedHit.clear();
        releaseMic();releaseCpu();
        main.removeCallbacksAndMessages(null);
        if (receiverRegistered) {
            receiverRegistered = false;
            try { unregisterReceiver(screenOff); } catch (RuntimeException ignored) {}
        }
        if (active==this) active=null;
        try { stopForeground(STOP_FOREGROUND_REMOVE); } catch (RuntimeException ignored) {}
        stopSelf();
    }

    private Notification ongoing(String detail) {
        PendingIntent stop = PendingIntent.getService(this,824,
            new Intent(this,HeyJarvisService.class).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(background?"Friday background wake":"Friday wake trial")
            .setContentText(detail)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,background?"Stop listening":"Stop trial",stop).build())
            .build();
    }
    private void report(String title,String detail){report(title,detail,null);}
    private void report(String title, String detail,CompanionLook look) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null || !notifAllowed(nm)) return;
        try {
            Intent openIntent=WakeJerryActivity.launch(this);
            if(look!=null)openIntent.putExtra(WakeJerryActivity.EXTRA_LOOK,look.value);
            PendingIntent open = PendingIntent.getActivity(this,825,openIntent,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            nm.notify(RESULT_NOTICE,new Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle(title)
                .setContentText(detail).setStyle(new Notification.BigTextStyle().bigText(detail))
                .setContentIntent(open).setAutoCancel(true).build());
        } catch (RuntimeException ignored) {}
    }
    private static void createChannel(NotificationManager nm) {
        NotificationChannel ch = new NotificationChannel(CHANNEL,"Friday wake trial",NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Shows when the optional offline microphone trial is active and lets you stop it.");
        nm.createNotificationChannel(ch);
    }
    private static boolean notifAllowed(NotificationManager nm) {
        NotificationChannel ch = nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled() && ch != null && ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    @Override public void onDestroy() {
        cancelled = true;
        listening = false;
        if (active == this) active = null;
        releaseMic();releaseCpu();
        main.removeCallbacksAndMessages(null);
        if (receiverRegistered) {
            receiverRegistered=false;
            try { unregisterReceiver(screenOff); } catch (RuntimeException ignored) {}
        }
        super.onDestroy();
    }
}
