package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputFilter;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Explicit camera capture and review; inference never uses network or chat storage. */
public final class CameraAskActivity extends Activity implements ProfileScope.Owner {
    private static final int CAMERA_PERMISSION=72, TAKE_PHOTO=73, EDGE=1280;
    private static final String SUFFIX=".camera";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private CompanionLook look;
    private Button capture, analyze;
    private ImageView preview;
    private EditText question;
    private TextView status;
    private volatile boolean closed;
    private File pending;
    private Bitmap photo;
    private boolean busy;
    static Intent launch(Context c){
        return new Intent(c,CameraAskActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);
    }
    @Override public CompanionLook profile(){return look;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());
        ChatPalette palette=ChatPalette.of(this);
        getWindow().setStatusBarColor(palette.canvas);getWindow().setNavigationBarColor(palette.canvas);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(palette.canvas);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(18*getResources().getDisplayMetrics().density);
        box.setPadding(pad,pad,pad,pad);scroll.addView(box);setContentView(scroll);
        TextView title=new TextView(this);title.setText("Ask "+look.nameForUser()+" about a photo");title.setTextSize(22);title.setTextColor(palette.accent);box.addView(title);
        TextView info=new TextView(this);info.setText("Take a photo in Android’s camera, then review it before asking. Friday uses local Gemma and does not add this photo to chat history.");info.setTextColor(palette.muted);box.addView(info);
        capture=new Button(this);capture.setText("Open camera");capture.setMinHeight(Math.round(48*getResources().getDisplayMetrics().density));box.addView(capture);
        preview=new ImageView(this);preview.setContentDescription("Photo to review");preview.setAdjustViewBounds(true);
        preview.setMaxHeight(Math.round(260*getResources().getDisplayMetrics().density));box.addView(preview);
        question=new EditText(this);question.setHint("What should I look for? (optional)");question.setSaveEnabled(false);question.setTextColor(palette.text);question.setHintTextColor(palette.muted);
        question.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        question.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});box.addView(question);
        analyze=new Button(this);analyze.setText("Analyze photo offline");analyze.setMinHeight(Math.round(48*getResources().getDisplayMetrics().density));box.addView(analyze);
        status=new TextView(this);status.setTextIsSelectable(true);status.setTextColor(palette.text);box.addView(status);
        capture.setOnClickListener(v->openCamera());
        analyze.setOnClickListener(v->analyzePhoto());
        if(state!=null){
            String name=state.getString("pending");
            if(name!=null&&name.matches("photo[0-9]+"+java.util.regex.Pattern.quote(SUFFIX))){
                pending=new File(folder(),name);busy=true;
            }
        }
        buttons();
    }
    private File folder(){return new File(getCacheDir(),"camera-review");}
    private void buttons(){capture.setEnabled(!busy);analyze.setEnabled(!busy&&photo!=null);}
    private void openCamera(){
        if(busy)return;
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION);return;
        }
        startCamera();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request!=CAMERA_PERMISSION)return;
        if(results.length==1&&results[0]==PackageManager.PERMISSION_GRANTED)startCamera();
        else status.setText("Camera access was not granted. You can still choose an existing image from Tools.");
    }
    private Uri uri(File file){return FileProvider.getUriForFile(this,getPackageName()+".camera-review",file);}
    private void startCamera(){
        if(busy||isFinishing())return;
        try{
            File dir=folder();
            if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
            File[] old=dir.listFiles();
            if(old!=null)for(File f:old)
                if(f.getName().endsWith(SUFFIX)&&System.currentTimeMillis()-f.lastModified()>3600000L)f.delete();
            pending=File.createTempFile("photo",SUFFIX,dir);
            Uri uri=uri(pending);
            Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,uri)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("Photo",uri));
            busy=true;buttons();startActivityForResult(intent,TAKE_PHOTO);
        }catch(IOException|RuntimeException failure){
            clearPending();busy=false;buttons();status.setText("Couldn’t open Android’s camera.");
        }
    }
    private void clearPending(){
        File f=pending;pending=null;
        if(f!=null){revoke(f);f.delete();}
    }
    private void revoke(File f){
        try{revokeUriPermission(uri(f),Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);}
        catch(RuntimeException ignored){}
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);if(pending!=null)state.putString("pending",pending.getName());
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=TAKE_PHOTO)return;
        File f=pending;pending=null;
        if(f==null){busy=false;buttons();return;}
        revoke(f);
        if(result!=RESULT_OK){f.delete();busy=false;buttons();status.setText("No new photo taken.");return;}
        status.setText("Preparing photo…");
        worker.execute(()->{
            Bitmap img=null;
            try{img=decode(f);}catch(IOException|RuntimeException|OutOfMemoryError ignored){}
            finally{f.delete();}
            Bitmap decoded=img;
            runOnUiThread(()->{
                if(closed){if(decoded!=null)decoded.recycle();return;}
                busy=false;
                if(decoded==null)status.setText("Couldn’t read the camera photo.");
                else{
                    Bitmap old=photo;photo=decoded;preview.setImageBitmap(photo);
                    if(old!=null)old.recycle();
                    status.setText("Photo ready. Tap Analyze photo offline when you’re happy with it.");
                }
                buttons();
            });
        });
    }
    private static Bitmap decode(File f)throws IOException{
        if(f.length()==0||f.length()>32L*1024*1024)return null;
        if(Build.VERSION.SDK_INT>=28)return ImageDecoder.decodeBitmap(ImageDecoder.createSource(f),(d,info,s)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            double factor=Math.min(1,EDGE/(double)Math.max(w,h));
            d.setTargetSize(Math.max(1,(int)(w*factor)),Math.max(1,(int)(h*factor)));
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(f.getPath(),opts);opts.inJustDecodeBounds=false;opts.inSampleSize=1;
        while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>EDGE)opts.inSampleSize*=2;
        return BitmapFactory.decodeFile(f.getPath(),opts);
    }
    private void analyzePhoto(){
        if(busy||photo==null)return;
        if(!GemmaModel.installed(this)){status.setText("Import Gemma in Dashboard before analyzing.");return;}
        String asked=question.getText().toString().trim();
        String request=asked.isEmpty()?"Describe what is visible in this photo. Mention any important text you can read.":"Answer this question about the visible photo: "+asked;
        Context scope=ProfileScope.pin(this);
        Bitmap input=photo;
        busy=true;buttons();status.setText("Analyzing on this phone…");
        worker.execute(()->{
            String answer=null;
            try{answer=GemmaBrain.ask(scope,request,"",input);}
            catch(Exception|LinkageError|OutOfMemoryError ignored){}
            String result=answer;
            runOnUiThread(()->{
                if(closed)return;
                busy=false;buttons();
                status.setText(result==null||result.trim().isEmpty()?"Gemma couldn’t analyze the photo. Check your vision-capable model.":result.trim());
            });
        });
    }
    @Override protected void onDestroy(){
        closed=true;
        if(!isChangingConfigurations())clearPending();
        // Do not recycle a bitmap a local model call may still be reading.
        photo=null;worker.shutdown();super.onDestroy();
    }
}
