package com.nexvary.smartcleaner;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Portable168Test {
    @Test public void independentKeyAndArabicPassphrase()throws Exception{
        Map<String,Object> settings=new HashMap<>();
        settings.put("appearance",2);
        settings.put("ui_language","ar");
        settings.put(PortableSettings.PINS,Collections.singleton("main"));
        char[] pass=("مثال-"+UUID.randomUUID()).toCharArray();
        byte[] bytes=PortableSettings.encode(settings,pass);
        assertEquals(settings,PortableSettings.decode(bytes,pass.clone()));
        bytes[bytes.length-1]^=1;
        try{PortableSettings.decode(bytes,pass);fail("modified settings accepted");}
        catch(java.security.GeneralSecurityException expected){assertNotNull(expected);}
        Arrays.fill(pass,'\0');
    }
}
