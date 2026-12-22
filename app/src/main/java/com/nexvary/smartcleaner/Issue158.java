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
    static String describe(Context c,int title,String fallback,Throwable e){
        String category=code(fallback,e);
        int help;
        switch(category){
            case "TB-MEMORY":help=R.string.memory158;break;
            case "TB-PERMISSION":help=R.string.grant158;break;
            case "TB-STORAGE":help=R.string.space158;break;
            default:help=R.string.reselect158;
        }
        return c.getString(R.string.problem158,c.getString(title),category,c.getString(help));
    }
}
