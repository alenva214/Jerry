package com.jerry.pet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;
import java.util.function.Consumer;
import java.util.function.BooleanSupplier;

/** Fresh Android consent, one virtual display, and one visible frame. No disk writes here. */
final class OneShotScreen {
    static final class Frame {
        final Bitmap vision;
        final Bitmap original;
        Frame(Bitmap vision,Bitmap original){this.vision=vision;this.original=original;}
        void release(){if(vision!=null)vision.recycle();if(original!=null)original.recycle();}
    }
    private final Handler handler;
    private final boolean keepOriginal;
    private final Consumer<Frame> done;
    private final BooleanSupplier canCapture;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private CaptureDimensions dimensions;
    private int densityDpi;
    private boolean closed,fitsOriginal,regionReady,regionVisible;
    private final Runnable timeout=()->finish(null);

    OneShotScreen(Handler handler,boolean keepOriginal,BooleanSupplier canCapture,Consumer<Frame> done){
        this.handler=handler;this.keepOriginal=keepOriginal;this.canCapture=canCapture;this.done=done;
    }

    void start(Context context,WindowManager windows,Intent token){
        try{
            if(!canCapture.getAsBoolean()){finish(null);return;}
            DisplayMetrics metrics=new DisplayMetrics();
            windows.getDefaultDisplay().getRealMetrics(metrics);
            Rect bounds=Build.VERSION.SDK_INT>=30?windows.getMaximumWindowMetrics().getBounds()
                :new Rect(0,0,metrics.widthPixels,metrics.heightPixels);
            densityDpi=Math.max(1,context.getResources().getConfiguration().densityDpi);
            if(Build.VERSION.SDK_INT<34){
                regionReady=true;regionVisible=true;
            }
            projection=context.getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,token);
            if(projection==null){finish(null);return;}
            projection.registerCallback(new MediaProjection.Callback(){
                @Override public void onStop(){finish(null);}
                @Override public void onCapturedContentResize(int width,int height){
                    if(closed||display==null)return;
                    try{
                        CaptureDimensions target=CaptureDimensions.choose(width,height,keepOriginal);
                        if(target.width!=dimensions.width||target.height!=dimensions.height){
                            display.setSurface(null);
                            ImageReader superseded=reader;reader=null;
                            if(superseded!=null)superseded.close();
                            display.resize(target.width,target.height,densityDpi);
                            reader=newReader(target);
                            display.setSurface(reader.getSurface());
                        }
                        dimensions=target;fitsOriginal=target.original;regionReady=true;
                    }catch(RuntimeException|OutOfMemoryError e){finish(null);}
                }
                @Override public void onCapturedContentVisibilityChanged(boolean visible){
                    if(closed)return;
                    regionVisible=visible;
                }
            },handler);
            // On Android 14+, the initial output can represent the entire display even
            // when the user chose a single app. Wait for Android's actual region size
            // and visibility before accepting a frame; use a small initial surface.
            dimensions=CaptureDimensions.choose(bounds.width(),bounds.height(),keepOriginal&&regionReady);
            fitsOriginal=dimensions.original;
            reader=newReader(dimensions);
            display=projection.createVirtualDisplay("Jerry one-shot screenshot",dimensions.width,dimensions.height,
                densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
            if(display==null){finish(null);return;}
            handler.postDelayed(timeout,4500);
        }catch(RuntimeException|OutOfMemoryError e){finish(null);}
    }

    private ImageReader newReader(CaptureDimensions size){
        ImageReader next=ImageReader.newInstance(size.width,size.height,PixelFormat.RGBA_8888,2);
        try{next.setOnImageAvailableListener(this::accept,handler);return next;}
        catch(RuntimeException|OutOfMemoryError e){next.close();throw e;}
    }

    private void accept(ImageReader source){
        if(closed||source!=reader)return;
        if(!canCapture.getAsBoolean()){finish(null);return;}
        Bitmap pixels=null;
        try(Image image=source.acquireLatestImage()){
            if(image==null||!regionReady||!regionVisible||image.getWidth()!=dimensions.width
                    ||image.getHeight()!=dimensions.height)return;
            Rect crop=image.getCropRect();
            if(crop.left==0&&crop.top==0&&crop.width()==dimensions.width&&crop.height()==dimensions.height)
                pixels=pixels(image,dimensions.width,dimensions.height);
        }catch(RuntimeException|OutOfMemoryError e){
            if(pixels!=null)pixels.recycle();
            finish(null);return;
        }
        if(pixels==null){finish(null);return;}
        finish(makeFrame(pixels,keepOriginal&&fitsOriginal));
    }

