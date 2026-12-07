package com.globalvision.ultimate.android;
import android.app.Application;
public final class UltimateApplication extends Application {
 CastingManager casting;
 @Override public void onCreate(){super.onCreate();casting=new CastingManager(this);}
 static CastingManager casting(android.content.Context context){return ((UltimateApplication)context.getApplicationContext()).casting;}
}
