package com.jerry.pet;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.accessibilityservice.MagnificationConfig;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** User-defined, manually confirmed, one tap. Uses only window metadata, not nodes/text. */
public final class PointTapService extends AccessibilityService {
    private static PointTapService active;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable expires=()->finish("Tap canceled: approval expired.");
    private WindowManager windows;
    private View review;
    private Request pending,queued;
    private String appPackage="";
    private int appWindow=-1;
    private long observedAt;
    private boolean reducingOwnEvents;
    private long queueGeneration;

    private static final class Request {
        final TapPoint point;
        final String pkg;
        final int id,rotation,width,height;
        final Consumer<String> result;
        boolean approved;
        Request(TapPoint point,String pkg,int id,int rotation,int width,int height,Consumer<String> result){
            this.point=point;this.pkg=pkg;this.id=id;this.rotation=rotation;this.width=width;this.height=height;this.result=result;
        }
    }

    @Override protected void onServiceConnected(){
        super.onServiceConnected();
        windows=getSystemService(WindowManager.class);active=this;
    }

    /** Call from Jerry UI's main thread, after closing its foreground/chat UI. */
    static void request(TapPoint point,Runnable suspendPet,Consumer<String> result){
        PointTapService service=active;
        if(Build.VERSION.SDK_INT<30){result.accept("Exact-point taps require Android 11 or newer.");return;}
        if(service==null){result.accept("Set up exact-point taps in Friday, then enable the optional service in Android Accessibility settings.");return;}
        if(service.pending!=null||service.queued!=null){result.accept("A tap is already waiting for approval.");return;}
        Request candidate=service.candidate(point,result);
        if(candidate==null)return;
        long token=++service.queueGeneration;
        service.queued=candidate;
        suspendPet.run();
        service.ui.postDelayed(()->{
            if(service.queued!=candidate)return;
            service.queued=null;
            if(active==service&&token==service.queueGeneration&&service.pending==null)service.review(candidate);
            else result.accept("Exact-point tap unavailable.");
        },420);
    }

