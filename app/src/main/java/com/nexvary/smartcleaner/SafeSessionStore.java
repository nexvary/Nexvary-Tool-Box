package com.nexvary.smartcleaner;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;

/** Local reminder only. No bank identity, account, screen or transaction information. */
public final class SafeSessionStore {
    static final String P="safe_session";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(P,0);}
    private static int boot(Context c){
        try{return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
        catch(RuntimeException e){return -1;}
    }
    static int duration(int minutes){
        return minutes==5||minutes==15||minutes==30||minutes==60?minutes:15;
    }
    static int minutes(Context c){return duration(prefs(c).getInt("minutes",15));}
    static long remaining(long start,long now,int minutes,int firstBoot,int thisBoot){
        if(start<0||now<start||firstBoot<0||firstBoot!=thisBoot)return 0;
        return Math.max(0L,duration(minutes)*60000L-(now-start));
    }
    public static synchronized void set(Context c,boolean on){
        SharedPreferences.Editor e=prefs(c).edit().putBoolean("on",on);
        if(on)e.putLong("at",System.currentTimeMillis()).putLong("elapsed",SystemClock.elapsedRealtime())
                .putInt("boot",boot(c)).putInt("limit",minutes(c)).remove("ended");
        else e.putLong("ended",System.currentTimeMillis());
        e.apply();
    }
    static synchronized long left(Context c){
        SharedPreferences p=prefs(c);
        if(!p.getBoolean("on",false))return 0;
        long left=remaining(p.getLong("elapsed",-1),SystemClock.elapsedRealtime(),p.getInt("limit",15),
                p.getInt("boot",-1),boot(c));
        if(left==0)p.edit().putBoolean("on",false).putLong("ended",System.currentTimeMillis()).apply();
        return left;
    }
    public static boolean on(Context c){return left(c)>0;}
    public static long at(Context c){return prefs(c).getLong("at",0);}
}
