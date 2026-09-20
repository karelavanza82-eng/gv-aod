package com.gv.afterglow;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class AfterglowWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String date = new SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(new Date()).toUpperCase(Locale.ROOT);
        for (int id : ids) { RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.afterglow_widget); v.setTextViewText(R.id.widget_time, time); v.setTextViewTextSize(R.id.widget_date,android.util.TypedValue.COMPLEX_UNIT_SP,11*AodState.infoScale(context,"widget_date_scale")); v.setTextViewText(R.id.widget_date, date + "  /  " + AodState.scene(context)); manager.updateAppWidget(id, v); }
    }
}
