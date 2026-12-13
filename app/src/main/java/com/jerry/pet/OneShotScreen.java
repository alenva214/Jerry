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
import java.util.function.Consumer;

/** Captures one frame after a fresh Android consent prompt; never writes it to disk. */
final class OneShotScreen {
    private final Handler handler;
    private final Consumer<Bitmap> done;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private boolean closed;
    private final Runnable timeout = () -> finish(null);

    OneShotScreen(Handler handler, Consumer<Bitmap> done) {
        this.handler = handler;
        this.done = done;
    }

    void start(Context context, WindowManager windows, Intent token) {
        try {
            DisplayMetrics metrics = new DisplayMetrics();
            windows.getDefaultDisplay().getRealMetrics(metrics);
            Rect bounds = Build.VERSION.SDK_INT >= 30
                ? windows.getMaximumWindowMetrics().getBounds()
                : new Rect(0, 0, metrics.widthPixels, metrics.heightPixels);
            float scale=Math.min(1f,1280f/Math.max(bounds.width(),bounds.height()));
            int width=Math.max(1,Math.round(bounds.width()*scale));
            int height=Math.max(1,Math.round(bounds.height()*scale));
            projection = context.getSystemService(MediaProjectionManager.class)
                .getMediaProjection(Activity.RESULT_OK, token);
            if (projection == null) { finish(null); return; }
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { finish(null); }
            }, handler);
            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);
            reader.setOnImageAvailableListener(source -> {
                Bitmap result = null;
                try (Image image = source.acquireLatestImage()) {
                    if (image == null) return;
                    Image.Plane plane = image.getPlanes()[0];
                    int strideWidth = plane.getRowStride() / plane.getPixelStride();
                    Bitmap padded = Bitmap.createBitmap(strideWidth, height, Bitmap.Config.ARGB_8888);
                    try {
                        padded.copyPixelsFromBuffer(plane.getBuffer());
                        result = Bitmap.createBitmap(padded, 0, 0, width, height);
                    } finally {
                        if (result != padded) padded.recycle();
                    }
                } catch (RuntimeException | OutOfMemoryError ignored) { }
                finish(result);
            }, handler);
            display = projection.createVirtualDisplay("Jerry one-shot screenshot", width, height,
                metrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, handler);
            if (display == null) { finish(null); return; }
            handler.postDelayed(timeout, 4500);
        } catch (RuntimeException e) {
            finish(null);
        }
    }

    void cancel() { finish(null); }

    private void finish(Bitmap bitmap) {
        if (closed) { if(bitmap!=null)bitmap.recycle(); return; }
        closed = true;
        handler.removeCallbacks(timeout);
        if (display != null)try{display.release();}catch(RuntimeException ignored){}
        if (reader != null)try{reader.close();}catch(RuntimeException ignored){}
        if (projection != null)try{projection.stop();}catch(RuntimeException ignored){}
        done.accept(bitmap);
    }
}
