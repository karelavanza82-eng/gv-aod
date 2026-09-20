package com.gv.clockwidgets;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

/** Performs only user-initiated Bluetooth actions launched from the widget. */
public final class BluetoothControlActivity extends Activity {
 static final int REQUEST_CONNECT_PERMISSION=31;
 View surface;
 boolean handled;

 @Override protected void onCreate(Bundle state){super.onCreate(state);surface=new View(this);surface.setBackgroundColor(Color.TRANSPARENT);surface.setHapticFeedbackEnabled(true);setContentView(surface);if(state==null)requestAccess();}

 void requestAccess(){
  if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},REQUEST_CONNECT_PERMISSION);return;}
  surface.post(this::toggleWithHaptic);
 }
 void message(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}

 static int feedbackConstantFor(boolean turningOn){return turningOn&&Build.VERSION.SDK_INT>=30?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.CLOCK_TICK;}
 static long[] fallbackPatternFor(boolean turningOn){return turningOn?new long[]{0,45,55,70}:new long[]{0,65};}

 void haptic(boolean turningOn){
  if(surface.performHapticFeedback(feedbackConstantFor(turningOn)))return;
  Vibrator vibrator;
  if(Build.VERSION.SDK_INT>=31){VibratorManager manager=getSystemService(VibratorManager.class);vibrator=manager==null?null:manager.getDefaultVibrator();}
  else vibrator=getSystemService(Vibrator.class);
  if(vibrator!=null&&vibrator.hasVibrator())vibrator.vibrate(VibrationEffect.createWaveform(fallbackPatternFor(turningOn),-1));
 }

 void toggleWithHaptic(){
  if(handled)return;handled=true;
  BluetoothAdapter adapter=BluetoothProvider.adapter(this);int state=BluetoothProvider.state(this,adapter);
  if(adapter!=null&&state!=BluetoothAdapter.ERROR&&state!=BluetoothAdapter.STATE_TURNING_ON&&state!=BluetoothAdapter.STATE_TURNING_OFF)haptic(state!=BluetoothAdapter.STATE_ON);
  sendBroadcast(new Intent(this,BluetoothProvider.class).setAction(BluetoothProvider.ACTION_TOGGLE));
  surface.postDelayed(this::finish,120);
 }

 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==REQUEST_CONNECT_PERMISSION&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED){message("Bluetooth widget is ready");requestAccess();}else{message("Nearby devices permission was not granted");BluetoothProvider.refresh(this);finish();}}
}
