package com.jerry.pet;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Arrays;

/** One user-picked text file; one explicitly created copy. Neither source nor history is persisted. */
public final class NativeDocumentActivity extends Activity {
    private static final int OPEN=1,SAVE=2;
    private TextView status,text;
    private Button open,save;
    private byte[] bytes;
    private Uri source;
    private boolean busy;
    static Intent launch(Context c){return new Intent(c,NativeDocumentActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(24,24,24,24);
        status=new TextView(this);status.setText("Open a UTF-8 text document up to 256 KB. The original is read-only.");layout.addView(status);
        open=new Button(this);open.setText("Open document");open.setOnClickListener(v->choose(false));layout.addView(open);
        save=new Button(this);save.setText("Save a new copy as…");save.setEnabled(false);save.setOnClickListener(v->choose(true));layout.addView(save);
        ScrollView scroll=new ScrollView(this);text=new TextView(this);text.setTextIsSelectable(true);scroll.addView(text);
        layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
    }
    private void choose(boolean copy){
        if(busy||copy&&bytes==null)return;
        Intent i=new Intent(copy?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .setType(copy?"text/plain":"text/*").addCategory(Intent.CATEGORY_OPENABLE);
        if(copy)i.putExtra(Intent.EXTRA_TITLE,"Document copy.txt");
        try{startActivityForResult(i,copy?SAVE:OPEN);}
        catch(ActivityNotFoundException e){status.setText("Android’s document picker isn’t available.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(busy||result!=RESULT_OK||data==null)return;
        Uri uri=data.getData();
        if(uri==null||!"content".equals(uri.getScheme())||uri.getAuthority()==null)return;
        if(request==OPEN){read(uri);return;}
        if(request!=SAVE)return;
        if(bytes==null){status.setText("Open the original again before saving a new copy.");return;}
        if(uri.equals(source)){status.setText("That is the original. No file was changed.");return;}
        byte[] copy=bytes.clone();
        setBusy(true);status.setText("Saving a new copy…");
        new Thread(()->{
            boolean written=false;
            try{
                try(OutputStream out=getContentResolver().openOutputStream(uri,"wa")){
                    if(out==null)throw new IOException();
                    out.write(copy);out.flush();
                }
                written=true;
            }catch(IOException|RuntimeException ignored){}
            finally{Arrays.fill(copy,(byte)0);}
            boolean ok=written;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                setBusy(false);status.setText(ok?"Saved a new copy. The original is unchanged.":"Couldn’t save the copy. The original is unchanged.");
            });
        },"Document save-copy worker").start();
    }
    private void read(Uri uri){
        reset();setBusy(true);status.setText("Opening the selected document…");
        new Thread(()->{
            byte[] data=null;String shown=null;
            try(InputStream in=getContentResolver().openInputStream(uri)){
                data=NativeTextDocument.read(in);shown=NativeTextDocument.preview(data);
            }catch(IOException|RuntimeException ignored){}
            byte[] selected=data;String preview=shown;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()){if(selected!=null)Arrays.fill(selected,(byte)0);return;}
                bytes=selected;source=selected==null?null:uri;setBusy(false);
                text.setText(preview==null?"":preview);
                status.setText(preview==null?"Couldn’t open this file. Choose valid UTF-8 text under 256 KB.":"Read-only preview. Save a new copy if needed.");
            });
        },"Document preview worker").start();
    }
    private void setBusy(boolean value){busy=value;open.setEnabled(!value);save.setEnabled(!value&&bytes!=null);}
    private void reset(){if(bytes!=null)Arrays.fill(bytes,(byte)0);bytes=null;source=null;text.setText("");}
    @Override protected void onDestroy(){reset();super.onDestroy();}
}
