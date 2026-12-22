package com.nexvary.smartcleaner;

import android.content.*;

/** Snapshot one explicit plain-text selection. Never dereference a clipboard URI. */
final class ClipboardInput {
    static String read(Context c) {
        try {
            ClipboardManager manager=c.getSystemService(ClipboardManager.class);
            ClipData data=manager==null?null:manager.getPrimaryClip();
            if(data==null || data.getItemCount()==0)return null;
            android.os.PersistableBundle flags=data.getDescription().getExtras();
            if(flags!=null && flags.getBoolean("android.content.extra.IS_SENSITIVE",false))return null;
            CharSequence text=data.getItemAt(0).getText();
            if(text==null || text.length()>8192 || text.toString().trim().isEmpty())return null;
            return text.toString();
        }catch(SecurityException unavailable){return null;}
    }
}
