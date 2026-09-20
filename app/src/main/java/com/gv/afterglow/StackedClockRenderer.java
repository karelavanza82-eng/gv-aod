package com.gv.afterglow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Fixed-layout stacked clock with a persisted, user-selectable theme. */
public final class StackedClockRenderer {
    public static final class Settings {
        public final int background, accent, scale, gap, temperature;
        public final boolean use24Hour, showDate, showWeather, showFooter, fahrenheit;

        public Settings(int background, int accent, int scale, int gap, int temperature,
                        boolean use24Hour, boolean showDate, boolean showWeather, boolean showFooter, boolean fahrenheit) {
            this.background=background;this.accent=accent;this.scale=scale;this.gap=gap;this.temperature=temperature;
            this.use24Hour=use24Hour;this.showDate=showDate;this.showWeather=showWeather;this.showFooter=showFooter;this.fahrenheit=fahrenheit;
        }

        public static Settings read(Context context) {
            return new Settings(AodState.stackedBackground(context),AodState.stackedAccent(context),AodState.stackedScale(context),
                AodState.stackedGap(context),AodState.stackedTemperature(context),AodState.stacked24Hour(context),
                AodState.stackedDate(context),AodState.stackedWeather(context),AodState.stackedFooter(context),AodState.stackedFahrenheit(context));
        }
    }

    public static void draw(Canvas canvas, float width, float height, Paint paint, Settings settings,
                            GScreenRenderer.BatteryInfo battery, float reveal) {
        draw(canvas,width,height,paint,settings,battery,reveal,1f,1f);
    }
    public static void draw(Canvas canvas,float width,float height,Paint paint,Settings settings,GScreenRenderer.BatteryInfo battery,float reveal,float dateScale,float batteryScale){
        canvas.drawColor(settings.background);
        paint.reset();paint.setAntiAlias(true);paint.setColor(settings.accent);paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));paint.setTextScaleX(1.03f);
        float size=width*.34f*settings.scale/100f;
        paint.setTextSize(size);
        Date now=new Date();
        String time=new SimpleDateFormat(settings.use24Hour?"HHmm":"hhmm",Locale.getDefault()).format(now);
        float firstBaseline=height*.39f;
        float gap=width*settings.gap/360f;
        float secondBaseline=firstBaseline+size*.72f+gap;
        float animatedScale=.92f+.08f*reveal;
        canvas.save();canvas.scale(animatedScale,animatedScale,width*.5f,(firstBaseline+secondBaseline)*.5f);
        canvas.drawText(time.substring(0,2),width*.5f,firstBaseline,paint);
        canvas.drawText(time.substring(2),width*.5f,secondBaseline,paint);
        canvas.restore();

        paint.setTextScaleX(1f);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextSize(width*.052f);
        float infoY=height*.68f;
        if(settings.showDate) {
            canvas.save();canvas.scale(dateScale,dateScale,width*.5f,infoY);
            String date=new SimpleDateFormat("EEE dd",Locale.getDefault()).format(now).toUpperCase(Locale.ROOT);
            float textWidth=paint.measureText(date),icon=width*.042f,gapWidth=width*.025f;
            float left=width*.5f-(icon+gapWidth+textWidth)*.5f;
            drawCalendar(canvas,paint,left,infoY-icon*.83f,icon);
            paint.setTextAlign(Paint.Align.LEFT);canvas.drawText(date,left+icon+gapWidth,infoY,paint);canvas.restore();
        }
        if(settings.showWeather) {
            String temperature=settings.temperature+"°";
            float textWidth=paint.measureText(temperature),icon=width*.052f,gapWidth=width*.022f;
            float baseline=infoY+height*.075f;
            float left=width*.5f-(icon+gapWidth+textWidth)*.5f;
            drawSun(canvas,paint,left+icon*.5f,baseline-icon*.38f,icon*.27f);
            paint.setTextAlign(Paint.Align.LEFT);canvas.drawText(temperature,left+icon+gapWidth,baseline,paint);
        }
        if(settings.showFooter) {
            paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));paint.setTextSize(width*.021f*batteryScale);
            canvas.drawText(footer(battery,now),width*.5f,height*.958f,paint);
        }
    }

    private static void drawCalendar(Canvas canvas, Paint paint, float left, float top, float size) {
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(Math.max(1.5f,size*.11f));
        RectF box=new RectF(left,top+size*.12f,left+size,top+size);canvas.drawRoundRect(box,size*.12f,size*.12f,paint);
        canvas.drawLine(left+size*.25f,top,left+size*.25f,top+size*.28f,paint);canvas.drawLine(left+size*.75f,top,left+size*.75f,top+size*.28f,paint);
        canvas.drawLine(left,top+size*.42f,left+size,top+size*.42f,paint);paint.setStyle(Paint.Style.FILL);
    }

    private static void drawSun(Canvas canvas, Paint paint, float x, float y, float radius) {
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(Math.max(1.5f,radius*.28f));canvas.drawCircle(x,y,radius,paint);
        for(int i=0;i<8;i++){double angle=Math.PI*i/4;float x1=x+(float)Math.cos(angle)*radius*1.55f,y1=y+(float)Math.sin(angle)*radius*1.55f;float x2=x+(float)Math.cos(angle)*radius*2.15f,y2=y+(float)Math.sin(angle)*radius*2.15f;canvas.drawLine(x1,y1,x2,y2,paint);}
        paint.setStyle(Paint.Style.FILL);
    }

    static String footer(GScreenRenderer.BatteryInfo battery, Date now) {
        String text=battery.level+"%  •  "+battery.status;
        if(battery.timeToFullMinutes>0){Calendar full=Calendar.getInstance();full.setTime(now);full.add(Calendar.MINUTE,battery.timeToFullMinutes);text+="  •  Full by "+new SimpleDateFormat("h:mm a",Locale.getDefault()).format(full.getTime());}
        return text;
    }

    private StackedClockRenderer() { }
}
