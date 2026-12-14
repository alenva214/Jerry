package com.jerry.pet;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Collections;
import java.util.Map;

/** Bounded, on-device single QR decoder. The result is untrusted text, never a command. */
final class ScreenshotQr {
    static final int MAX_SIDE=1280;
    private static final int MAX_TEXT=4096;
    private static final Map<DecodeHintType,Boolean> HINTS=Collections.singletonMap(DecodeHintType.TRY_HARDER,Boolean.TRUE);

    static String decode(int width,int height,int[] pixels){
        if(width<1||height<1||width>MAX_SIDE||height>MAX_SIDE||pixels==null||pixels.length!=width*height)return null;
        LuminanceSource source=new RGBLuminanceSource(width,height,pixels);
        String value=read(source);
        if(value==null)value=read(source.invert());
        return value==null||value.trim().isEmpty()||value.length()>MAX_TEXT?null:value;
    }
    private static String read(LuminanceSource source){
        try{return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)),HINTS).getText();}
        catch(ReaderException ignored){return null;}
    }
    private ScreenshotQr(){}
}
