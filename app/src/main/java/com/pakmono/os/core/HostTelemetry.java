package com.pakmono.os.core;

import android.app.ActivityManager;
import android.content.Context;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;

/** On-demand telemetry: no polling thread, wake lock, or privileged permission. */
public final class HostTelemetry {
    private HostTelemetry() {}
    public static ResourcePolicy.Budget sample(Context context, ResourcePolicy.Profile profile, boolean foreground) {
        ActivityManager am=context.getSystemService(ActivityManager.class);
        PowerManager pm=context.getSystemService(PowerManager.class);
        BatteryManager bm=context.getSystemService(BatteryManager.class);
        ActivityManager.MemoryInfo memory=new ActivityManager.MemoryInfo();
        if(am!=null) am.getMemoryInfo(memory);
        long available=am==null || memory.lowMemory ? 0 : memory.availMem / (1024L*1024L);
        int thermal=Build.VERSION.SDK_INT>=29 && pm!=null ? pm.getCurrentThermalStatus() : -1;
        int battery=bm==null ? -1 : bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if(battery<0 || battery>100) battery=-1;
        return ResourcePolicy.evaluate(profile,Math.max(1,Runtime.getRuntime().availableProcessors()),
            available,thermal,pm==null || pm.isPowerSaveMode(),battery,bm!=null && bm.isCharging(),foreground);
    }
}
