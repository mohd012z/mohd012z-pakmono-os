package com.pakmono.os.core;
public final class NativeProbe {
    private NativeProbe(){}
    private static native String probe();
    public static String status(){
        try {System.loadLibrary("pakmono_native");return probe();}
        catch(LinkageError | SecurityException e){return "Native probe unavailable: "+e.getClass().getSimpleName()+"; guest engine PENDING";}
    }
}