    private static Bitmap pixels(Image image,int width,int height){
        Image.Plane plane=image.getPlanes()[0];
        ByteBuffer data=plane.getBuffer();
        int stride=plane.getRowStride(),pixel=plane.getPixelStride(),base=data.position();
        if(pixel!=4||stride<(long)width*4
                ||(long)base+(long)(height-1)*stride+(long)width*4>data.limit())return null;
        Bitmap out=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        try{
            if(stride==width*4){
                out.copyPixelsFromBuffer(data);
            }else{
                // ImageReader is allowed to align rows. Convert a row at a time to avoid
                // a second full-sized padded bitmap or reads past the last row.
                int[] row=new int[width];
                for(int y=0;y<height;y++){
                    int p=base+y*stride;
                    for(int x=0;x<width;x++,p+=4)
                        row[x]=((data.get(p+3)&255)<<24)|((data.get(p)&255)<<16)|((data.get(p+1)&255)<<8)|(data.get(p+2)&255);
                    out.setPixels(row,0,width,0,y,width,1);
                }
            }
            return out;
        }catch(RuntimeException|OutOfMemoryError e){out.recycle();throw e;}
    }

    private static Frame makeFrame(Bitmap source,boolean canSave){
        Bitmap voiceCopy=null;
        try{
            CaptureDimensions vision=CaptureDimensions.choose(source.getWidth(),source.getHeight(),false);
            voiceCopy=Bitmap.createScaledBitmap(source,vision.width,vision.height,true);
            // All-dark content may be a protected or not-yet-ready screen. Never archive
            // it as a successful original; vision can still explain the blank frame.
            if(canSave&&hasVisiblePixels(source)){
                if(voiceCopy==source){
                    Bitmap independent=source.copy(Bitmap.Config.ARGB_8888,false);
                    if(independent!=null)return new Frame(independent,source);
                }else return new Frame(voiceCopy,source);
            }
            if(voiceCopy!=source)source.recycle();
            return new Frame(voiceCopy,null);
        }catch(RuntimeException|OutOfMemoryError e){
            if(voiceCopy!=null&&voiceCopy!=source)voiceCopy.recycle();
            source.recycle();
            return null;
        }
    }

    private static boolean hasVisiblePixels(Bitmap image){
        int width=image.getWidth(),height=image.getHeight(),lit=0;
        for(int row=1;row<12;row++)for(int col=1;col<12;col++){
            int color=image.getPixel(Math.min(width-1,width*col/12),Math.min(height-1,height*row/12));
            if((color>>>24)>32&&(((color>>>16)&255)>16||((color>>>8)&255)>16||(color&255)>16)&&++lit>=2)return true;
        }
        return false;
    }

    void cancel(){finish(null);}
    private void finish(Frame frame){
        if(closed){if(frame!=null)frame.release();return;}
        closed=true;handler.removeCallbacks(timeout);
        if(display!=null)try{display.release();}catch(RuntimeException ignored){}
        if(reader!=null)try{reader.close();}catch(RuntimeException ignored){}
        if(projection!=null)try{projection.stop();}catch(RuntimeException ignored){}
        done.accept(frame);
    }
}

// Pure dimensions shared by the capture surface and reduced model copy.
final class CaptureDimensions {
    static final int VISION_EDGE=1280, ORIGINAL_EDGE=4096;
    static final long ORIGINAL_PIXELS=8_388_608L;
    final int width,height;
    final boolean original;
    private CaptureDimensions(int width,int height,boolean original){
        this.width=width;this.height=height;this.original=original;
    }
    static CaptureDimensions choose(int width,int height,boolean preserve){
        if(width<1||height<1)throw new IllegalArgumentException("empty capture dimensions");
        int longest=Math.max(width,height);
        if(preserve&&longest<=ORIGINAL_EDGE&&(long)width*height<=ORIGINAL_PIXELS)
            return new CaptureDimensions(width,height,true);
        double scale=Math.min(1.0,(double)VISION_EDGE/longest);
        return new CaptureDimensions(Math.max(1,(int)Math.round(width*scale)),
            Math.max(1,(int)Math.round(height*scale)),false);
    }
}
