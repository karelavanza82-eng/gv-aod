package com.gv.afterglow;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.BatteryManager;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Draws the live, fixed-layout gScreen charging template. */
public final class GScreenRenderer {
    private static final int TRACK = 0xff38383e;
    private static final int MUTED = 0xff9d9da5;

    public static final class BatteryInfo {
        public final int level, timeTo80Minutes, timeToFullMinutes;
        public final String status;

        public BatteryInfo(int level, int timeTo80Minutes, int timeToFullMinutes, String status) {
            this.level = Math.max(0, Math.min(100, level));
            this.timeTo80Minutes = timeTo80Minutes;
            this.timeToFullMinutes = timeToFullMinutes;
            this.status = status;
        }

        static BatteryInfo read(Context context) {
            BatteryManager manager = (BatteryManager) context.getSystemService(Context.BATTERY_SERVICE);
            Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            int state = BatteryManager.BATTERY_STATUS_UNKNOWN;
            int voltage = 0;
            if (battery != null) {
                int raw = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (raw >= 0 && scale > 0) level = Math.round(raw * 100f / scale);
                state = battery.getIntExtra(BatteryManager.EXTRA_STATUS, state);
                voltage = battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            }
            level = Math.max(0, Math.min(100, level));
            boolean charging = state == BatteryManager.BATTERY_STATUS_CHARGING;
            boolean full = state == BatteryManager.BATTERY_STATUS_FULL || level == 100;
            long remainingMillis = charging ? manager.computeChargeTimeRemaining() : -1;
            int toFull = remainingMillis > 0 ? (int)Math.ceil(remainingMillis / 60000d) : full ? 0 : -1;
            int to80 = estimateTimeToTarget(level, toFull, 80);
            String status;
            if (full) status = "Fully charged";
            else if (!charging) status = "Not charging";
            else {
                int current = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                long powerMilliwatts = current == Integer.MIN_VALUE || voltage <= 0 ? 0 : Math.abs((long)current) * voltage / 1_000_000L;
                status = powerMilliwatts >= 10_000 ? "Fast charging" : "Charging";
            }
            return new BatteryInfo(level, to80, toFull, status);
        }

        static int estimateTimeToTarget(int level, int timeToFullMinutes, int target) {
            if (level >= target) return 0;
            if (timeToFullMinutes < 0 || level >= 100) return -1;
            return (int)Math.ceil(timeToFullMinutes * (target - level) / (double)(100 - level));
        }
    }

    public static void draw(Canvas canvas, float width, float height, Paint paint, BatteryInfo battery, int alpha, float reveal) {
        draw(canvas,width,height,paint,battery,alpha,reveal,0xffffffff);
    }

    public static void draw(Canvas canvas, float width, float height, Paint paint, BatteryInfo battery, int alpha, float reveal, int foreground) {
        draw(canvas,width,height,paint,battery,alpha,reveal,foreground,1f);
    }
    public static void draw(Canvas canvas,float width,float height,Paint paint,BatteryInfo battery,int alpha,float reveal,int foreground,float batteryScale){
        float railX = width * .90f;
        float top = height * .075f;
        float bottom = height * .855f;
        float range = bottom - top;
        float shownLevel = battery.level * Math.max(0, Math.min(1, reveal));
        float fillTop = bottom - range * shownLevel / 100f;
        float railWidth = Math.max(2f, width * .009f);

        paint.reset();
        paint.setAntiAlias(true);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(railWidth);
        paint.setColor(TRACK);
        paint.setAlpha(alpha);
        canvas.drawLine(railX, top, railX, bottom, paint);
        paint.setColor(foreground);
        canvas.drawLine(railX, bottom, railX, fillTop, paint);

        float tickHalf = width * .016f;
        paint.setStrokeWidth(Math.max(1f, width * .004f));
        for (int milestone : new int[]{80, 100}) {
            float y = bottom - range * milestone / 100f;
            paint.setColor(milestone <= shownLevel ? foreground : MUTED);
            canvas.drawLine(railX - tickHalf, y, railX + tickHalf, y, paint);
        }

        drawMilestone(canvas, paint, railX - width * .045f, top + height * .019f, "100%", formatMinutes(battery.timeToFullMinutes), width*batteryScale, alpha);
        float eightyY = bottom - range * .80f;
        drawMilestone(canvas, paint, railX - width * .045f, eightyY + height * .014f, "80%", formatMinutes(battery.timeTo80Minutes), width*batteryScale, alpha);

        int visibleLevel = Math.round(shownLevel);
        String hero = Integer.toString(visibleLevel);
        float heroRight = railX - width * .075f;
        float heroBaseline = bottom - height * .035f;
        paint.reset();
        paint.setAntiAlias(true);
        paint.setColor(foreground);
        paint.setAlpha(alpha);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTypeface(Typeface.create("sans-serif-condensed-light", Typeface.NORMAL));
        paint.setTextScaleX(.72f);
        paint.setTextSize(width * (hero.length() == 3 ? .37f : .45f)*batteryScale);
        canvas.drawText(hero, heroRight, heroBaseline, paint);
        float heroLeft = heroRight - paint.measureText(hero);

        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTextScaleX(1f);
        paint.setTypeface(Typeface.create("sans-serif-condensed-light", Typeface.NORMAL));
        paint.setTextSize(width * .095f*batteryScale);
        canvas.drawText("%", percentRight(width), heroBaseline - width * .012f, paint);

        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextSize(timeTextSize(width));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()), heroLeft, height * .892f, paint);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        paint.setTextSize(width * .025f);
        paint.setColor(MUTED);
        canvas.drawText(battery.status, heroLeft, height * .932f, paint);
    }

    private static void drawMilestone(Canvas canvas, Paint paint, float x, float baseline, String title, String detail, float width, int alpha) {
        paint.reset();
        paint.setAntiAlias(true);
        paint.setAlpha(alpha);
        paint.setColor(MUTED);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTypeface(Typeface.create("sans-serif-condensed-light", Typeface.NORMAL));
        paint.setTextSize(width * .047f);
        canvas.drawText(title, x, baseline, paint);
        paint.setTextSize(width * .028f);
        canvas.drawText(detail, x, baseline + width * .039f, paint);
    }

    static String formatMinutes(int minutes) {
        if (minutes < 0) return "";
        if (minutes == 0) return "Now";
        if (minutes < 60) return minutes + "m";
        int hours = minutes / 60, rest = minutes % 60;
        return rest == 0 ? hours + "h" : hours + "h " + rest + "m";
    }

    static float percentRight(float width) { return width * .865f; }
    static float timeTextSize(float width) { return width * .068f; }

    private GScreenRenderer() { }
}
