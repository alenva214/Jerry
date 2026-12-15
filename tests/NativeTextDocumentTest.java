package com.jerry.pet;
import java.io.*;
import java.nio.charset.StandardCharsets;
public final class NativeTextDocumentTest {
    public static void main(String[] args)throws Exception{
        byte[] b="Hello\nനമസ്കാരം\t".getBytes(StandardCharsets.UTF_8);
        if(!NativeTextDocument.preview(NativeTextDocument.read(new ByteArrayInputStream(b))).contains("Hello"))throw new AssertionError();
        reject(new byte[]{1});reject(new byte[]{(byte)0xff});reject(new byte[NativeTextDocument.LIMIT+1]);
        System.out.println("Document policy: bounded UTF-8 and malformed/binary rejection passed");
    }
    static void reject(byte[] b)throws Exception{
        try{NativeTextDocument.read(new ByteArrayInputStream(b));throw new AssertionError();}
        catch(IOException expected){}
    }
}
