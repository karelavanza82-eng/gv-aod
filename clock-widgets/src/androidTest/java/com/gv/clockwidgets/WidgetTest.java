package com.gv.clockwidgets;
import android.appwidget.*;import android.content.*;import android.graphics.*;import androidx.test.platform.app.InstrumentationRegistry;import org.junit.Test;import static org.junit.Assert.*;import java.util.*;
public class WidgetTest {
 @Test public void allFacesRenderAndAdvance() throws Exception {
  Calendar n=Calendar.getInstance();n.set(2026,0,31,10,37,0);Bitmap sheet=Bitmap.createBitmap(1200,((Theme.NAMES.length+2)/3)*280,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(sheet);
  for(int face=0;face<Theme.NAMES.length;face++){Theme t=new Theme();t.preset(face);Bitmap a=Faces.render(t,n,400,280);c.drawBitmap(a,(face%3)*400,(face/3)*280,null);Calendar later=(Calendar)n.clone();later.add(Calendar.MINUTE,11);Bitmap b=Faces.render(t,later,400,280);assertFalse(Theme.NAMES[face]+" must advance",a.sameAs(b));a.recycle();b.recycle();
   for(int hour:new int[]{0,8,12,23})for(int minute:new int[]{0,16,45,59}){Calendar trial=(Calendar)n.clone();trial.set(Calendar.HOUR_OF_DAY,hour);trial.set(Calendar.MINUTE,minute);t.hour24=true;Bitmap image=Faces.render(t,trial,400,280);image.recycle();}
  }
  Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();try(java.io.FileOutputStream out=context.openFileOutput("clock-gallery.png",0)){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}sheet.recycle();
 }
 @Test public void motorcycleMinutesAndHourRollover() {
  Calendar time=Calendar.getInstance();time.set(2026,8,10,23,0,0);
  for(int face=9;face<Theme.NAMES.length;face++) {
   Theme t=new Theme();t.preset(face);
   for(int minute=0;minute<60;minute++) {
    time.set(Calendar.HOUR_OF_DAY,23);time.set(Calendar.MINUTE,minute);
    assertEquals(11,MotorcycleFace.hourSpoke(time));
    assertEquals(minute,MotorcycleFace.minuteSpoke(time)*5+MotorcycleFace.minuteBead(time));
    Bitmap image=Faces.render(t,time,400,280);
    double angle=Math.toRadians((minute/5)*30-90);float radius=27+(minute%5)*6.5f;
    assertEquals("Right wheel exact minute slot "+minute,MotorcycleFace.markerColor(t),image.getPixel(Math.round(MotorcycleFace.FRONT_X+(float)Math.cos(angle)*radius),Math.round(MotorcycleFace.WHEEL_Y+(float)Math.sin(angle)*radius)));
    Calendar later=(Calendar)time.clone();later.add(Calendar.MINUTE,1);
    Bitmap next=Faces.render(t,later,400,280);assertFalse(image.sameAs(next));image.recycle();next.recycle();
   }
   for(int hour=0;hour<24;hour++) {
    time.set(Calendar.HOUR_OF_DAY,hour);time.set(Calendar.MINUTE,0);
    Bitmap image=Faces.render(t,time,400,280);
    double a=Math.toRadians((hour%12)*30-90);
    assertEquals("Hour pointer must be on LEFT wheel at "+hour,t.accent,image.getPixel(Math.round(MotorcycleFace.REAR_X+(float)Math.cos(a)*40),Math.round(MotorcycleFace.WHEEL_Y+(float)Math.sin(a)*40)));
    image.recycle();
   }
   time.set(Calendar.HOUR_OF_DAY,0);time.set(Calendar.MINUTE,0);assertEquals(0,MotorcycleFace.hourSpoke(time));assertEquals(0,MotorcycleFace.minuteSpoke(time));assertEquals(0,MotorcycleFace.minuteBead(time));
   time.set(Calendar.HOUR_OF_DAY,12);assertEquals(0,MotorcycleFace.hourSpoke(time));
   t.transparent=true;Bitmap transparent=Faces.render(t,time,240,168);assertEquals(0,Color.alpha(transparent.getPixel(0,0)));transparent.recycle();
   Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();t.save(context,90100+face);assertEquals(face,Theme.load(context,90100+face).face);new ClockProvider().onDeleted(context,new int[]{90100+face});
  }
 }
 @Test public void independentThemesPersist(){Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();Theme a=new Theme();a.preset(1);a.fg=Color.MAGENTA;a.hour24=true;a.save(c,90001);Theme b=new Theme();b.preset(6);b.transparent=true;b.save(c,90002);assertEquals(Color.MAGENTA,Theme.load(c,90001).fg);assertTrue(Theme.load(c,90001).hour24);assertEquals(6,Theme.load(c,90002).face);assertTrue(Theme.load(c,90002).transparent);new ClockProvider().onDeleted(c,new int[]{90001,90002});}
 @Test public void realWidgetBindsUpdatesAndResizes(){
  android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();i.getUiAutomation().adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET");
  Context c=i.getTargetContext();AppWidgetHost host=new AppWidgetHost(c,991);int id=host.allocateAppWidgetId();
  try{assertTrue(AppWidgetManager.getInstance(c).bindAppWidgetIdIfAllowed(id,new ComponentName(c,ClockProvider.class)));Theme t=new Theme();for(int face=9;face<Theme.NAMES.length;face++){t.preset(face);t.save(c,id);ClockProvider.update(c,id);assertEquals(face,Theme.load(c,id).face);}android.os.Bundle options=new android.os.Bundle();options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,330);options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,220);AppWidgetManager.getInstance(c).updateAppWidgetOptions(id,options);ClockProvider.refresh(c);assertNotNull(AppWidgetManager.getInstance(c).getAppWidgetInfo(id));}
  finally{host.deleteAppWidgetId(id);new ClockProvider().onDeleted(c,new int[]{id});i.getUiAutomation().dropShellPermissionIdentity();}
 }
 @Test public void bluetoothWidgetBindsWithoutChangingBluetooth(){
  android.app.Instrumentation i=InstrumentationRegistry.getInstrumentation();i.getUiAutomation().adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET");
  Context c=i.getTargetContext();AppWidgetHost host=new AppWidgetHost(c,992);int id=host.allocateAppWidgetId();
  try{assertTrue(AppWidgetManager.getInstance(c).bindAppWidgetIdIfAllowed(id,new ComponentName(c,BluetoothProvider.class)));BluetoothProvider.update(c,id);AppWidgetProviderInfo info=AppWidgetManager.getInstance(c).getAppWidgetInfo(id);assertNotNull(info);assertEquals(1,info.targetCellWidth);assertEquals(1,info.targetCellHeight);assertEquals(Color.WHITE,BluetoothProvider.STATUS_COLOR);assertEquals(4,BluetoothControlActivity.fallbackPatternFor(true).length);assertEquals(2,BluetoothControlActivity.fallbackPatternFor(false).length);assertEquals("N/A",BluetoothProvider.statusFor(false,true,android.bluetooth.BluetoothAdapter.STATE_OFF));assertEquals("ALLOW",BluetoothProvider.statusFor(true,false,android.bluetooth.BluetoothAdapter.ERROR));assertEquals("ON",BluetoothProvider.statusFor(true,true,android.bluetooth.BluetoothAdapter.STATE_ON));assertEquals("OFF",BluetoothProvider.statusFor(true,true,android.bluetooth.BluetoothAdapter.STATE_OFF));}
  finally{host.deleteAppWidgetId(id);i.getUiAutomation().dropShellPermissionIdentity();}
 }
}
