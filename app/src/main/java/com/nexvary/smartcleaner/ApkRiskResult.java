package com.nexvary.smartcleaner;
import java.util.ArrayList;
import java.util.List;
public class ApkRiskResult {
    public String name=""; public String packageName=""; public String sha256=""; public String signerSha256="";
    public int score=0; public String verdict="UNKNOWN"; public final List<String> reasons=new ArrayList<>();
}
