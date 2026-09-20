package com.gv.clockwidgets;
import android.app.*;import android.appwidget.*;import android.content.*;import android.os.*;import android.widget.*;import java.util.*;
public final class ClockProvider extends AppWidgetProvider {
 static final String TICK="com.gv.clockwidgets.TICK";
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,ClockProvider.class));}
 public static void update(Context c,int id){
 if(!c.getSharedPreferences("widgets",0).contains(id+".face"))Theme.load(c,-1).save(c,id);
 AppWidgetManager m=AppWidgetManager.getInstance(c);Bundle o=m.getAppWidgetOptions(id);
 int w=Math.max(240,Math.min(700,o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,240)*2));
 int h=Math.max(160,Math.min(500,o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,160)*2));
 // Preserve reference proportions; the launcher may letterbox after resizing.
 h=Math.min(h,Math.round(w*.7f));w=Math.min(w,Math.round(h/ .7f));
 RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);Theme t=Theme.load(c,id);
 v.setImageViewBitmap(R.id.face,Faces.render(t,Calendar.getInstance(),w,h));
 v.setContentDescription(R.id.face,Theme.NAMES[t.face]+" clock, "+Faces.fmt(Calendar.getInstance(),t.hour24?"HH:mm":"hh:mm a")+". Tap to customize.");
 Intent edit=new Intent(c,GalleryActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).setData(android.net.Uri.parse("gvclock://edit/"+id));
 v.setOnClickPendingIntent(R.id.face,PendingIntent.getActivity(c,id,edit,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));m.updateAppWidget(id,v);
 }
 public static void refresh(Context c){for(int id:ids(c))update(c,id);schedule(c);}
 static void schedule(Context c){
 AlarmManager a=c.getSystemService(AlarmManager.class);PendingIntent pi=PendingIntent.getBroadcast(c,0,new Intent(c,ClockProvider.class).setAction(TICK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 if(ids(c).length==0){a.cancel(pi);return;}
 long next=(System.currentTimeMillis()/60000+1)*60000;
 try{if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())a.setExact(AlarmManager.RTC,next,pi);else a.set(AlarmManager.RTC,next,pi);}catch(SecurityException e){a.set(AlarmManager.RTC,next,pi);}
 }
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)update(c,id);schedule(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle b){update(c,id);schedule(c);}
 @Override public void onDeleted(Context c,int[] ids){android.content.SharedPreferences p=c.getSharedPreferences("widgets",0);android.content.SharedPreferences.Editor e=p.edit();for(int id:ids)for(String key:p.getAll().keySet())if(key.startsWith(id+"."))e.remove(key);e.apply();schedule(c);}
 @Override public void onDisabled(Context c){schedule(c);}
 @Override public void onRestored(Context c,int[] old,int[] fresh){for(int i=0;i<old.length;i++)Theme.load(c,old[i]).save(c,fresh[i]);onUpdate(c,AppWidgetManager.getInstance(c),fresh);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);String a=i.getAction();if(TICK.equals(a)||Intent.ACTION_BOOT_COMPLETED.equals(a)||Intent.ACTION_TIME_CHANGED.equals(a)||Intent.ACTION_TIMEZONE_CHANGED.equals(a)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)||AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(a))refresh(c);}
}
