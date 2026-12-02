package com.pakmono.os.core;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import java.io.File;
/** Capability hints, NOT evidence that a native Android guest is bootable. */
public final class HostCapabilities {
    public final boolean arm64;
    public final boolean arm32;
    public final boolean kvmDevicePresent;
    public final boolean kvmDeviceReadable;
    public final boolean avfFeatureAdvertised;
    public final boolean floatingPermission;
    public final int sdk;
    public HostCapabilities(Context app) {
        sdk=Build.VERSION.SDK_INT;
        arm64=java.util.Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a");
        arm32=java.util.Arrays.asList(Build.SUPPORTED_ABIS).contains("armeabi-v7a");
        File kvm=new File("/dev/kvm");
        kvmDevicePresent=kvm.exists();
        kvmDeviceReadable=kvm.canRead() && kvm.canWrite();
        avfFeatureAdvertised=app.getPackageManager().hasSystemFeature("android.software.virtualization_framework");
        floatingPermission=Settings.canDrawOverlays(app);
    }
    public String summary() {
        return "ARM32="+arm32+"; ARM64="+arm64+"; /dev/kvm present="+kvmDevicePresent+"; accessible="+kvmDeviceReadable
            +"; AVF feature="+avfFeatureAdvertised+"; overlay="+floatingPermission
            +"; Android SDK="+sdk+"; guest backend not verified";
    }
}
