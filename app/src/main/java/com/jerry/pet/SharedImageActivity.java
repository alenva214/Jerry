package com.jerry.pet;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.view.DragAndDropPermissions;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;

/** A user-reviewed, single-image Android share target and a real cross-window drop surface. */
public class SharedImageActivity extends Activity  implements ProfileScope.Owner {
    private CompanionLook look;
    @Override public CompanionLook profile(){return look==null?ProfileScope.selected(this):look;}

    private static final int PICK=82;
    private static final String DROP="com.jerry.pet.DROP_SHARED_IMAGE";
    private static final int BG=0xff10141b, PANEL=0xff202933, BORDER=0xff52616f, LIT=0xffe39652;
    private TextView status,zone,qrResult;
    private ImageView preview;
    private String expectedThread;
    private Button action,pick,scanQr,copyQr,mark;
    private String qrText;
    private Uri candidate,reviewedUri;
    private DragAndDropPermissions dropGrant;
    private Bitmap pending;
    private boolean busy;

    static Intent launchDrop(Context c){
        return new Intent(c,SharedImageActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value).setAction(DROP);
    }

    String floatingPickerChat(){return null;}

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        boolean floating=floatingPickerChat()!=null;
        boolean drop=!floating&&DROP.equals(getIntent().getAction());
        if(!floating&&!drop&&!Intent.ACTION_SEND.equals(getIntent().getAction())){finish();return;}
        build(drop,floating);
        if(floating){
            if(state==null)pickImage();
            else {
                @SuppressWarnings("deprecation")
                Uri selected=state.getParcelable("review_image");
                if(isContent(selected))review(selected);
            }
        }else if(!drop)prepareIncomingShare(getIntent());
    }

    private void build(boolean drop,boolean floating){
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(22),dp(26),dp(22),dp(20));scroll.addView(col);
        TextView title=text(drop?"Drop an image":floating?"Choose a screenshot or photo":"Share with Friday",26);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);col.addView(title);
        status=text(drop?"Open your gallery beside Friday in split screen. Drag a photo or screenshot from an app that supports image drag.":"Review the share before Friday uses it.",15);
        status.setPadding(0,dp(12),0,dp(16));col.addView(status);
        if(drop){
            zone=text("Drop one photo or screenshot here",17);
            zone.setContentDescription("Drop one image here");
            zone.setGravity(Gravity.CENTER);zone.setPadding(dp(12),dp(12),dp(12),dp(12));
            zone.setBackground(tile(false));zone.setOnDragListener(this::handleDrag);
            col.addView(zone,new LinearLayout.LayoutParams(-1,dp(145)));
        }
        preview=new ImageView(this);preview.setAdjustViewBounds(true);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setContentDescription("Shared image preview");preview.setVisibility(View.GONE);
        col.addView(preview,new LinearLayout.LayoutParams(-1,dp(180)));
        action=new Button(this);action.setAllCaps(false);action.setText("Preview image");
        action.setVisibility(View.GONE);action.setOnClickListener(v->{if(pending!=null)sendReviewed();else decodeReviewed();});col.addView(action);
        mark=new Button(this);mark.setAllCaps(false);mark.setText("Mark in floating Friday");
        mark.setVisibility(View.GONE);mark.setOnClickListener(v->openSharedMarkup());col.addView(mark);
        scanQr=new Button(this);scanQr.setAllCaps(false);scanQr.setText("Read QR code");
        scanQr.setVisibility(View.GONE);scanQr.setOnClickListener(v->scanQr());col.addView(scanQr);
        qrResult=text("",14);qrResult.setAutoLinkMask(0);qrResult.setLinksClickable(false);
        qrResult.setPadding(0,dp(8),0,dp(8));qrResult.setVisibility(View.GONE);col.addView(qrResult);
        copyQr=new Button(this);copyQr.setAllCaps(false);copyQr.setText("Copy QR text");
        copyQr.setVisibility(View.GONE);copyQr.setOnClickListener(v->copyQr());col.addView(copyQr);
        if(drop||floating){
            pick=new Button(this);pick.setAllCaps(false);pick.setText(floating?"Choose image":"Choose an image instead");
            pick.setOnClickListener(v->pickImage());col.addView(pick);
        }
        Button cancel=new Button(this);cancel.setText("Cancel");cancel.setAllCaps(false);cancel.setOnClickListener(v->finish());col.addView(cancel);
        setContentView(scroll);
    }

    @SuppressWarnings("deprecation")
    private void prepareIncomingShare(Intent intent){
        try{
            if(!SharedImagePolicy.imageMime(intent.getType())){error("Friday accepts one shared image.");return;}
            Uri stream=Build.VERSION.SDK_INT>=33?intent.getParcelableExtra(Intent.EXTRA_STREAM,Uri.class)
                :intent.getParcelableExtra(Intent.EXTRA_STREAM);
            ClipData clip=intent.getClipData();
            if(clip!=null){
                if(clip.getItemCount()!=1){error("Share just one image at a time.");return;}
                Uri clipUri=clip.getItemAt(0).getUri();
                if(stream!=null&&clipUri!=null&&!stream.equals(clipUri)){error("The share supplied conflicting images.");return;}
                if(stream==null)stream=clipUri;
            }
            if(!isContent(stream)){error("The share didn’t contain a readable picture.");return;}
            if(checkUriPermission(stream,android.os.Process.myPid(),android.os.Process.myUid(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION)!=PackageManager.PERMISSION_GRANTED){
                error("The source didn’t grant access to the image. Try its Share button or open Friday and choose the image.");return;
            }
            review(stream);
        }catch(RuntimeException e){error("This image share couldn’t be opened.");}
    }

    private boolean handleDrag(View view,DragEvent event){
        try {
            switch(event.getAction()){
                case DragEvent.ACTION_DRAG_STARTED:
                    return !busy&&hasImage(event.getClipDescription());
                case DragEvent.ACTION_DRAG_ENTERED:zone.setBackground(tile(true));return true;
                case DragEvent.ACTION_DRAG_EXITED:
                case DragEvent.ACTION_DRAG_ENDED:zone.setBackground(tile(false));return true;
                case DragEvent.ACTION_DROP:
                    if(busy)return false;
                    ClipData clip=event.getClipData();
                    if(clip==null||clip.getItemCount()!=1||!hasImage(clip.getDescription())){
                        error("Drop one image at a time.");return false;
                    }
                    Uri uri=clip.getItemAt(0).getUri();
                    if(!isContent(uri)){error("This source didn’t drag a readable image. Use Share or Choose image.");return false;}
                    DragAndDropPermissions granted=requestDragAndDropPermissions(event);
                    if(granted==null){error("The source didn’t grant access to the drop. Use Share or Choose image.");return false;}
                    discardPending();releaseGrant();dropGrant=granted;review(uri);return true;
                default:return true;
            }
        }catch(RuntimeException e){error("Couldn’t open that drop. Try Share or Choose image instead.");return false;}
    }

    private static boolean hasImage(ClipDescription types){
        if(types==null)return false;
        for(int i=0;i<types.getMimeTypeCount();i++)if(SharedImagePolicy.imageMime(types.getMimeType(i)))return true;
        return false;
    }
    private static boolean isContent(Uri uri){
        return uri!=null&&SharedImagePolicy.contentUri(uri.getScheme(),uri.getAuthority());
    }

    private void pickImage(){
        if(busy)return;
        if(Build.VERSION.SDK_INT>=33){
            try{
                startActivityForResult(new Intent(android.provider.MediaStore.ACTION_PICK_IMAGES).setType("image/*"),PICK);
                return;
            }catch(RuntimeException ignored){/* Use the system document picker if unavailable. */}
        }
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
            .addCategory(Intent.CATEGORY_OPENABLE),PICK);}
        catch(RuntimeException e){error("Android couldn’t open the image picker.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||busy)return;
        if(result!=RESULT_OK||data==null){
            if(floatingPickerChat()!=null&&candidate==null&&pending==null)finish();
            return;
        }
        if(!isContent(data.getData())){error("The picker didn’t return an image.");return;}
        discardPending();releaseGrant();review(data.getData());
    }

    private void review(Uri uri){
        candidate=uri;
        status.setText("One image is ready to preview. It stays on this phone.");
        action.setText("Preview image");action.setEnabled(true);action.setVisibility(View.VISIBLE);
    }

    private void decodeReviewed(){
        if(busy||candidate==null)return;
        String floating=floatingPickerChat();
        expectedThread=floating!=null?floating:PetService.activeChatId();
        final Uri imageUri=candidate;
        reviewedUri=candidate;candidate=null;busy=true;
        action.setEnabled(false);if(pick!=null)pick.setEnabled(false);
        status.setText("Reading the image on this phone…");
        Context app=getApplicationContext();
        new Thread(()->{
            Bitmap decoded=null;
            try{decoded=decode(app,imageUri);}
            catch(Exception|OutOfMemoryError ignored){}
            Bitmap image=decoded;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()){recycle(image);return;}
                busy=false;if(pick!=null)pick.setEnabled(true);
                if(image==null){error("Couldn’t read this image. Choose a supported image under 24 MB.");return;}
                pending=image;
                preview.setImageBitmap(image);preview.setVisibility(View.VISIBLE);
                if(expectedThread!=null&&!expectedThread.equals(PetService.activeChatId()))expectedThread=null;
                refreshAction();
                scanQr.setEnabled(true);scanQr.setVisibility(View.VISIBLE);
                action.setEnabled(true);action.setVisibility(View.VISIBLE);
            });
        },"Friday approved shared image").start();
    }

    private static Bitmap decode(Context c,Uri uri)throws IOException{
        String type=c.getContentResolver().getType(uri);
        if(type!=null&&!SharedImagePolicy.imageMime(type)&&!"application/octet-stream".equalsIgnoreCase(type))
            throw new IOException("Not an image");
        BitmapFactory.Options check=new BitmapFactory.Options();check.inJustDecodeBounds=true;
        try(InputStream in=open(c,uri)){BitmapFactory.decodeStream(in,null,check);}
        if(!SharedImagePolicy.imageMime(check.outMimeType)||!SharedImagePolicy.dimensions(check.outWidth,check.outHeight))
            throw new IOException("Invalid image");
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inSampleSize=SharedImagePolicy.sampleSize(check.outWidth,check.outHeight);
        options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        try(InputStream in=open(c,uri)){
            Bitmap image=BitmapFactory.decodeStream(in,null,options);
            if(image==null)throw new IOException("Image cannot be decoded");
            if(image.getWidth()>1280||image.getHeight()>1280){recycle(image);throw new IOException("Image too large");}
            return image;
        }
    }

    private static InputStream open(Context c,Uri uri)throws IOException{
        InputStream in=c.getContentResolver().openInputStream(uri);
        if(in==null)throw new IOException("No image available");
        return SharedImagePolicy.bounded(in,SharedImagePolicy.MAX_BYTES);
    }

    private void scanQr(){
        if(busy||pending==null)return;
        final int w=pending.getWidth(),h=pending.getHeight();
        final int[] pixels;
        try{
            pixels=new int[w*h];
            pending.getPixels(pixels,0,w,0,0,w,h);
        }catch(RuntimeException|OutOfMemoryError e){
            qrResult.setText("Couldn’t read this image. Try a smaller screenshot.");
            qrResult.setVisibility(View.VISIBLE);return;
        }
        busy=true;scanQr.setEnabled(false);action.setEnabled(false);if(pick!=null)pick.setEnabled(false);
        qrText=null;copyQr.setVisibility(View.GONE);
        qrResult.setText("Reading QR on this phone…");qrResult.setVisibility(View.VISIBLE);
        new Thread(()->{
            String value=null;
            try{value=ScreenshotQr.decode(w,h,pixels);}catch(RuntimeException|OutOfMemoryError ignored){}
            final String result=value;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                busy=false;scanQr.setEnabled(true);action.setEnabled(true);if(pick!=null)pick.setEnabled(true);
                qrText=result;
                qrResult.setText(result==null?"No readable QR code. Try a sharper image or crop closer.":
                    "QR contents. Links are not opened.\n\n"+result);
                copyQr.setVisibility(result==null?View.GONE:View.VISIBLE);
            });
        },"Friday local QR reader").start();
    }

    private void copyQr(){
        if(qrText==null||busy)return;
        try{
            ClipData clip=ClipData.newPlainText("QR contents",qrText);
            if(Build.VERSION.SDK_INT>=33){
                PersistableBundle extras=new PersistableBundle();
                extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true);
                clip.getDescription().setExtras(extras);
            }
            ClipboardManager clipboard=getSystemService(ClipboardManager.class);
            if(clipboard==null)throw new IllegalStateException();
            clipboard.setPrimaryClip(clip);
            if(Build.VERSION.SDK_INT<33)android.widget.Toast.makeText(this,"QR text copied",android.widget.Toast.LENGTH_SHORT).show();
        }catch(RuntimeException e){
            android.widget.Toast.makeText(this,"Couldn’t copy QR text",android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void openSharedMarkup(){
        if(busy||pending==null)return;
        PetService pet=PetService.active;
        if(pet!=null&&pet.openSharedMarkup(expectedThread,pending)){finish();return;}
        if(expectedThread!=null&&!expectedThread.equals(PetService.activeChatId()))expectedThread=null;
        mark.setVisibility(expectedThread==null?View.GONE:View.VISIBLE);
        status.setText(expectedThread==null?"Summon Friday first, then share the screenshot again.":
            "Friday is busy. Wait for the current action to finish, then try again.");
    }

    private void refreshAction(){
        boolean live=expectedThread!=null&&expectedThread.equals(PetService.activeChatId());
        mark.setVisibility(live?View.VISIBLE:View.GONE);
        status.setText(live?"Describe or mark this image in the current floating chat.":
            "The floating chat isn’t available. Open a new chat with this image attached and tap Send when ready.");
        action.setText(live?"Describe in floating chat":"Open manual chat with image");
    }
    private void sendReviewed(){
        if(busy||pending==null)return;
        if(!GemmaModel.installed(this)){
            status.setText("Import Gemma 4 E2B to describe the image. Read QR code works without a model.");
            return;
        }
        if(expectedThread==null){openManual();return;}
        PetService service=PetService.active;
        final Context destination=service==null?ProfileScope.pin(this):ProfileScope.pin(service);
        final String turn=reviewedUri!=null&&LocalChatMedia.enabled(destination)?LocalChatMedia.newTurn():null;
        if(service!=null&&expectedThread.equals(PetService.activeChatId())&&service.acceptSharedImage(expectedThread,pending,turn)){
            preview.setImageDrawable(null);pending=null;
            if(reviewedUri!=null&&LocalChatMedia.enabled(destination)){
                final String chat=expectedThread;final Uri uri=reviewedUri;
                final Context app=destination;
                busy=true;action.setEnabled(false);if(pick!=null)pick.setEnabled(false);
                status.setText("Saving the original in this chat…");
                new Thread(()->{
                    boolean saved=LocalChatMedia.saveSelected(app,chat,turn,uri);
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing())return;
                        if(!saved)android.widget.Toast.makeText(this,"Couldn’t save the original. The screenshot description still works.",android.widget.Toast.LENGTH_LONG).show();
                        finish();
                    });
                },"Friday save reviewed image").start();
            }else finish();
            return;
        }
        if(floatingPickerChat()!=null&&expectedThread.equals(PetService.activeChatId())){
            status.setText("Friday is busy. Wait for the current reply or recording, then try again.");
            return;
        }
        expectedThread=null;
        refreshAction();
    }
    private void openManual(){
        Bitmap image=pending;if(image==null)return;
        String thread;
        try{thread=ChatArchive.create(this,false);}
        catch(RuntimeException e){status.setText("Couldn’t create a chat. Free some storage and try again.");return;}
        preview.setImageDrawable(null);pending=null;
        String token=SharedImageDraft.stage(image);
        try{
            Intent i=ChatActivity.launch(this,thread).putExtra(SharedImageDraft.EXTRA,token);
            if(reviewedUri!=null){
                i.setClipData(ClipData.newRawUri("Pending chat image",reviewedUri));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            startActivity(i);finish();
        }catch(RuntimeException e){SharedImageDraft.discard(token);error("Couldn’t open the manual chat.");}
    }

    private void error(String message){
        discardPending();releaseGrant();
        status.setText(message);action.setVisibility(View.GONE);
    }
    private void releaseGrant(){
        if(dropGrant!=null)try{dropGrant.release();}catch(RuntimeException ignored){}
        dropGrant=null;
    }
    private void discardPending(){
        candidate=null;expectedThread=null;reviewedUri=null;qrText=null;
        if(mark!=null)mark.setVisibility(View.GONE);
        if(scanQr!=null)scanQr.setVisibility(View.GONE);
        if(qrResult!=null){qrResult.setText("");qrResult.setVisibility(View.GONE);}
        if(copyQr!=null)copyQr.setVisibility(View.GONE);
        if(preview!=null){preview.setImageDrawable(null);preview.setVisibility(View.GONE);}
        recycle(pending);pending=null;
    }
    private static void recycle(Bitmap image){if(image!=null&&!image.isRecycled())image.recycle();}
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        if(floatingPickerChat()!=null)state.putParcelable("review_image",candidate!=null?candidate:reviewedUri);
    }
    @Override protected void onDestroy(){discardPending();releaseGrant();super.onDestroy();}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String message,int sz){
        TextView t=new TextView(this);t.setText(message);t.setTextColor(Color.WHITE);t.setTextSize(sz);return t;
    }
    private GradientDrawable tile(boolean active){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(PANEL);bg.setStroke(dp(2),active?LIT:BORDER);bg.setCornerRadius(dp(18));return bg;
    }
}
