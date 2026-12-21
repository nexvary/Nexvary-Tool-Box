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
        if("grant".equals(i.getAction()))c.grantUriPermission(target,tree,rw|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        else c.revokeUriPermission(target,tree,rw);
        setResultCode(157);
    }
}
