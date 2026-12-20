package com.nexvary.smartcleaner;

import java.util.*;

public final class OfficialBankDomains {
    public static final Map<String,String> BANKS;
    static {
        Map<String,String> m = new LinkedHashMap<>();
        m.put("CIB Egypt", "cibeg.com");
        m.put("Banque Misr", "banquemisr.com");
        m.put("AlexBank", "alexbank.com");
        BANKS = Collections.unmodifiableMap(m);
    }
    private OfficialBankDomains() {}
}
