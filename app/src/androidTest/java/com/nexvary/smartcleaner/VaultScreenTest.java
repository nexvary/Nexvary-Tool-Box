package com.nexvary.smartcleaner;

import android.widget.TextView;
import org.junit.Test;

/** Wait for asynchronous vault names before recording the authenticated review. */
public class VaultScreenTest {
 @Test public void names() throws Exception {
    JourneyTest lab=new JourneyTest();lab.setup();
    try{
        for(String locale:new String[]{"ar","en"}){
            lab.language(locale);
            FileVaultActivity page=lab.open(FileVaultActivity.class,null);
            lab.waitFor("metadata",()->{
                if(page.list.getChildCount()==0)return false;
                for(int i=0;i<page.list.getChildCount();i++){
                    TextView label=(TextView)page.list.getChildAt(i);
                    if(page.getString(R.string.working).contentEquals(label.getText()))return false;
                }
                return true;
            });
            new ScreenTest().capture(page,"FileVaultActivity");
            lab.close(page);
        }
    }finally{lab.cleanup();}
 }
}
