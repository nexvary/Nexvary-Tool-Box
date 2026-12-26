package com.nexvary.smartcleaner;

import java.io.IOException;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PortableSettingsTest {
    @Test public void roundTripRejectsWrongPassphraseCorruptionAndTruncation()throws Exception{
        Map<String,Object> permitted=new HashMap<>();
        permitted.put("appearance",3);
        permitted.put("ui_language","ar");
        permitted.put(PortableSettings.PINS,new HashSet<>(Arrays.asList("main","pdf_tools")));
        char[] pass=("تجربة-"+UUID.randomUUID()).toCharArray();
        byte[] data=PortableSettings.encode(permitted,pass);
        assertEquals(permitted,PortableSettings.decode(data,pass.clone()));
        assertThrows(Exception.class,()->PortableSettings.decode(data,UUID.randomUUID().toString().toCharArray()));
        assertThrows(Exception.class,()->PortableSettings.decode(Arrays.copyOf(data,data.length-1),pass));
        data[data.length-1]^=1;
        assertThrows(Exception.class,()->PortableSettings.decode(data,pass));
    }
    @Test public void excludesPrivateAndDeviceBoundFields(){
        for(String field:new String[]{"on","at","session","fav","token","password","uri","vault","frequency"})
            assertThrows(IOException.class,()->PortableSettings.validate(Collections.singletonMap(field,"private")));
        assertThrows(IOException.class,()->PortableSettings.validate(Collections.singletonMap("appearance",99)));
        assertThrows(IOException.class,()->PortableSettings.validate(Collections.singletonMap(PortableSettings.PINS,
                Collections.singleton("content://invalid/path"))));
    }
}
