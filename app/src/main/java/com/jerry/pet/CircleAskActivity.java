package com.jerry.pet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Local region editor: only the chosen pixels reach the offline model. */
public final class CircleAskActivity extends Activity  implements ProfileScope.Owner {
    private CompanionLook look;
    @Override public CompanionLook profile(){return look==null?ProfileScope.selected(this):look;}

    private static final int PICK=84;
    private Bitmap source;
    private RegionView region;
    private EditText question;
    private TextView answer;
    private Button ask,photo,current;
    private CheckBox oval;
    private boolean busy;
    private int generation;
    static Intent launch(Context c){return new Intent(c,CircleAskActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(14),dp(12),dp(14),dp(12));setContentView(root);
        TextView title=new TextView(this);title.setText("Circle & Ask");title.setTextSize(24);root.addView(title);
        TextView note=new TextView(this);note.setText("Choose an image, drag a region, then ask. Only the selected pixels are sent to offline Gemma.");root.addView(note);
        LinearLayout choices=new LinearLayout(this);root.addView(choices);
        current=new Button(this);current.setText("Current capture");current.setOnClickListener(v->useCurrent());choices.addView(current,new LinearLayout.LayoutParams(0,-2,1));
        photo=new Button(this);photo.setText("Choose photo");photo.setOnClickListener(v->pick());choices.addView(photo,new LinearLayout.LayoutParams(0,-2,1));
        oval=new CheckBox(this);oval.setText("Oval selection");oval.setChecked(true);root.addView(oval);
        region=new RegionView();root.addView(region,new LinearLayout.LayoutParams(-1,0,1));
        oval.setOnCheckedChangeListener((b,checked)->region.invalidate());
        question=new EditText(this);question.setHint("What should Friday inspect?");question.setSingleLine(true);
        question.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(450)});root.addView(question);
        ask=new Button(this);ask.setText("Ask about selection");ask.setOnClickListener(v->submit());root.addView(ask);
        ScrollView result=new ScrollView(this);answer=new TextView(this);answer.setTextIsSelectable(true);answer.setPadding(dp(4),dp(4),dp(4),dp(4));
        result.addView(answer);root.addView(result,new LinearLayout.LayoutParams(-1,dp(94)));
        renderStatus("Choose your current capture or a photo.");
    }
    private void renderStatus(String text){answer.setText(text);ask.setEnabled(!busy&&source!=null);current.setEnabled(!busy);photo.setEnabled(!busy);oval.setEnabled(!busy);}
    private void useCurrent(){
        Bitmap candidate=ImageHold.snapshot(this);
        if(candidate==null){renderStatus("No current image. Choose a photo or take an approved capture first.");return;}
        supply(candidate);
    }
    private void pick(){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),PICK);}
        catch(RuntimeException e){renderStatus("This phone couldn’t open its photo picker.");}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();int token=++generation;busy=true;renderStatus("Opening photo…");
        Context app=ProfileScope.pin(this);
        new Thread(()->{
            Bitmap opened=null;
            try{opened=ImageHold.decode(app,uri);}catch(Exception|OutOfMemoryError ignored){}
            Bitmap candidate=opened;
            runOnUiThread(()->{
                if(token!=generation||isDestroyed()){if(candidate!=null)candidate.recycle();return;}
                busy=false;if(candidate==null)renderStatus("Couldn’t open the selected photo.");else supply(candidate);
            });
        },"Friday region image load").start();
    }
    private void supply(Bitmap image){
        if(source!=null)source.recycle();
        source=image;region.clearSelection();renderStatus("Drag across the part you want to ask about.");
    }
    private void submit(){
        if(busy||source==null)return;
        String text=question.getText().toString().trim();
        if(text.isEmpty()){renderStatus("Type a question first.");return;}
        if(!GemmaModel.installed(this)){renderStatus("Import Gemma 4 E2B first to ask about image regions.");return;}
        Bitmap crop=null;
        try{crop=region.crop();}catch(RuntimeException|OutOfMemoryError ignored){}
        if(crop==null){renderStatus("Drag a region at least a few pixels across.");return;}
        Bitmap selected=crop;Context app=ProfileScope.pin(this);int token=++generation;
        busy=true;renderStatus("Reading the selection offline…");
        new Thread(()->{
            String reply;
            try{reply=GemmaBrain.ask(app,"Look only at the selected image. Dark masking outside the oval is not part of its content. "+text,"",selected);}
            catch(Exception|LinkageError|OutOfMemoryError e){reply="Couldn’t analyze that region offline.";}
            finally{selected.recycle();}
            String output=reply==null||reply.trim().isEmpty()?"No reply from the offline model.":reply.trim();
            runOnUiThread(()->{if(token==generation&&!isDestroyed()){busy=false;renderStatus(output);}});
        },"Friday region question").start();
    }
    @Override protected void onDestroy(){generation++;if(source!=null)source.recycle();source=null;super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

    private final class RegionView extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final RectF image=new RectF(),box=new RectF();
        private float x0,y0,x1,y1;
        private boolean selected,dragging;
        RegionView(){super(CircleAskActivity.this);setContentDescription("Drag to select an image region.");}
        void clearSelection(){selected=false;dragging=false;invalidate();}
        private void fit(){
            if(source==null||getWidth()==0||getHeight()==0){image.setEmpty();return;}
            float s=Math.min((float)getWidth()/source.getWidth(),(float)getHeight()/source.getHeight());
            float w=source.getWidth()*s,h=source.getHeight()*s;
            image.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
        }
        private void bounds(){
            box.set(image.left+Math.min(x0,x1)*image.width(),image.top+Math.min(y0,y1)*image.height(),
                image.left+Math.max(x0,x1)*image.width(),image.top+Math.max(y0,y1)*image.height());
        }
        @Override protected void onDraw(Canvas c){
            c.drawColor(0xff19171d);fit();if(image.isEmpty())return;
            paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);c.drawBitmap(source,null,image,paint);
            if(selected||dragging){
                bounds();paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(0xffffce70);
                if(oval.isChecked())c.drawOval(box,paint);else c.drawRect(box,paint);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(busy||source==null)return false;
            fit();if(image.isEmpty())return false;
            float x=Math.max(0,Math.min(1,(e.getX()-image.left)/image.width()));
            float y=Math.max(0,Math.min(1,(e.getY()-image.top)/image.height()));
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(!image.contains(e.getX(),e.getY()))return false;
                    x0=x1=x;y0=y1=y;dragging=true;selected=false;break;
                case MotionEvent.ACTION_MOVE:
                    if(!dragging)return false;x1=x;y1=y;break;
                case MotionEvent.ACTION_UP:
                    if(!dragging)return false;x1=x;y1=y;dragging=false;selected=true;performClick();break;
                case MotionEvent.ACTION_CANCEL:clearSelection();return true;
                default:return true;
            }
            invalidate();return true;
        }
        @Override public boolean performClick(){return super.performClick();}
        Bitmap crop(){
            if(source==null||!selected)return null;
            int width=source.getWidth(),height=source.getHeight();
            int left=(int)Math.ceil(Math.min(x0,x1)*width),right=(int)Math.floor(Math.max(x0,x1)*width);
            int top=(int)Math.ceil(Math.min(y0,y1)*height),bottom=(int)Math.floor(Math.max(y0,y1)*height);
            int w=right-left,h=bottom-top;
            if(w<8||h<8)return null;
            // Always independent: even a deliberate full-image rectangle never recycles or
            // aliases the image currently being edited.
            Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            try{
                Canvas canvas=new Canvas(out);canvas.drawColor(Color.BLACK);
                RectF dst=new RectF(0,0,w,h);
                if(oval.isChecked()){
                    Path mask=new Path();mask.addOval(dst,Path.Direction.CW);canvas.clipPath(mask);
                }
                Paint noOutsideSampling=new Paint();
                canvas.drawBitmap(source,new Rect(left,top,right,bottom),dst,noOutsideSampling);
                return out;
            }catch(RuntimeException|OutOfMemoryError e){out.recycle();throw e;}
        }
    }
}
