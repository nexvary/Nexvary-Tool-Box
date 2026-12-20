package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.os.Bundle;
public class NexvaryApp extends Application implements Application.ActivityLifecycleCallbacks{
 private int started=0;private final Handler h=new Handler(Looper.getMainLooper());private final Runnable lock=()->{if(started==0)SessionGuard.unlocked=false;};
 @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);}
 @Override public void onActivityStarted(Activity a){started++;h.removeCallbacks(lock);}
 @Override public void onActivityStopped(Activity a){started=Math.max(0,started-1);if(started==0)h.postDelayed(lock,30000);}
 @Override public void onActivityCreated(Activity a,Bundle b){}@Override public void onActivityResumed(Activity a){}@Override public void onActivityPaused(Activity a){}@Override public void onActivitySaveInstanceState(Activity a,Bundle b){}@Override public void onActivityDestroyed(Activity a){}
}