    static void cancelPending(){
        PointTapService service=active;
        if(service!=null){service.queueGeneration++;service.abortQueue("Tap canceled.");service.finish(null);}
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(event==null)return;
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED){
            // Keyboard and transient overlays can emit state events without changing the target app.
            if(Build.VERSION.SDK_INT<30||!isApplicationWindow(event.getWindowId()))return;
            CharSequence packageName=event.getPackageName();
            if(packageName==null){
                if(pending!=null)finish("Tap canceled: the target window changed.");
                appPackage="";appWindow=-1;observedAt=0;return;
            }
            String pkg=packageName.toString();
            // Our non-focusable review overlay does not become the reviewed app.
            if(pkg.equals(getPackageName())&&(reducingOwnEvents||!appPackage.isEmpty()))return;
            int id=event.getWindowId();
            if(pending!=null&&(!pending.pkg.equals(pkg)||pending.id!=id)){
                finish("Tap canceled: the target window changed.");
            }
            appPackage=pkg;appWindow=id;observedAt=SystemClock.uptimeMillis();
        }
    }
    private boolean isApplicationWindow(int id){
        if(id<0)return false;
        try{
            List<AccessibilityWindowInfo> inventory=getWindowsOnAllDisplays().get(Display.DEFAULT_DISPLAY);
            if(inventory==null)return false;
            try{
                for(AccessibilityWindowInfo item:inventory)
                    if(item.getId()==id)return item.getType()==AccessibilityWindowInfo.TYPE_APPLICATION;
                return false;
            }finally{for(AccessibilityWindowInfo item:inventory)item.recycle();}
        }catch(RuntimeException e){return false;}
    }
    @Override public void onInterrupt(){abortQueue("Tap canceled.");finish("Tap canceled.");}
    @Override public boolean onUnbind(Intent intent){deactivate();return super.onUnbind(intent);}
    @Override public void onDestroy(){deactivate();super.onDestroy();}
    private void deactivate(){
        if(active==this)active=null;
        abortQueue("Tap canceled: access was disabled.");
        finish("Tap canceled: access was disabled.");
        ui.removeCallbacksAndMessages(null);
        appPackage="";appWindow=-1;observedAt=0;
    }

    private Request candidate(TapPoint point,Consumer<String> result){
        String pkg=PointTapSetupActivity.allowed(this);
        if(!PointTapSetupActivity.eligible(this,pkg)){result.accept("Choose one eligible app in Friday’s exact-point settings first.");return null;}
        if(!pkg.equals(appPackage)||appWindow<0||SystemClock.uptimeMillis()-observedAt<200){
            result.accept("Open the approved app, wait for it to settle, then try again.");return null;
        }
        try {
            Rect bounds=windows.getMaximumWindowMetrics().getBounds();
            Request candidate=new Request(point,pkg,appWindow,windows.getDefaultDisplay().getRotation(),bounds.width(),bounds.height(),result);
            if(!valid(candidate,0)){result.accept("The point isn’t in a safe area of the approved app.");return null;}
            return candidate;
        }catch(RuntimeException e){result.accept("Friday couldn’t verify the target app.");return null;}
    }
    private void review(Request candidate){
        try{
            if(!valid(candidate,1)){candidate.result.accept("Tap canceled: the approved app isn’t active.");return;}
            pending=candidate;
            showReview(candidate);
            ui.postDelayed(expires,15_000);
        }catch(RuntimeException e){
            if(pending!=null)finish("Friday couldn’t display the tap approval.");
            else candidate.result.accept("Friday couldn’t verify the target app.");
        }
    }

    // Stage 0 verifies the underlying app while Jerry's own chat may still have focus.
    // Stage 1 requires focus and stage 2 additionally requires the tap point to be uncovered.
    private boolean valid(Request request,int stage){
        String allowed=PointTapSetupActivity.allowed(this);
        if(!request.pkg.equals(allowed)||!request.pkg.equals(appPackage)||request.id!=appWindow||
            !PointTapSetupActivity.eligible(this,allowed))return false;
        KeyguardManager keyguard=getSystemService(KeyguardManager.class);
        PowerManager power=getSystemService(PowerManager.class);
        if(keyguard==null||keyguard.isKeyguardLocked()||power==null||!power.isInteractive())return false;
        AccessibilityManager access=getSystemService(AccessibilityManager.class);
        if(access==null||access.isTouchExplorationEnabled())return false;
        float scale;
        if(Build.VERSION.SDK_INT>=33){
            MagnificationConfig mag=getMagnificationController().getMagnificationConfig();
            scale=mag==null?1f:mag.getScale();
        }else scale=getMagnificationController().getScale();
        if(scale>1.01f)return false;
        WindowMetrics metrics=windows.getMaximumWindowMetrics();
        Rect bounds=metrics.getBounds();
        Insets bars=metrics.getWindowInsets().getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
        if(bounds.width()!=request.width||bounds.height()!=request.height||
           windows.getDefaultDisplay().getRotation()!=request.rotation||
           !request.point.inside(bars.left,bars.top,bounds.width()-bars.right,bounds.height()-bars.bottom))return false;
        List<AccessibilityWindowInfo> inventory=getWindowsOnAllDisplays().get(Display.DEFAULT_DISPLAY);
        if(inventory==null||inventory.isEmpty())return false;
        try{
            AccessibilityWindowInfo target=null;int appCount=0;
            for(AccessibilityWindowInfo item:inventory){
                if(item.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION)continue;
                appCount++;
                if(item.getId()==request.id)target=item;
            }
            if(appCount!=1||target==null||(stage!=0&&(!target.isActive()||!target.isFocused())))return false;
            Region destination=new Region();target.getRegionInScreen(destination);
            if(!destination.contains(request.point.x,request.point.y))return false;
            if(stage==0)return true;
            for(AccessibilityWindowInfo item:inventory){
                if(item.getId()==request.id||item.getLayer()<=target.getLayer())continue;
                if(item.getType()==AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY&&stage==1)continue;
                Region area=new Region();item.getRegionInScreen(area);
                if(area.contains(request.point.x,request.point.y))return false;
            }
            return true;
        }finally{for(AccessibilityWindowInfo item:inventory)item.recycle();}
    }

    private void showReview(Request request){
        FrameLayout layer=new FrameLayout(this);
        layer.setBackgroundColor(0x55000000);layer.setClickable(true);
        View marker=new View(this){
            @Override public void onDraw(Canvas canvas){
                int[] location=new int[2];getLocationOnScreen(location);
                float x=request.point.x-location[0],y=request.point.y-location[1];
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(0xffffbb55);p.setStrokeWidth(dp(3));p.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(x,y,dp(12),p);
                canvas.drawLine(x-dp(19),y,x+dp(19),y,p);
                canvas.drawLine(x,y-dp(19),x,y+dp(19),p);
            }
        };
        layer.addView(marker,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(12),dp(16),dp(10));card.setBackgroundColor(0xff242329);
        TextView question=new TextView(this);question.setTextColor(Color.WHITE);question.setTextSize(17);
        question.setText("Tap once at x "+request.point.x+", y "+request.point.y+" in "+PointTapSetupActivity.name(this,request.pkg)+"?");
        card.addView(question);
        TextView scope=new TextView(this);scope.setTextColor(0xffe4d7ca);
        scope.setText("Verify the marked point. Only this tap will run.");card.addView(scope);
        LinearLayout controls=new LinearLayout(this);
        Button approve=new Button(this);approve.setText("Tap once");approve.setFilterTouchesWhenObscured(true);
        approve.setOnTouchListener((v,e)->(e.getFlags()&MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED)!=0);
        approve.setOnClickListener(v->confirm(request));controls.addView(approve);
        Button cancel=new Button(this);cancel.setText("Cancel");
        cancel.setOnClickListener(v->finish("Tap canceled."));controls.addView(cancel);
        card.addView(controls);
        int side=request.point.y<request.height/2?Gravity.BOTTOM:Gravity.TOP;
        FrameLayout.LayoutParams cardPosition=new FrameLayout.LayoutParams(-1,-2,side);
        int pad=dp(22);cardPosition.setMargins(pad,dp(36),pad,dp(42));
        layer.addView(card,cardPosition);
        WindowManager.LayoutParams layout=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_SECURE,
            PixelFormat.TRANSLUCENT);
        review=layer;
        reducingOwnEvents=true;
        windows.addView(layer,layout);
    }

    private void confirm(Request request){
        if(pending!=request||request.approved)return;
        try{
            if(!valid(request,1)){finish("Tap canceled: the target window changed.");return;}
            request.approved=true;
            removeReview();
            ui.removeCallbacks(expires);
            ui.postDelayed(()->dispatch(request),120);
        }catch(RuntimeException e){finish("Tap canceled: the target window couldn’t be checked.");}
    }
    private void dispatch(Request request){
        if(pending!=request)return;
        try{
            if(!valid(request,2)){finish("Tap canceled: another window may cover the point.");return;}
            Path path=new Path();path.moveTo(request.point.x,request.point.y);
            GestureDescription gesture=new GestureDescription.Builder().setDisplayId(Display.DEFAULT_DISPLAY)
                .addStroke(new GestureDescription.StrokeDescription(path,0,45)).build();
            boolean sent=dispatchGesture(gesture,new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription gesture){if(pending==request)finish("Tapped the approved point.");}
                @Override public void onCancelled(GestureDescription gesture){if(pending==request)finish("Android canceled the tap.");}
            },ui);
            if(!sent)finish("Android did not accept the tap.");
            else ui.postDelayed(()->{if(pending==request)finish("Android did not report the tap result.");},2000);
        }catch(RuntimeException e){finish("Android couldn’t dispatch the tap.");}
    }
    private void removeReview(){
        if(review!=null){try{windows.removeViewImmediate(review);}catch(RuntimeException ignored){}review=null;}
    }
    private void abortQueue(String status){
        Request item=queued;queued=null;if(item!=null)item.result.accept(status);
    }
    private void finish(String status){
        Request previous=pending;pending=null;
        ui.removeCallbacks(expires);removeReview();reducingOwnEvents=false;
        if(previous!=null)previous.result.accept(status==null?"Tap canceled.":status);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
