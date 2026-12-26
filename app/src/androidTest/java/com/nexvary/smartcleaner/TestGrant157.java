package com.nexvary.smartcleaner;
import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;

public final class TestGrant157 extends BroadcastReceiver {
    public void onReceive(Context c,Intent i){
        String target="com.nexvary.smartcleaner.internal";
        if(!(target+".test").equals(c.getPackageName()))return;
        Uri tree=DocumentsContract.buildTreeDocumentUri(target+".test.fixture","root");
        int rw=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        if(i.getAction()!=null&&i.getAction().startsWith("fixture159.")){
            if("fixture159.observed".equals(i.getAction())){
                if(c.getSharedPreferences("fault159",0).getBoolean("observed",false))setResultCode(157);
                return;
            }
            c.getSharedPreferences("fault159",0).edit().putBoolean("observed",false).putString("mode",i.getAction().substring(11)).commit();
        }else if("grant".equals(i.getAction()))c.grantUriPermission(target,tree,rw|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        else c.revokeUriPermission(target,tree,rw);
        setResultCode(157);
    }
}
