/*
 * Stroke smoothing adapted from Android ApiDemos FingerPaint.java.
 * Copyright (C) 2007 The Android Open Source Project
 * Licensed under the Apache License, Version 2.0: https://www.apache.org/licenses/LICENSE-2.0
 * Adapted for image-relative paths, bounded overlay editing, undo, and bitmap export.
 */
package com.jerry.pet;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.function.Function;

/** In-memory drawing on one explicitly selected or consented screenshot. */
final class FloatingMarkup extends LinearLayout {
    private final Draw draw;
    private final TextView status;
    private final Runnable touch;
    private boolean saving;
    FloatingMarkup(Context c,Bitmap screenshot,Runnable touch,Runnable close,Function<Bitmap,Boolean> use){
        super(c);
        this.touch=touch;
        setOrientation(VERTICAL);setPadding(dp(4),dp(4),dp(4),dp(8));
        addView(text("Mark screenshot",20));
        addView(text("Draw on the image. Only a copy gets marked.",13));
        draw=new Draw(c,screenshot,touch);
        addView(draw,new LayoutParams(-1,dp(235)));
        status=text("Pen selected",13);addView(status);
        LinearLayout brushes=row();
        button(brushes,"Pen",()->{draw.highlight=false;status.setText("Pen selected");});
        button(brushes,"Highlight",()->{draw.highlight=true;status.setText("Highlight selected");});
        LinearLayout edits=row();
        button(edits,"Undo",()->{draw.undo();status.setText("Last mark removed");});
        button(edits,"Clear",()->{draw.clear();status.setText("Marks cleared");});
        button(this,"Use in floating chat",()->{
            Bitmap copy=draw.composite();
            if(copy==null){status.setText("Couldn’t prepare this image.");return;}
            if(!use.apply(copy)){copy.recycle();status.setText("Friday couldn’t attach this image. Try again.");}
        });
        if(Build.VERSION.SDK_INT>=29)button(this,"Save a copy",this::saveCopy);
        button(this,"Close editor",close);
    }
    void discard(){draw.release();}
    private void saveCopy(){
        if(Build.VERSION.SDK_INT<29||saving)return;
        Bitmap copy=draw.composite();
        if(copy==null){status.setText("Couldn’t prepare a copy.");return;}
        Context app=getContext().getApplicationContext();
        saving=true;status.setText("Saving a PNG copy…");
        new Thread(()->{
            boolean ok=false;
            try{ok=savePng(app.getContentResolver(),copy);}finally{copy.recycle();}
            final boolean saved=ok;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                saving=false;
                if(isAttachedToWindow())status.setText(saved?"Saved to Pictures / Friday.":"Couldn’t save the copy.");
                else if(saved)android.widget.Toast.makeText(app,"Saved to Pictures / Friday",android.widget.Toast.LENGTH_SHORT).show();
            });
        },"Friday save marked screenshot").start();
    }
    private static boolean savePng(ContentResolver store,Bitmap image){
        Uri item=null;boolean success=false;
        try{
            ContentValues values=new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME,"Friday-markup-"+System.currentTimeMillis()+".png");
            values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Friday");
            values.put(MediaStore.Images.Media.IS_PENDING,1);
            item=store.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            if(item==null)return false;
            try(OutputStream out=store.openOutputStream(item,"w")){
                if(out==null||!image.compress(Bitmap.CompressFormat.PNG,100,out))return false;
            }
            values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);
            success=store.update(item,values,null,null)==1;
            return success;
        }catch(Exception|OutOfMemoryError ignored){return false;}
        finally{if(!success&&item!=null)try{store.delete(item,null,null);}catch(RuntimeException ignored){}}
    }
    private LinearLayout row(){LinearLayout r=new LinearLayout(getContext());r.setOrientation(HORIZONTAL);addView(r);return r;}
    private void button(LinearLayout row,String label,Runnable action){
        Button b=new Button(getContext());b.setAllCaps(false);b.setText(label);
        row.addView(b,row==this?new LayoutParams(-1,-2):new LayoutParams(0,-2,1));
        b.setOnClickListener(v->{touch.run();action.run();});
    }
    private int dp(int n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    private TextView text(String s,int size){
        TextView v=new TextView(getContext());v.setText(s);v.setTextColor(0xffe9efff);v.setTextSize(size);return v;
    }

    private static final class Draw extends View {
        private static final int LIMIT=32, POINTS=512;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final ArrayList<Stroke> history=new ArrayList<>();
        private final Runnable touch;
        private Bitmap image;
        private Stroke active;
        private boolean highlight;
        Draw(Context context,Bitmap image,Runnable touch){
            super(context);this.image=image;this.touch=touch;
            setBackgroundColor(0xff101722);setContentDescription("Screenshot drawing area");
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        void undo(){if(!history.isEmpty())history.remove(history.size()-1);invalidate();}
        void clear(){history.clear();active=null;invalidate();}
        void release(){clear();if(image!=null)image.recycle();image=null;}
        @Override protected void onDetachedFromWindow(){release();super.onDetachedFromWindow();}
        private MarkupGeometry fit(){
            return image==null?null:MarkupGeometry.fit(getWidth(),getHeight(),image.getWidth(),image.getHeight());
        }
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);MarkupGeometry f=fit();if(f!=null)render(canvas,f,true);}
        Bitmap composite(){
            if(image==null||image.isRecycled())return null;
            Bitmap target=null;
            try{
                target=Bitmap.createBitmap(image.getWidth(),image.getHeight(),Bitmap.Config.ARGB_8888);
                render(new Canvas(target),MarkupGeometry.fit(target.getWidth(),target.getHeight(),target.getWidth(),target.getHeight()),false);
                return target;
            }catch(RuntimeException|OutOfMemoryError e){if(target!=null)target.recycle();return null;}
        }
        private void render(Canvas canvas,MarkupGeometry f,boolean preview){
            RectF area=new RectF(f.x,f.y,f.x+f.width,f.y+f.height);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffffff);
            canvas.drawBitmap(image,null,area,paint);
            int layer=canvas.save();canvas.clipRect(area);
            for(Stroke stroke:history)stroke.draw(canvas,paint,f);
            if(preview&&active!=null)active.draw(canvas,paint,f);
            canvas.restoreToCount(layer);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            MarkupGeometry f=fit();if(f==null)return false;
            float x=e.getX(),y=e.getY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    if(!f.contains(x,y)||history.size()>=LIMIT)return false;
                    touch.run();active=new Stroke(highlight);active.add(f.nx(x),f.ny(y));
                    getParent().requestDisallowInterceptTouchEvent(true);invalidate();return true;
                case MotionEvent.ACTION_MOVE:
                    if(active==null)return false;
                    touch.run();
                    for(int i=0;i<e.getHistorySize();i++)active.add(f.nx(e.getHistoricalX(i)),f.ny(e.getHistoricalY(i)));
                    active.add(f.nx(x),f.ny(y));invalidate();return true;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    active=null;getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
                case MotionEvent.ACTION_UP:
                    if(active!=null){active.add(f.nx(x),f.ny(y));history.add(active);active=null;performClick();}
                    getParent().requestDisallowInterceptTouchEvent(false);invalidate();return true;
                default:return active!=null;
            }
        }
        @Override public boolean performClick(){super.performClick();return true;}
        private static final class Stroke {
            private final boolean highlight;
            private final float[] pts=new float[2*POINTS];
            private int size;
            Stroke(boolean highlight){this.highlight=highlight;}
            void add(float x,float y){
                if(size>=pts.length)return;
                if(size>0&&Math.abs(x-pts[size-2])+Math.abs(y-pts[size-1])<.003f)return;
                pts[size++]=x;pts[size++]=y;
            }
            void draw(Canvas c,Paint p,MarkupGeometry f){
                float width=Math.max(1,Math.min(f.width,f.height)*(highlight?.048f:.018f));
                p.setColor(highlight?0x99ffca42:0xff00ddeb);p.setStrokeWidth(width);
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStyle(Paint.Style.STROKE);
                float px=f.x+pts[0]*f.width,py=f.y+pts[1]*f.height;
                if(size<=2){p.setStyle(Paint.Style.FILL);c.drawCircle(px,py,width*.5f,p);return;}
                Path path=new Path();path.moveTo(px,py);
                for(int i=2;i<size;i+=2){
                    float x=f.x+pts[i]*f.width,y=f.y+pts[i+1]*f.height;
                    path.quadTo(px,py,(px+x)*.5f,(py+y)*.5f);px=x;py=y;
                }
                path.lineTo(px,py);c.drawPath(path,p);
            }
        }
    }
}
