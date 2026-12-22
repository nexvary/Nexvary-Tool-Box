package com.nexvary.smartcleaner;

import android.content.Context;
import android.system.*;
import java.io.*;

/** Only allow predefined codes and localized strings into user-visible diagnostics. */
final class Issue158 {
    static String code(String fallback,Throwable failure){
        for(int i=0;i<8&&failure!=null;i++,failure=failure.getCause()){
            if(failure instanceof SecurityException)return "TB-PERMISSION";
            if(failure instanceof OutOfMemoryError)return "TB-MEMORY";
            if(failure instanceof ErrnoException){
                int e=((ErrnoException)failure).errno;
                if(e==OsConstants.ENOSPC)return "TB-STORAGE";
                if(e==OsConstants.EACCES||e==OsConstants.EPERM)return "TB-PERMISSION";
            }
            if(failure instanceof FileNotFoundException)return "TB-IO";
        }
        return fallback;
    }
    static void attach(android.widget.TextView v,String report){
        // Only called with our localized, allowlisted diagnostics, never exception text.
        v.setOnLongClickListener(view->{
            android.content.ClipboardManager manager=view.getContext().getSystemService(android.content.ClipboardManager.class);
            if(manager==null)return false;
            manager.setPrimaryClip(android.content.ClipData.newPlainText("NEXVARY 158",report));
            return true;
        });
    }
    static String report(android.app.Activity activity,Throwable error){
        String name=activity.getClass().getSimpleName();
        String category=name.contains("Backup")?"TB-VERIFY":name.contains("Vault")?"TB-VAULT":name.contains("Archive")||name.contains("Zip")?"TB-ARCHIVE":
            name.contains("Pdf")?"TB-PDF":name.contains("Audio")?"TB-AUDIO":name.contains("Video")?"TB-VIDEO":
            name.contains("Image")||name.contains("Collage")||name.contains("Metadata")||name.contains("Resize")?"TB-IMAGE":name.contains("Integrity")?"TB-VERIFY":
            name.contains("Epub")||name.contains("Office")?"TB-DOCUMENT":error instanceof IOException?"TB-IO":"TB-UNKNOWN";
        String title=activity.getString(R.string.app_name);
        for(ToolRegistry.Tool tool:ToolRegistry.ALL)if(tool.target==activity.getClass()){
            title=tool.label("ar".equals(activity.getResources().getConfiguration().getLocales().get(0).getLanguage()));
            break;
        }
        return activity.getString(R.string.problem158,title,code(category,error),help(activity,code(category,error)));
    }
    static String describe(Context c,int title,String fallback,Throwable e){
        String category=code(fallback,e);
        return c.getString(R.string.problem158,c.getString(title),category,help(c,category));
    }
    private static String help(Context c,String category){
        int help;
        switch(category){
            case "TB-MEMORY":help=R.string.memory158;break;
            case "TB-PERMISSION":help=R.string.grant158;break;
            case "TB-STORAGE":help=R.string.space158;break;
            default:help=R.string.reselect158;
        }
        return c.getString(help);
    }
}
