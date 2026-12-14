package com.jerry.pet;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class SharedImagePolicyTest {
    public static void main(String[] args)throws IOException{
        for(String good:new String[]{"image/png","image/jpeg","IMAGE/WEBP","image/*","image/vnd.microsoft.icon"})
            test(SharedImagePolicy.imageMime(good),"image MIME");
        for(String bad:new String[]{null,"image/","image/png;profile=x","video/mp4","text/plain","application/octet-stream","*/*"})
            test(!SharedImagePolicy.imageMime(bad),"non-image MIME");
        test(SharedImagePolicy.contentUri("content","gallery"),"granted content URI");
        test(!SharedImagePolicy.contentUri("file","gallery")&&!SharedImagePolicy.contentUri("https","remote")
            &&!SharedImagePolicy.contentUri("content",""),"reject other schemes");
        test(SharedImagePolicy.sampleSize(2560,1440)==2,"bounded resolution");
        test(SharedImagePolicy.sampleSize(1281,100)==2,"odd pixel limit");
        test(!SharedImagePolicy.dimensions(8192,8192)&&!SharedImagePolicy.dimensions(0,960),"invalid bounds");
        test(SharedImagePolicy.pickerKeepsChat("a","a",50,120_049),"bounded review keeps the same chat");
        test(!SharedImagePolicy.pickerKeepsChat("a","a",50,120_050),"review expires");
        test(!SharedImagePolicy.pickerKeepsChat("a","b",50,51),"new session is not pinned");
        test(!SharedImagePolicy.pickerKeepsChat(null,"a",50,51),"no active picker");
        test(!SharedImagePolicy.pickerKeepsChat("a","a",50,49),"reject reversed clock ordering");
        byte[] a=new byte[]{1,2,3,4};
        try(InputStream in=SharedImagePolicy.bounded(new ByteArrayInputStream(a),4)){
            test(in.read()==1&&in.skip(2)==2&&in.read()==4&&in.read()==-1,"ordinary stream and EOF");
        }
        try(InputStream in=SharedImagePolicy.bounded(new ByteArrayInputStream(a),2)){
            test(in.read()==1&&in.read()==2,"read until limit");
            blocked(in::read);
        }
        try(InputStream in=SharedImagePolicy.bounded(new ByteArrayInputStream(a),1)){
            blocked(()->in.read(new byte[4],0,4));
        }
        try(InputStream in=SharedImagePolicy.bounded(new ByteArrayInputStream(a),2)){
            blocked(()->in.skip(3));
        }
        System.out.println("Shared image policy: MIME, content-only URI, dimension and byte limits passed");
    }
    private interface IOCall { void call()throws IOException; }
    private static void blocked(IOCall f){try{f.call();throw new AssertionError("byte limit");}catch(IOException expected){}}
    private static void test(boolean x,String comment){if(!x)throw new AssertionError(comment);}
}
