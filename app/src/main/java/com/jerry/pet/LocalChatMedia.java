package com.jerry.pet;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Optional originals: app-private and excluded from backups; no uploader or content provider. */
final class LocalChatMedia {
    static final String KEY="save_chat_originals";
    static final long TOTAL_LIMIT=512L*1024*1024, IMAGE_LIMIT=32L*1024*1024;
    static final int PIXEL_LIMIT=12_000_000;
    private static final Object MUTEX=new Object();
    private static final ExecutorService background=Executors.newSingleThreadExecutor(r->new Thread(r,"Friday private chat media"));
    private static final String ENTRY="(voice|screen|image)_[0-9]{13}_[a-f0-9-]{36}\\.(wav|png|img)";
    private static final String THREAD="[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}";

    static final class Entry {
        final File file;
        final boolean audio;
        final String kind,turn;
        final long time;
        Entry(File file){
            this.file=file;
            String[] parts=file.getName().split("_",3);
            audio="voice".equals(parts[0]);
            kind=audio?"Voice recording":"screen".equals(parts[0])?"Screenshot":"Shared image";
            time=Long.parseLong(parts[1]);turn=parts[2].substring(0,parts[2].lastIndexOf('.'));
        }
    }
    static boolean enabled(Context c){return ProfileScope.prefs(c).getBoolean(KEY,false);}

    static String newTurn(){return UUID.randomUUID().toString();}
    static boolean saveVoice(Context c,String id,String turn,short[] pcm,int count,int rate){
        return save(c,id,turn,"voice","wav",4L*1024*1024,out->RawChatWav.write(out,pcm,count,rate));
    }
    static boolean saveScreenshot(Context c,String id,String turn,Bitmap image){
        if(image==null||image.isRecycled()||(long)image.getWidth()*image.getHeight()>PIXEL_LIMIT)return false;
        return save(c,id,turn,"screen","png",IMAGE_LIMIT,out->{
            if(!image.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Cannot encode screenshot");
        });
    }
    static boolean saveSelected(Context c,String id,String turn,Uri uri){
        if(uri==null||!"content".equals(uri.getScheme()))return false;
        return save(c,id,turn,"image","img",IMAGE_LIMIT,out->{
            try(InputStream in=c.getContentResolver().openInputStream(uri)){
                if(in==null)throw new IOException("Image unavailable");
                byte[] bytes=new byte[16_384];
                for(int n;(n=in.read(bytes))!=-1;)out.write(bytes,0,n);
            }
        });
    }

    static List<Entry> list(Context c,String id){
        File dir=directory(c,id);
        File[] files=dir==null?null:dir.listFiles((file,name)->name.matches(ENTRY));
        if(files==null)return Collections.emptyList();
        ArrayList<Entry> entries=new ArrayList<>();
        for(File file:files)if(file.isFile())entries.add(new Entry(file));
        entries.sort(Comparator.comparingLong((Entry e)->e.time).reversed());
        return entries;
    }
    static void deleteAll(Context c,String id){
        Context app=ProfileScope.pin(c);
        background.execute(()->{
            synchronized(MUTEX){
                File dir=directory(app,id);File[] files=dir==null?null:dir.listFiles();
                if(files!=null){for(File file:files)if(file.isFile())file.delete();dir.delete();}
            }
        });
    }

    private interface Writer{void write(OutputStream out)throws IOException;}
    private static boolean save(Context c,String id,String turn,String kind,String extension,long max,Writer writer){
        if(!enabled(c)||id==null)return false;
        synchronized(MUTEX){
            File dir=directory(c,id);
            if(dir==null||!enabled(c)||ChatArchive.find(c,id)==null||(!dir.isDirectory()&&!dir.mkdirs()))return false;
            cleanupParts(dir);
            long room=TOTAL_LIMIT-used(root(c));
            long allowed=Math.min(room,max);
            if(allowed<64)return false;
            String fileTurn=turn!=null&&turn.matches(THREAD)?turn:newTurn();
            String name=kind+"_"+System.currentTimeMillis()+"_"+fileTurn+"."+extension;
            File draft=new File(dir,name+".part");
            try{
                try(OutputStream file=new BufferedOutputStream(new FileOutputStream(draft));
                    OutputStream out=new Limited(file,allowed)){
                    writer.write(out);
                }
                if(draft.length()<1||!enabled(c)||ChatArchive.find(c,id)==null)return false;
                return draft.renameTo(new File(dir,name));
            }catch(IOException|RuntimeException|OutOfMemoryError e){return false;}
            finally{draft.delete();}
        }
    }
    private static File root(Context c){return new File(c.getNoBackupFilesDir(),ProfileScope.of(c).storageName("chat-originals"));}
    private static File directory(Context c,String id){return id!=null&&id.matches(THREAD)?new File(root(c),id):null;}
    private static void cleanupParts(File dir){
        File[] discarded=dir.listFiles((file,name)->name.endsWith(".part"));
        if(discarded!=null)for(File file:discarded)file.delete();
    }
    private static long used(File root){
        long result=0;
        File[] chats=root.listFiles();if(chats==null)return result;
        for(File chat:chats)if(chat.isDirectory()){
            File[] files=chat.listFiles((file,name)->name.matches(ENTRY));
            if(files!=null)for(File file:files)if(file.isFile())result+=file.length();
        }
        return result;
    }
    private static final class Limited extends FilterOutputStream {
        long remaining;
        Limited(OutputStream out,long max){super(out);remaining=max;}
        private void require(int count)throws IOException{if(count>remaining)throw new IOException("Chat originals storage limit");remaining-=count;}
        @Override public void write(int b)throws IOException{require(1);out.write(b);}
        @Override public void write(byte[] b,int off,int len)throws IOException{require(len);out.write(b,off,len);}
    }
    private LocalChatMedia(){}
}
