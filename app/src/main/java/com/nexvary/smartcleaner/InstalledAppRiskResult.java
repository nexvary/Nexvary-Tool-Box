package com.nexvary.smartcleaner;

import java.util.ArrayList;
import java.util.List;

public class InstalledAppRiskResult {
    public String appName = "";
    public String packageName = "";
    public String installer = "";
    public String sha256 = "";
    public int score = 0;
    public long apkSize = 0;
    public boolean systemApp = false;
    public boolean sideloaded = false;
    public boolean hashMatched = false;
    public final List<String> reasons = new ArrayList<>();

    public String level() {
        if (hashMatched || score >= 70) return "HIGH";
        if (score >= 35) return "REVIEW";
        return "LOW";
    }
}
