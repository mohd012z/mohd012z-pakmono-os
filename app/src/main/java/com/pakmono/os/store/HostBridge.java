package com.pakmono.os.store;
import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.util.UUID;

public final class HostBridge {
    private static final long LIMIT=256L*1024*1024;
    private HostBridge(){}
    private static File directory(Context c) throws IOException {
        File dir=new File(c.getFilesDir(),"host-bridge");
        if(!dir.isDirectory()&&!dir.mkdirs()) throw new IOException("Cannot create staging directory");
        return dir;
    }
    private static void copy(InputStream in,OutputStream out) throws IOException {
        if(in==null||out==null) throw new IOException("File provider unavailable");
        byte[] b=new byte[65536];long total=0;int n;
        while((n=in.read(b))!=-1){
            if(Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Cancelled");
            total+=n;if(total>LIMIT) throw new IOException("File exceeds 256 MiB");
            out.write(b,0,n);
        }
    }
    public static synchronized File stage(Context c,Uri uri) throws IOException {
        File d=directory(c),tmp=File.createTempFile("stage-",".partial",d);
        try {
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){
                copy(in,out);out.getFD().sync();
            }
            File dest=new File(d,UUID.randomUUID()+".bin");
            if(!tmp.renameTo(dest)) throw new IOException("Cannot commit staged file");
            return dest;
        } finally {if(tmp.exists())tmp.delete();}
    }
    public static File[] list(Context c) throws IOException {
        File[] files=directory(c).listFiles(f->f.isFile()&&f.getName().matches("[a-f0-9-]{36}\\.bin"));
        return files==null?new File[0]:files;
    }
    public static void export(Context c,String id,Uri uri) throws IOException {
        if(id==null||!id.matches("[a-f0-9-]{36}\\.bin"))throw new IOException("Invalid staged file ID");
        File f=new File(directory(c),id);
        try(InputStream in=new FileInputStream(f);OutputStream out=c.getContentResolver().openOutputStream(uri,"w")){copy(in,out);}
    }
}
