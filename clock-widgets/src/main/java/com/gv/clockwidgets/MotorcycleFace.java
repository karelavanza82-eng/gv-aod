package com.gv.clockwidgets;

import android.graphics.Canvas;
import android.graphics.Paint;
import com.gv.clock.BikeFaceRenderer;
import java.util.Calendar;

/** Widget adapter for the renderer shared with Afterglow. */
final class MotorcycleFace {
 static final float REAR_X=BikeFaceRenderer.REAR_X,FRONT_X=BikeFaceRenderer.FRONT_X,WHEEL_Y=BikeFaceRenderer.WHEEL_Y;
 static int hourSpoke(Calendar time){return BikeFaceRenderer.hourSpoke(time);}
 static int minuteSpoke(Calendar time){return BikeFaceRenderer.minuteSpoke(time);}
 static int minuteBead(Calendar time){return BikeFaceRenderer.minuteBead(time);}
 static BikeFaceRenderer.Settings settings(Theme t){return new BikeFaceRenderer.Settings(t.face-9,t.bg,t.fg,t.accent,t.date,t.hour24);}
 static int markerColor(Theme t){return BikeFaceRenderer.markerColor(settings(t));}
 static void draw(Canvas c,Paint p,Calendar time,Theme t){BikeFaceRenderer.draw(c,p,time,settings(t));}
}
