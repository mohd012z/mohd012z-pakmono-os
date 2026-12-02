package com.pakmono.os.core;

/** Source discovery only. No third-party proprietary OS endpoints are fetched automatically. */
public final class OsSourceRegistry {
    public enum Rights { OFFICIAL_REFERENCE, UNVERIFIED_THIRD_PARTY }
    public static final class Entry {
        public final String label, url, note;
        public final Rights rights;
        private Entry(String label,String url,Rights rights,String note) {
            this.label=label;this.url=url;this.rights=rights;this.note=note;
        }
    }
    private OsSourceRegistry() {}
    public static final Entry AOSP_GSI = new Entry("Android official GSI documentation",
        "https://developer.android.com/topic/generic-system-image/releases",
        Rights.OFFICIAL_REFERENCE,"Reference and downloads; guest compatibility not guaranteed");
    public static final Entry LINEAGE = new Entry("LineageOS official downloads",
        "https://download.lineageos.org/",
        Rights.OFFICIAL_REFERENCE,"Device-targeted builds; not necessarily compatible with Pakmono");
    public static final Entry ANDVM_REFERENCE = new Entry("AndVM product research",
        "https://andvm.cn/en/",Rights.UNVERIFIED_THIRD_PARTY,
        "Website's ROM marketplace is not a public redistributable Pakmono image source");
    public static final String VPHONE_RESEARCH_TEMPLATE =
        "https://user.vphoneos.com/get_android.php?rom=%d_%s";
    // DEX string evidence only. No request arguments, credentials or redistribution rights established.
}
