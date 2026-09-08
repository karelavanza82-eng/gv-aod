package com.gv.afterglow;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.hardware.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;

/** Owns a window only during a locked screen cycle; never launches the editor. */
public final class LockScreenService extends AccessibilityService implements SensorEventListener, SharedPreferences.OnSharedPreferenceChangeListener {
    private static boolean connected;
    public static boolean isConnected() { return connected; }
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final LockSession session=new LockSession();
    private WindowManager windows;
    private KeyguardManager keyguard;
    private PowerManager power;
    private SensorManager sensors;
    private AodCanvas overlay;
    private boolean near, registered;
    private long shownAt;
    private long drawnMinute;
    private int retries;
    private final Runnable tryShow=new Runnable() { public void run() {
        if(session.shouldShow(AodState.enabled(LockScreenService.this),keyguard.isKeyguardLocked(),near && AodState.pocket(LockScreenService.this))) show();
        else if(!power.isInteractive() && retries++<12) handler.postDelayed(this,250);
    }};
    private final Runnable monitor=new Runnable() { public void run() {
        if(overlay==null) return;
        if(!keyguard.isKeyguardLocked() || !AodState.enabled(LockScreenService.this)) { session.unlocked(); hide(); return; }
        int seconds=AodState.timeout(LockScreenService.this);
        if(seconds>0 && SystemClock.elapsedRealtime()-shownAt>=seconds*1000L) { sleepDisplay(); return; }
        long minute=System.currentTimeMillis()/60000;
        overlay.refreshDynamicData();
        if (overlay.hasAnimatedLayers() || minute!=drawnMinute) { drawnMinute=minute; overlay.invalidate(); }
        handler.postDelayed(this,1000);
    }};
    private final BroadcastReceiver receiver=new BroadcastReceiver() { public void onReceive(Context c,Intent i) {
        String action=i.getAction();
        if(Intent.ACTION_USER_PRESENT.equals(action)) { session.unlocked(); hide(); }
        else if(Intent.ACTION_SCREEN_OFF.equals(action)) {
            handler.removeCallbacks(tryShow);
            if(overlay!=null) { session.dismiss(); hide(); return; }
            session.screenOff(); retries=0; handler.postDelayed(tryShow,350);
        } else if(Intent.ACTION_SCREEN_ON.equals(action)) {
            if(!keyguard.isKeyguardLocked()) { session.unlocked(); hide(); }
            else { retries=0; handler.post(tryShow); }
        }
    }};
    @Override protected void onServiceConnected() {
        windows=(WindowManager)getSystemService(WINDOW_SERVICE); keyguard=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        power=(PowerManager)getSystemService(POWER_SERVICE); sensors=(SensorManager)getSystemService(SENSOR_SERVICE);
        IntentFilter filter=new IntentFilter(); filter.addAction(Intent.ACTION_SCREEN_OFF); filter.addAction(Intent.ACTION_SCREEN_ON); filter.addAction(Intent.ACTION_USER_PRESENT);
        if(Build.VERSION.SDK_INT>=33) registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED); else registerReceiver(receiver,filter);
        registered=true; connected=true; AodState.prefs(this).registerOnSharedPreferenceChangeListener(this);
        Sensor proximity=sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if(proximity!=null) sensors.registerListener(this,proximity,SensorManager.SENSOR_DELAY_NORMAL);
        if(!power.isInteractive()) { session.screenOff(); handler.postDelayed(tryShow,350); }
    }
    @SuppressWarnings("deprecation")
    private void show() {
        if(overlay!=null) return;
        AodCanvas view=new AodCanvas(this); view.setDesign(AodState.layers(this),false,null,null); view.setTemplate(AodState.template(this));
        view.setOnClickListener(v->{ session.dismiss(); hide(); });
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.OPAQUE);
        p.setTitle("Afterglow locked display"); p.gravity=Gravity.CENTER;
        p.screenBrightness=Math.max(.01f,AodState.brightness(this)/500f);
        if(Build.VERSION.SDK_INT>=28) p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        try {
            windows.addView(view,p); overlay=view; shownAt=SystemClock.elapsedRealtime();
            // Accessibility windows do not themselves wake a sleeping display. A bounded
            // wake pulse hands off to KEEP_SCREEN_ON; it never disables the keyguard.
            if(!power.isInteractive()) {
                PowerManager.WakeLock wake=power.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,"afterglow:lock-display");
                wake.acquire(1000); handler.postDelayed(()->{ if(wake.isHeld()) wake.release(); },500);
            }
            handler.post(monitor);
        } catch(RuntimeException e) { session.dismiss(); hide(); android.util.Log.e("Afterglow","Cannot show locked display",e); }
    }
    private void hide() {
        handler.removeCallbacks(monitor); handler.removeCallbacks(tryShow);
        if(overlay!=null) { try { windows.removeViewImmediate(overlay); } catch(IllegalArgumentException ignored) {} overlay=null; }
    }
    private void sleepDisplay() {
        session.sleep(); hide();
        if(!performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)) session.sleepFailed();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if(keyguard!=null && !keyguard.isKeyguardLocked()) { session.unlocked(); hide(); }
    }
    @Override public void onInterrupt() { session.dismiss(); hide(); }
    @Override public void onSensorChanged(SensorEvent e) {
        near=e.values[0]<Math.min(5f,e.sensor.getMaximumRange());
        if(near && AodState.pocket(this) && overlay!=null) sleepDisplay();
        // Removing from a pocket does not wake the phone; the next lock cycle re-arms it.
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy) {}
    @Override public void onSharedPreferenceChanged(SharedPreferences prefs,String key) {
        if(!AodState.enabled(this)) { session.unlocked(); hide(); }
        else if(overlay!=null) { overlay.setDesign(AodState.layers(this),false,null,null); overlay.setTemplate(AodState.template(this)); }
    }
    @Override public void onDestroy() {
        connected=false;
        hide(); handler.removeCallbacksAndMessages(null);
        if(registered) unregisterReceiver(receiver);
        if(sensors!=null) sensors.unregisterListener(this);
        AodState.prefs(this).unregisterOnSharedPreferenceChangeListener(this); super.onDestroy();
    }
}
