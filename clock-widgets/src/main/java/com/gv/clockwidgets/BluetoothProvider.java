package com.gv.clockwidgets;

import android.Manifest;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;
import android.widget.RemoteViews;

/** Home-screen Bluetooth control. Android itself reconnects available paired devices. */
public final class BluetoothProvider extends AppWidgetProvider {
 static final String ACTION_TOGGLE="com.gv.clockwidgets.action.TOGGLE_BLUETOOTH";
 static final int STATUS_COLOR=0xffffffff;
 static boolean hasConnectPermission(Context context) {
  return Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
 }

 static BluetoothAdapter adapter(Context context) {
  BluetoothManager manager=context.getSystemService(BluetoothManager.class);
  return manager==null?null:manager.getAdapter();
 }

 static String statusFor(boolean available,boolean permission,int state) {
  if(!available)return "N/A";
  if(!permission)return "ALLOW";
  if(state==BluetoothAdapter.STATE_ON)return "ON";
  if(state==BluetoothAdapter.STATE_TURNING_ON||state==BluetoothAdapter.STATE_TURNING_OFF)return "WAIT";
  return "OFF";
 }

 static int state(Context context,BluetoothAdapter adapter) {
  if(adapter==null||!hasConnectPermission(context))return BluetoothAdapter.ERROR;
  try{return adapter.getState();}catch(SecurityException ignored){return BluetoothAdapter.ERROR;}
 }

 public static void update(Context context,int id) {
  BluetoothAdapter adapter=adapter(context);boolean permission=hasConnectPermission(context);int state=state(context,adapter);
  RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.bluetooth_widget);
  String status=statusFor(adapter!=null,permission,state);boolean enabled=state==BluetoothAdapter.STATE_ON;
  views.setTextViewText(R.id.bluetooth_status,status);
  views.setTextColor(R.id.bluetooth_status,STATUS_COLOR);
  views.setImageViewResource(R.id.bluetooth_icon,enabled?R.drawable.bluetooth_mark:R.drawable.bluetooth_mark_off);
  views.setContentDescription(R.id.bluetooth_root,"Bluetooth "+status+". Tap to toggle.");

  Intent toggle=new Intent(context,BluetoothControlActivity.class).setAction(ACTION_TOGGLE).setData(Uri.parse("gvclock://bluetooth/toggle/"+id)).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
  PendingIntent toggleIntent=PendingIntent.getActivity(context,id,toggle,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  views.setOnClickPendingIntent(R.id.bluetooth_root,toggleIntent);
  AppWidgetManager.getInstance(context).updateAppWidget(id,views);
 }

 public static void refresh(Context context) {
  AppWidgetManager manager=AppWidgetManager.getInstance(context);
  int[] ids=manager.getAppWidgetIds(new ComponentName(context,BluetoothProvider.class));
  for(int id:ids)update(context,id);
 }

 @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){for(int id:ids)update(context,id);}
 @Override public void onReceive(Context context,Intent intent){
  super.onReceive(context,intent);String action=intent.getAction();
  if(ACTION_TOGGLE.equals(action)){toggle(context);return;}
  if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action))refresh(context);
 }

 void toggle(Context context){
  BluetoothAdapter adapter=adapter(context);
  if(adapter==null){Toast.makeText(context,"Bluetooth is not available",Toast.LENGTH_SHORT).show();return;}
  if(!hasConnectPermission(context)){context.startActivity(new Intent(context,BluetoothControlActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
  int state=state(context,adapter);
  if(state==BluetoothAdapter.STATE_TURNING_ON||state==BluetoothAdapter.STATE_TURNING_OFF){Toast.makeText(context,"Bluetooth is already changing",Toast.LENGTH_SHORT).show();return;}
  boolean wasOn=state==BluetoothAdapter.STATE_ON;
  try{
   @SuppressWarnings("deprecation") boolean started=wasOn?adapter.disable():adapter.enable();
   if(!started){fallback(context,wasOn);return;}
   Toast.makeText(context,wasOn?"Turning Bluetooth off":"Turning Bluetooth on",Toast.LENGTH_SHORT).show();
   refresh(context);
   PendingResult pending=goAsync();
   new Handler(Looper.getMainLooper()).postDelayed(()->{refresh(context);pending.finish();},4000);
  }catch(SecurityException denied){Toast.makeText(context,"Nearby devices permission is required",Toast.LENGTH_LONG).show();}
 }

 static void fallback(Context context,boolean wasOn){
  Intent fallback=new Intent(wasOn?Settings.ACTION_BLUETOOTH_SETTINGS:BluetoothAdapter.ACTION_REQUEST_ENABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  try{context.startActivity(fallback);}catch(ActivityNotFoundException|SecurityException missing){context.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
 }
}
