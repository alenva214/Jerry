package com.jerry.pet;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;

final class NativeTextDocument {
    static final int LIMIT=256*1024;
    static byte[] read(InputStream in)throws IOException{
        if(in==null)throw new IOException();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];
        for(int n;(n=in.read(buffer))!=-1;){
            if(n==0||out.size()+n>LIMIT)throw new IOException("Document is too large.");
            out.write(buffer,0,n);
        }
        byte[] data=out.toByteArray();preview(data);return data;
    }
    static String preview(byte[] data)throws IOException{
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data)).toString();
        if(text.codePoints().anyMatch(c->Character.isISOControl(c)&&c!='\n'&&c!='\r'&&c!='\t'))throw new IOException("Not text");
        return text;
    }
    private NativeTextDocument(){}
}
