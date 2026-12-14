package com.jerry.pet;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Arrays;

public final class ScreenshotQrTest {
    public static void main(String[] args)throws Exception{
        int w=440,h=300;
        String sample="https://example.com/emo?qr=review-only";
        BitMatrix bits=new QRCodeWriter().encode(sample,BarcodeFormat.QR_CODE,w,h);
        int[] pixels=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)pixels[y*w+x]=bits.get(x,y)?0xff000000:0xffffffff;
        equal(sample,ScreenshotQr.decode(w,h,pixels),"ordinary QR content");
        for(int i=0;i<pixels.length;i++)pixels[i]^=0x00ffffff;
        equal(sample,ScreenshotQr.decode(w,h,pixels),"inverted QR content");
        Arrays.fill(pixels,0xffffffff);
        equal(null,ScreenshotQr.decode(w,h,pixels),"blank image");
        equal(null,ScreenshotQr.decode(w,h,new int[2]),"wrong pixel count");
        equal(null,ScreenshotQr.decode(1281,50,new int[0]),"bounded size");
        int size=320;
        int[] ticket=new int[size*size];
        BitMatrix wifi=new QRCodeWriter().encode("WIFI:T:WPA;S:Demo;P:not-a-real-password;;",BarcodeFormat.QR_CODE,size,size);
        for(int y=0;y<size;y++)for(int x=0;x<size;x++)ticket[y*size+x]=wifi.get(x,y)?0xff000000:0xffffffff;
        equal("WIFI:T:WPA;S:Demo;P:not-a-real-password;;",ScreenshotQr.decode(size,size,ticket),"Wi-Fi data stays text");
        System.out.println("Screenshot QR: regular, inverted, blank, bounded sizes, and plain content passed");
    }
    private static void equal(String expected,String found,String context){
        if(!java.util.Objects.equals(expected,found))throw new AssertionError(context);
    }
}
