package com.pakmono.os.core;

/** Pure policy: boot budgets and live recommendations, never claims to control a VM. */
public final class ResourcePolicy {
    private ResourcePolicy() {}
    public enum Profile { ECO, BALANCED, PERFORMANCE }
    public static final class Budget {
        public final int cpu, ramMiB, fps;
        public final boolean bootAllowed, suspendRecommended;
        Budget(int cpu,int ramMiB,int fps,boolean bootAllowed,boolean suspendRecommended) {
            this.cpu=cpu; this.ramMiB=ramMiB; this.fps=fps;
            this.bootAllowed=bootAllowed; this.suspendRecommended=suspendRecommended;
        }
    }
    /** thermal uses Android thermal status 0..6, or -1 when unavailable. */
    public static Budget evaluate(Profile requested,int cores,long availableMiB,
            int thermal,boolean saver,int batteryPercent,boolean charging,boolean foreground) {
        if(requested==null || cores<1 || availableMiB<0 || thermal< -1 || thermal>6
                || batteryPercent< -1 || batteryPercent>100) throw new IllegalArgumentException("Invalid telemetry");
        boolean critical=thermal>=4;
        boolean eco=saver || thermal>=2 || thermal<0 || (!charging && batteryPercent>=0 && batteryPercent<=20);
        Profile p=eco?Profile.ECO:requested;
        int cpu=p==Profile.ECO?2:p==Profile.BALANCED?4:6;
        int ram=p==Profile.ECO?1536:p==Profile.BALANCED?2048:4096;
        int fps=p==Profile.ECO?20:p==Profile.BALANCED?30:60;
        long usable=Math.max(0,availableMiB-1024);
        ram=(int)Math.min(ram,usable);
        boolean allowed=!critical && ram>=1024;
        return new Budget(Math.min(cpu,cores),ram,foreground&&!critical?fps:0,allowed,critical||!foreground);
    }
}
